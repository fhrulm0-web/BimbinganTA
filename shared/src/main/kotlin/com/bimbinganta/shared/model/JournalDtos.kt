package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JournalAuthorDto(val given: String? = null, val family: String? = null, val sequence: String? = null, val name: String? = null)

@Serializable
data class CrossrefWorkItemDto(
    val doi: String,
    val title: String,
    val authors: List<JournalAuthorDto> = emptyList(),
    @SerialName("container_title") val containerTitle: String? = null,
    @SerialName("published_year") val publishedYear: Int? = null,
    val url: String = "https://doi.org/$doi",
)

@Serializable
data class JournalLookupResponse(val source: String, val items: List<CrossrefWorkItemDto> = emptyList())

@Serializable
data class JournalReferenceDto(
    val id: String,
    @SerialName("project_id") val projectId: String,
    val doi: String? = null,
    val title: String,
    val authors: List<JournalAuthorDto> = emptyList(),
    @SerialName("container_title") val containerTitle: String? = null,
    @SerialName("published_year") val publishedYear: Int? = null,
    @SerialName("is_manual") val isManual: Boolean = false,
    val url: String? = doi?.takeIf { it.isNotBlank() }?.let { "https://doi.org/$it" },
    @SerialName("linked_revision_ids") val linkedRevisionIds: List<String> = emptyList(),
)

@Serializable
data class CreateReferenceRequest(
    val doi: String? = null,
    val title: String,
    val authors: List<JournalAuthorDto> = emptyList(),
    @SerialName("container_title") val containerTitle: String? = null,
    @SerialName("published_year") val publishedYear: Int? = null,
    @SerialName("is_manual") val isManual: Boolean = false,
)

@Serializable
data class LinkReferenceRequest(
    @SerialName("journal_reference_id") val journalReferenceId: String,
    @SerialName("context_note") val contextNote: String? = null,
)

@Serializable
data class RevisionReferenceLinkDto(
    val id: String,
    @SerialName("revision_item_id") val revisionItemId: String,
    @SerialName("journal_reference_id") val journalReferenceId: String,
    @SerialName("context_note") val contextNote: String? = null,
)

@Serializable
data class ReferencesListResponse(val references: List<JournalReferenceDto>)

@Serializable
data class ReferenceResponse(val reference: JournalReferenceDto)

@Serializable
data class ReferenceLinkResponse(val link: RevisionReferenceLinkDto)
