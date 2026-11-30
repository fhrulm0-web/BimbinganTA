package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthRegisterRequest(
    val email: String,
    val password: String,
    @SerialName("full_name") val fullName: String,
    val nim: String,
    @SerialName("study_program") val studyProgram: String,
)

@Serializable
data class AuthLoginRequest(val email: String, val password: String)

@Serializable
data class StudentDto(
    val id: String,
    val email: String,
    @SerialName("full_name") val fullName: String,
    val nim: String,
    @SerialName("study_program") val studyProgram: String,
)

@Serializable
data class AuthResponse(val token: String, val student: StudentDto)

@Serializable
data class MeResponse(val student: StudentDto)

@Serializable
data class ApiErrorResponse(val error: String, val code: String? = null)
