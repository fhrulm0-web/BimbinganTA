package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StudentDto(
    val id: String,
    val email: String,
    @SerialName("full_name") val fullName: String,
    val nim: String,
    @SerialName("study_program") val studyProgram: String,
)
