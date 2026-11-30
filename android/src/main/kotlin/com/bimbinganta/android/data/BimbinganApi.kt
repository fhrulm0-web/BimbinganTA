package com.bimbinganta.android.data

import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.CreateAdvisorRequest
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ApiException(val statusCode: Int, override val message: String, val code: String? = null) : Exception(message)

interface BimbinganApi {
    suspend fun listStudents(): List<StudentDto>
    suspend fun getStudent(studentId: String): StudentDto?
    suspend fun createStudent(fullName: String, nim: String, studyProgram: String, email: String? = null): StudentDto

    suspend fun seedDemoData(): StudentDto

    suspend fun getCurrentProject(studentId: String): ProjectCurrentResponse
    suspend fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto
    suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto

    suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto
    suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto
    suspend fun deleteAdvisor(advisorId: String)

    suspend fun getSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: String? = null,
    ): List<SupervisionSessionDto>

    suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto
    suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto
    suspend fun deleteSession(sessionId: String)
    suspend fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null): SupervisionSessionDto

    suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto
    suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto
    suspend fun deleteRevision(revisionId: String)

    suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse
    suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse

    suspend fun getReferences(projectId: String): List<JournalReferenceDto>
    suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto
    suspend fun deleteReference(referenceId: String)

    suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto

    suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String)
}

class LocalBimbinganApi(
    private val store: LocalBimbinganStore,
    private val crossrefClient: CrossrefDirectClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BimbinganApi {

    override suspend fun listStudents(): List<StudentDto> = withContext(ioDispatcher) {
        store.listStudents()
    }

    override suspend fun getStudent(studentId: String): StudentDto? = withContext(ioDispatcher) {
        store.getStudentById(studentId)
    }

    override suspend fun createStudent(fullName: String, nim: String, studyProgram: String, email: String?): StudentDto =
        withContext(ioDispatcher) {
            store.createStudent(fullName, nim, studyProgram, email)
        }

    override suspend fun seedDemoData(): StudentDto = withContext(ioDispatcher) {
        store.seedDemoData()
    }

    override suspend fun getCurrentProject(studentId: String): ProjectCurrentResponse = withContext(ioDispatcher) {
        store.getCurrentProject(studentId)
    }

    override suspend fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto =
        withContext(ioDispatcher) { store.createProject(studentId, request) }

    override suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto =
        withContext(ioDispatcher) { store.updateProject(projectId, request) }

    override suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto =
        withContext(ioDispatcher) { store.createAdvisor(projectId, request) }

    override suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto =
        withContext(ioDispatcher) { store.updateAdvisor(advisorId, request) }

    override suspend fun deleteAdvisor(advisorId: String) = withContext(ioDispatcher) { store.deleteAdvisor(advisorId) }

    override suspend fun getSessions(
        projectId: String,
        advisorId: String?,
        chapter: String?,
        status: String?,
    ): List<SupervisionSessionDto> = withContext(ioDispatcher) {
        store.getSessions(projectId, advisorId, chapter, status)
    }

    override suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto =
        withContext(ioDispatcher) {
            store.createSession(projectId, request)
        }

    override suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto =
        withContext(ioDispatcher) {
            store.updateSession(sessionId, request)
        }

    override suspend fun deleteSession(sessionId: String) = withContext(ioDispatcher) {
        store.deleteSession(sessionId)
    }

    override suspend fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String?): SupervisionSessionDto =
        withContext(ioDispatcher) {
            store.recordSessionDecision(sessionId, status, advisorNote)
        }

    override suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto = withContext(ioDispatcher) {
        store.createRevision(sessionId, request)
    }

    override suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto = withContext(ioDispatcher) {
        store.updateRevision(revisionId, request)
    }

    override suspend fun deleteRevision(revisionId: String) = withContext(ioDispatcher) {
        store.deleteRevision(revisionId)
    }

    override suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse = withContext(ioDispatcher) {
        crossrefClient.lookupByDoi(doi)
    }

    override suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse = withContext(ioDispatcher) {
        crossrefClient.lookupByQuery(query)
    }

    override suspend fun getReferences(projectId: String): List<JournalReferenceDto> = withContext(ioDispatcher) {
        store.getReferences(projectId)
    }

    override suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto =
        withContext(ioDispatcher) {
            store.createReference(projectId, request)
        }

    override suspend fun deleteReference(referenceId: String) = withContext(ioDispatcher) {
        store.deleteReference(referenceId)
    }

    override suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto =
        withContext(ioDispatcher) {
            store.linkReferenceToRevision(revisionId, request)
        }

    override suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) = withContext(ioDispatcher) {
        store.unlinkReferenceFromRevision(revisionId, referenceId)
    }
}
