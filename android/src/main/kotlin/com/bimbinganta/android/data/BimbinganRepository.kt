package com.bimbinganta.android.data

import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import kotlinx.coroutines.flow.Flow

class BimbinganRepository(private val api: BimbinganApi, private val preferences: SessionPreferences) {
    val baseUrlFlow: Flow<String> = preferences.baseUrlFlow

    suspend fun getBaseUrl(): String = preferences.getBaseUrl()

    suspend fun setBaseUrl(url: String) = preferences.setBaseUrl(url)

    suspend fun hasToken(): Boolean = !preferences.getToken().isNullOrBlank()

    suspend fun register(request: AuthRegisterRequest): AuthResponse {
        val auth = api.register(request)
        preferences.setToken(auth.token)
        return auth
    }

    suspend fun login(request: AuthLoginRequest): AuthResponse {
        val auth = api.login(request)
        preferences.setToken(auth.token)
        return auth
    }

    suspend fun restoreSession(): StudentDto? {
        val token = preferences.getToken()
        if (token.isNullOrBlank()) return null
        return try {
            api.me()
        } catch (e: ApiException) {
            if (e.statusCode == 401) {
                preferences.clearSession()
                null
            } else {
                throw e
            }
        }
    }

    suspend fun logout() {
        preferences.clearSession()
    }

    suspend fun getCurrentProject(): ProjectCurrentResponse = api.getCurrentProject()

    suspend fun createProject(request: CreateProjectRequest): ThesisProjectDto = api.createProject(request)

    suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto = api.updateProject(projectId, request)

    suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto = api.createAdvisor(projectId, request)

    suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto = api.updateAdvisor(advisorId, request)

    suspend fun deleteAdvisor(advisorId: String) = api.deleteAdvisor(advisorId)

    suspend fun getSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: String? = null,
    ): List<SupervisionSessionDto> = api.getSessions(projectId, advisorId, chapter, status)

    suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto =
        api.createSession(projectId, request)

    suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto =
        api.updateSession(sessionId, request)

    suspend fun deleteSession(sessionId: String) = api.deleteSession(sessionId)

    suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto = api.createRevision(sessionId, request)

    suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto =
        api.updateRevision(revisionId, request)

    suspend fun deleteRevision(revisionId: String) = api.deleteRevision(revisionId)

    suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse = api.lookupJournalsByDoi(doi)

    suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse = api.lookupJournalsByQuery(query)

    suspend fun getReferences(projectId: String): List<JournalReferenceDto> = api.getReferences(projectId)

    suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto =
        api.createReference(projectId, request)

    suspend fun deleteReference(referenceId: String) = api.deleteReference(referenceId)

    suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto =
        api.linkReferenceToRevision(revisionId, request)

    suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) =
        api.unlinkReferenceFromRevision(revisionId, referenceId)

    suspend fun createApprovalLink(sessionId: String, request: CreateApprovalLinkRequest): CreateApprovalLinkResponse =
        api.createApprovalLink(sessionId, request)

    suspend fun getApprovalLinks(sessionId: String): List<ApprovalLinkDto> = api.getApprovalLinks(sessionId)

    suspend fun revokeApprovalLink(tokenId: String) = api.revokeApprovalLink(tokenId)

    suspend fun downloadExportPdf(projectId: String, advisorId: String? = null, from: String? = null, to: String? = null): ByteArray =
        api.downloadExportPdf(projectId, advisorId, from, to)
}
