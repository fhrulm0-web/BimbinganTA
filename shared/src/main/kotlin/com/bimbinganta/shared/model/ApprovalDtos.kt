package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateApprovalLinkRequest(@SerialName("expires_in_days") val expiresInDays: Int = 7, val pin: String? = null)

@Serializable
data class ApprovalLinkDto(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("advisor_id") val advisorId: String,
    @SerialName("has_pin") val hasPin: Boolean = false,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("used_at") val usedAt: String? = null,
    @SerialName("is_revoked") val isRevoked: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CreateApprovalLinkResponse(
    val link: ApprovalLinkDto,
    val token: String,
    @SerialName("review_url") val reviewUrl: String,
    @SerialName("whatsapp_template") val whatsappTemplate: String,
)

@Serializable
data class ApprovalLinksListResponse(val links: List<ApprovalLinkDto>)

@Serializable
data class ApprovalLogDto(
    val id: String,
    @SerialName("approval_token_id") val approvalTokenId: String,
    val decision: ReviewDecision,
    @SerialName("advisor_note") val advisorNote: String? = null,
    @SerialName("decided_at") val decidedAt: String,
)

@Serializable
data class ReviewMetaDto(
    @SerialName("student_name") val studentName: String,
    @SerialName("student_nim") val studentNim: String,
    @SerialName("study_program") val studyProgram: String,
    @SerialName("thesis_title") val thesisTitle: String,
    @SerialName("advisor_name") val advisorName: String,
    @SerialName("advisor_role") val advisorRole: String,
    @SerialName("session_date") val sessionDate: String,
    @SerialName("session_method") val sessionMethod: SessionMethod,
    @SerialName("chapter_focus") val chapterFocus: String,
    @SerialName("summary_notes") val summaryNotes: String,
    @SerialName("approval_status") val approvalStatus: ApprovalStatus,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("requires_pin") val requiresPin: Boolean = false,
    @SerialName("is_used") val isUsed: Boolean = false,
    @SerialName("is_revoked") val isRevoked: Boolean = false,
    @SerialName("is_expired") val isExpired: Boolean = false,
)

@Serializable
data class ReviewResponse(
    val meta: ReviewMetaDto,
    val revisions: List<RevisionItemDto> = emptyList(),
    @SerialName("approval_log") val approvalLog: ApprovalLogDto? = null,
    val disclaimer: String = BimbinganConstants.APPROVAL_DISCLAIMER,
)

@Serializable
data class SubmitReviewRequest(
    val decision: ReviewDecision,
    @SerialName("advisor_note") val advisorNote: String? = null,
    val pin: String? = null,
)

@Serializable
data class SubmitReviewResponse(
    val log: ApprovalLogDto,
    @SerialName("approval_status") val approvalStatus: ApprovalStatus,
    val message: String,
)
