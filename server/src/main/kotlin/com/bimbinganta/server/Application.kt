package com.bimbinganta.server

import com.bimbinganta.server.config.ServerConfig
import com.bimbinganta.server.db.Database
import com.bimbinganta.server.repository.ApprovalRepository
import com.bimbinganta.server.repository.AuthRepository
import com.bimbinganta.server.repository.JournalRepository
import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.routes.approvalRoutes
import com.bimbinganta.server.routes.authRoutes
import com.bimbinganta.server.routes.journalRoutes
import com.bimbinganta.server.routes.pdfRoutes
import com.bimbinganta.server.routes.projectRoutes
import com.bimbinganta.server.routes.sessionRoutes
import com.bimbinganta.server.security.JwtService
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.server.service.ApprovalService
import com.bimbinganta.server.service.CrossrefService
import com.bimbinganta.server.service.PdfExportService
import com.bimbinganta.shared.model.ApiErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.delay
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import java.time.Clock

val ServerJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

fun main() {
    val config = ServerConfig()
    embeddedServer(Netty, port = config.port, host = config.host) {
        bimbinganModule(config = config)
    }.start(wait = true)
}

fun Application.bimbinganModule(
    config: ServerConfig = ServerConfig(),
    database: Database = Database(config.databasePath),
    crossrefHttpClient: HttpClient? = null,
    clock: Clock = Clock.systemUTC(),
    delayFn: suspend (Long) -> Unit = { delay(it) },
    closeResourcesOnStop: Boolean = true,
) {
    val ownedHttpClient = crossrefHttpClient == null
    val httpClient = crossrefHttpClient ?: HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = config.crossrefTimeoutMs
            connectTimeoutMillis = config.crossrefTimeoutMs
            socketTimeoutMillis = config.crossrefTimeoutMs
        }
    }

    if (closeResourcesOnStop) {
        monitor.subscribe(ApplicationStopped) {
            if (ownedHttpClient) {
                runCatching { httpClient.close() }
            }
            runCatching { database.close() }
        }
    }

    val jwtService = JwtService(config)
    val authRepository = AuthRepository(database)
    val projectRepository = ProjectRepository(database, ServerJson)
    val sessionRepository = SessionRepository(database, ServerJson)
    val journalRepository = JournalRepository(database, ServerJson)
    val approvalRepository = ApprovalRepository(database, clock)

    val crossrefService = CrossrefService(
        httpClient = httpClient,
        journalRepository = journalRepository,
        config = config,
        json = ServerJson,
        clock = clock,
        delayFn = delayFn,
    )
    val approvalService = ApprovalService(
        approvalRepository = approvalRepository,
        sessionRepository = sessionRepository,
    )
    val pdfExportService = PdfExportService()

    install(CallLogging) {
        level = Level.INFO
    }

    install(ContentNegotiation) {
        json(ServerJson)
    }

    install(CORS) {
        anyHost()
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Patch)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader("X-Review-Pin")
        allowNonSimpleContentTypes = true
    }

    install(Authentication) {
        jwt("auth-jwt") {
            realm = config.jwtRealm
            verifier(jwtService.verifier)
            validate { credential ->
                val studentId = credential.payload.getClaim("studentId")?.asString()
                    ?: credential.payload.subject
                if (!studentId.isNullOrBlank()) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse(
                        error = "Autentikasi diperlukan atau token sudah kedaluwarsa.",
                        code = "UNAUTHORIZED",
                    ),
                )
            }
        }
    }

    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(cause.status, ApiErrorResponse(error = cause.message, code = cause.code))
        }
        exception<BadRequestException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse(
                    error = "Format permintaan tidak valid: ${cause.cause?.message ?: cause.message ?: "Bad Request"}",
                    code = "BAD_REQUEST",
                ),
            )
        }
        exception<SerializationException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse(
                    error = "Format JSON tidak valid: ${cause.message ?: "Serialization error"}",
                    code = "INVALID_JSON",
                ),
            )
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled server error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiErrorResponse(
                    error = "Terjadi kesalahan internal pada server.",
                    code = "INTERNAL_ERROR",
                ),
            )
        }
    }

    routing {
        get("/health") {
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok", "service" to "bimbinganta-server"))
        }

        authRoutes(authRepository, jwtService)
        projectRoutes(projectRepository)
        sessionRoutes(projectRepository, sessionRepository)
        journalRoutes(crossrefService, projectRepository, sessionRepository, journalRepository)
        approvalRoutes(
            config = config,
            authRepository = authRepository,
            projectRepository = projectRepository,
            sessionRepository = sessionRepository,
            approvalRepository = approvalRepository,
            approvalService = approvalService,
        )
        pdfRoutes(authRepository, projectRepository, sessionRepository, pdfExportService)
    }
}
