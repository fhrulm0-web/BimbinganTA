package com.bimbinganta.server.routes

import com.bimbinganta.server.repository.AuthRepository
import com.bimbinganta.server.security.JwtService
import com.bimbinganta.server.security.SecurityUtils
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import com.bimbinganta.shared.model.MeResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(authRepository: AuthRepository, jwtService: JwtService) {
    route("/api/auth") {
        post("/register") {
            val req = call.receive<AuthRegisterRequest>()
            if (req.email.isBlank() || !req.email.contains("@")) {
                throw ApiException(HttpStatusCode.BadRequest, "Format email tidak valid.", "INVALID_EMAIL")
            }
            if (req.password.length < 6) {
                throw ApiException(HttpStatusCode.BadRequest, "Kata sandi minimal 6 karakter.", "WEAK_PASSWORD")
            }
            if (req.fullName.isBlank() || req.nim.isBlank() || req.studyProgram.isBlank()) {
                throw ApiException(
                    HttpStatusCode.BadRequest,
                    "Nama lengkap, NIM, dan program studi wajib diisi.",
                    "MISSING_FIELDS",
                )
            }

            if (authRepository.findByEmail(req.email) != null) {
                throw ApiException(
                    HttpStatusCode.Conflict,
                    "Email sudah terdaftar. Silakan masuk menggunakan akun Anda.",
                    "EMAIL_EXISTS",
                )
            }

            val passwordHash = SecurityUtils.hashPassword(req.password)
            val student = authRepository.createStudent(
                email = req.email,
                passwordHash = passwordHash,
                fullName = req.fullName,
                nim = req.nim,
                studyProgram = req.studyProgram,
            )
            val token = jwtService.generateToken(student.id, student.email)
            call.respond(HttpStatusCode.Created, AuthResponse(token = token, student = student))
        }

        post("/login") {
            val req = call.receive<AuthLoginRequest>()
            if (req.email.isBlank() || req.password.isBlank()) {
                throw ApiException(
                    HttpStatusCode.BadRequest,
                    "Email dan kata sandi wajib diisi.",
                    "MISSING_CREDENTIALS",
                )
            }

            val record = authRepository.findByEmail(req.email)
                ?: throw ApiException(
                    HttpStatusCode.Unauthorized,
                    "Email atau kata sandi salah.",
                    "INVALID_CREDENTIALS",
                )

            if (!SecurityUtils.verifyPassword(req.password, record.passwordHash)) {
                throw ApiException(HttpStatusCode.Unauthorized, "Email atau kata sandi salah.", "INVALID_CREDENTIALS")
            }

            val token = jwtService.generateToken(record.dto.id, record.dto.email)
            call.respond(HttpStatusCode.OK, AuthResponse(token = token, student = record.dto))
        }

        authenticate("auth-jwt") {
            get("/me") {
                val studentId = call.requireStudentId()
                val student = authRepository.findById(studentId)
                    ?: throw ApiException(
                        HttpStatusCode.Unauthorized,
                        "Akun mahasiswa tidak ditemukan.",
                        "USER_NOT_FOUND",
                    )
                call.respond(HttpStatusCode.OK, MeResponse(student = student))
            }
        }
    }
}
