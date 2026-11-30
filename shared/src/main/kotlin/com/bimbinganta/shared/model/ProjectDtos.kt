package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ThesisProjectDto(
    val id: String,
    @SerialName("student_id") val studentId: String,
    val title: String,
    @SerialName("academic_year") val academicYear: String,
    @SerialName("chapters_config") val chaptersConfig: List<String> = BimbinganConstants.DEFAULT_CHAPTERS,
)

@Serializable
data class CreateProjectRequest(
    val title: String,
    @SerialName("academic_year") val academicYear: String,
    @SerialName("chapters_config") val chaptersConfig: List<String>? = null,
)

@Serializable
data class UpdateProjectRequest(
    val title: String? = null,
    @SerialName("academic_year") val academicYear: String? = null,
    @SerialName("chapters_config") val chaptersConfig: List<String>? = null,
)

@Serializable
data class AdvisorDto(
    val id: String,
    @SerialName("project_id") val projectId: String,
    val role: String,
    val name: String,
    @SerialName("nidn_nip") val nidnNip: String? = null,
)

@Serializable
data class CreateAdvisorRequest(val role: String, val name: String, @SerialName("nidn_nip") val nidnNip: String? = null)

@Serializable
data class UpdateAdvisorRequest(val role: String? = null, val name: String? = null, @SerialName("nidn_nip") val nidnNip: String? = null)

@Serializable
data class ChapterProgressDto(
    val chapter: String,
    val total: Int = 0,
    val completed: Int = 0,
    val percentage: Int = if (total > 0) (completed * 100) / total else 0,
)

@Serializable
data class ProjectStatsDto(
    @SerialName("total_sessions") val totalSessions: Int = 0,
    @SerialName("acc_sessions") val accSessions: Int = 0,
    @SerialName("total_revisions") val totalRevisions: Int = 0,
    @SerialName("completed_revisions") val completedRevisions: Int = 0,
    @SerialName("by_chapter") val byChapter: List<ChapterProgressDto> = emptyList(),
)

@Serializable
data class ProjectCurrentResponse(
    val project: ThesisProjectDto? = null,
    val advisors: List<AdvisorDto> = emptyList(),
    val stats: ProjectStatsDto = ProjectStatsDto(),
)

@Serializable
data class ProjectResponse(val project: ThesisProjectDto)

@Serializable
data class AdvisorResponse(val advisor: AdvisorDto)
