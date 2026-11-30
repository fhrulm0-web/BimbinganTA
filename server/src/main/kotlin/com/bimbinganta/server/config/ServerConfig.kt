package com.bimbinganta.server.config

data class ServerConfig(
    val port: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080,
    val host: String = System.getenv("HOST") ?: "0.0.0.0",
    val databasePath: String = System.getenv("DATABASE_PATH") ?: "./data/bimbinganta.db",
    val jwtSecret: String = System.getenv("JWT_SECRET") ?: "bimbinganta-dev-secret-change-in-production-2026",
    val jwtIssuer: String = System.getenv("JWT_ISSUER") ?: "bimbinganta-server",
    val jwtAudience: String = System.getenv("JWT_AUDIENCE") ?: "bimbinganta-app",
    val jwtRealm: String = "BimbinganTA API",
    val publicBaseUrl: String? = System.getenv("PUBLIC_BASE_URL")?.trimEnd('/')?.takeIf { it.isNotBlank() },
    val crossrefBaseUrl: String = System.getenv("CROSSREF_BASE_URL")?.trimEnd('/') ?: "https://api.crossref.org",
    val crossrefMailto: String = System.getenv("CROSSREF_MAILTO") ?: "tech@bimbinganta.app",
    val crossrefTimeoutMs: Long = System.getenv("CROSSREF_TIMEOUT_MS")?.toLongOrNull() ?: 5_000L,
)
