package com.bimbinganta.server.routes

import com.bimbinganta.server.config.ServerConfig
import com.bimbinganta.server.service.ApiException
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.plugins.origin

fun ApplicationCall.requireStudentId(): String {
    val principal = principal<JWTPrincipal>()
        ?: throw ApiException(
            HttpStatusCode.Unauthorized,
            "Token autentikasi tidak valid atau tidak ditemukan.",
            "UNAUTHORIZED",
        )
    return principal.payload.getClaim("studentId")?.asString()
        ?: principal.payload.subject
        ?: throw ApiException(HttpStatusCode.Unauthorized, "Payload token tidak valid.", "UNAUTHORIZED")
}

fun ApplicationCall.requirePathParam(name: String): String = parameters[name]?.trim()?.takeIf { it.isNotEmpty() }
    ?: throw ApiException(HttpStatusCode.BadRequest, "Parameter '$name' wajib diisi.", "MISSING_PARAM")

fun ApplicationCall.resolvePublicBaseUrl(config: ServerConfig): String {
    if (!config.publicBaseUrl.isNullOrBlank()) {
        return config.publicBaseUrl
    }
    val scheme = request.origin.scheme
    val host = request.origin.serverHost
    val port = request.origin.serverPort
    val defaultPort = (scheme == "http" && port == 80) || (scheme == "https" && port == 443)
    return if (defaultPort) "$scheme://$host" else "$scheme://$host:$port"
}
