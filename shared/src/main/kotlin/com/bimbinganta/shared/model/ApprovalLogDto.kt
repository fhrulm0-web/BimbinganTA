package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApprovalLogDto(
    val id: String,
    val decision: ReviewDecision,
    @SerialName("advisor_note") val advisorNote: String? = null,
    @SerialName("decided_at") val decidedAt: String,
)
