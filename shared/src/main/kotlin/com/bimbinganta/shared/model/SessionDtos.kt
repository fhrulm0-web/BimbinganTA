package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupervisionSessionDto(
    val id: String,
    @SerialName("project_id") val projectId: String,
    @SerialName("advisor_id") val advisorId: String,
    @SerialName("advisor_name") val advisorName: String = "",
    @SerialName("advisor_role") val advisorRole: String = "",
    @SerialName("session_date") val sessionDate: String,
    val method: SessionMethod,
    @SerialName("chapter_focus") val chapterFocus: String,
    @SerialName("summary_notes") val summaryNotes: String,
    @SerialName("approval_status") val approvalStatus: ApprovalStatus = ApprovalStatus.DRAFT,
    val revisions: List<RevisionItemDto> = emptyList(),
    @SerialName("active_links") val activeLinks: List<ApprovalLinkDto> = emptyList(),
    @SerialName("latest_approval") val latestApproval: ApprovalLogDto? = null,
)

@Serializable
data class CreateSessionRequest(
    @SerialName("advisor_id") val advisorId: String,
    @SerialName("session_date") val sessionDate: String,
    val method: SessionMethod,
    @SerialName("chapter_focus") val chapterFocus: String,
    @SerialName("summary_notes") val summaryNotes: String,
)

@Serializable
data class UpdateSessionRequest(
    @SerialName("advisor_id") val advisorId: String? = null,
    @SerialName("session_date") val sessionDate: String? = null,
    val method: SessionMethod? = null,
    @SerialName("chapter_focus") val chapterFocus: String? = null,
    @SerialName("summary_notes") val summaryNotes: String? = null,
)

@Serializable
data class RevisionItemDto(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    val chapter: String,
    val description: String,
    val priority: RevisionPriority = RevisionPriority.MEDIUM,
    val status: RevisionStatus = RevisionStatus.NOT_STARTED,
    @SerialName("student_progress_note") val studentProgressNote: String? = null,
    val references: List<JournalReferenceDto> = emptyList(),
)

@Serializable
data class CreateRevisionRequest(
    val chapter: String,
    val description: String,
    val priority: RevisionPriority = RevisionPriority.MEDIUM,
    val status: RevisionStatus = RevisionStatus.NOT_STARTED,
    @SerialName("student_progress_note") val studentProgressNote: String? = null,
)

@Serializable
data class UpdateRevisionRequest(
    val chapter: String? = null,
    val description: String? = null,
    val priority: RevisionPriority? = null,
    val status: RevisionStatus? = null,
    @SerialName("student_progress_note") val studentProgressNote: String? = null,
)

@Serializable
data class SessionsListResponse(val sessions: List<SupervisionSessionDto>)

@Serializable
data class SessionResponse(val session: SupervisionSessionDto)

@Serializable
data class RevisionResponse(val revision: RevisionItemDto)
