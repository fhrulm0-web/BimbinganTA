package com.bimbinganta.server.service

import io.ktor.http.HttpStatusCode

class ApiException(val status: HttpStatusCode, override val message: String, val code: String? = null) : RuntimeException(message)
