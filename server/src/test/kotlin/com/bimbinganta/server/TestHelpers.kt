package com.bimbinganta.server

import com.bimbinganta.server.config.ServerConfig
import com.bimbinganta.server.db.Database
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.time.Clock

fun withTestServer(
    crossrefHttpClient: HttpClient? = null,
    clock: Clock = Clock.systemUTC(),
    delayFn: suspend (Long) -> Unit = {},
    block: suspend ApplicationTestBuilder.(HttpClient) -> Unit,
) = testApplication {
    val db = Database(":memory:")
    val config = ServerConfig(
        databasePath = ":memory:",
        jwtSecret = "test-jwt-secret-key-2026",
        publicBaseUrl = "http://localhost:8080",
        crossrefBaseUrl = "https://api.crossref.org",
        crossrefMailto = "tech@bimbinganta.app",
    )
    application {
        bimbinganModule(
            config = config,
            database = db,
            crossrefHttpClient = crossrefHttpClient,
            clock = clock,
            delayFn = delayFn,
        )
    }

    val client = createClient {
        install(ContentNegotiation) {
            json(ServerJson)
        }
    }
    block(client)
}

suspend fun HttpClient.registerStudent(
    email: String = "raka@student.ac.id",
    password: String = "rahasia123",
    fullName: String = "Raka Pratama",
    nim: String = "220101042",
    studyProgram: String = "Teknik Informatika",
): AuthResponse {
    val res = post("/api/auth/register") {
        contentType(ContentType.Application.Json)
        setBody(
            AuthRegisterRequest(
                email = email,
                password = password,
                fullName = fullName,
                nim = nim,
                studyProgram = studyProgram,
            ),
        )
    }
    return res.body()
}

fun io.ktor.client.request.HttpRequestBuilder.bearer(token: String) {
    header(HttpHeaders.Authorization, "Bearer $token")
}
