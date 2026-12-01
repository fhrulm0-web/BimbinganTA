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

class BimbinganRepository(
    private val store: LocalBimbinganStore,
    private val crossrefClient: CrossrefDirectClient,
    private val preferences: SessionPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun listLocalStudents(): List<StudentDto> = withContext(ioDispatcher) { store.listStudents() }

    suspend fun createLocalProfile(fullName: String, nim: String, studyProgram: String, email: String? = null): StudentDto {
        val student = withContext(ioDispatcher) { store.createStudent(fullName, nim, studyProgram, email) }
        preferences.setActiveStudentId(student.id)
        return student
    }

    suspend fun updateLocalProfile(
        studentId: String,
        fullName: String,
        nim: String,
        studyProgram: String,
        email: String? = null,
    ): StudentDto = withContext(ioDispatcher) {
        store.updateStudent(studentId, fullName, nim, studyProgram, email)
    }

    suspend fun deleteLocalProfile(studentId: String) {
        withContext(ioDispatcher) { store.deleteStudent(studentId) }
        if (preferences.getActiveStudentId() == studentId) {
            preferences.clearSession()
        }
    }

    suspend fun selectExistingProfile(studentId: String): StudentDto? {
        val student = withContext(ioDispatcher) { store.getStudentById(studentId) } ?: return null
        preferences.setActiveStudentId(student.id)
        return student
    }

    suspend fun seedDemoProfile(): StudentDto {
        val demoStudent = withContext(ioDispatcher) { store.seedDemoData() }
        preferences.setActiveStudentId(demoStudent.id)
        return demoStudent
    }

    suspend fun restoreSession(): StudentDto? {
        val activeId = preferences.getActiveStudentId() ?: return null
        val student = withContext(ioDispatcher) { store.getStudentById(activeId) }
        if (student == null) {
            preferences.clearSession()
        }
        return student
    }

    suspend fun switchProfile() {
        preferences.clearSession()
    }

    suspend fun getWorkspaceSnapshot(studentId: String): WorkspaceSnapshot =
        withContext(ioDispatcher) { store.getWorkspaceSnapshot(studentId) }

    suspend fun getCurrentProject(studentId: String): ProjectCurrentResponse =
        withContext(ioDispatcher) { store.getCurrentProject(studentId) }

    suspend fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto =
        withContext(ioDispatcher) { store.createProject(studentId, request) }

    suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto =
        withContext(ioDispatcher) { store.updateProject(projectId, request) }

    suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto =
        withContext(ioDispatcher) { store.createAdvisor(projectId, request) }

    suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto =
        withContext(ioDispatcher) { store.updateAdvisor(advisorId, request) }

    suspend fun deleteAdvisor(advisorId: String) = withContext(ioDispatcher) { store.deleteAdvisor(advisorId) }

    suspend fun getSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: String? = null,
    ): List<SupervisionSessionDto> = withContext(ioDispatcher) {
        store.getSessions(projectId, advisorId, chapter, status)
    }

    suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto =
        withContext(ioDispatcher) { store.createSession(projectId, request) }

    suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto =
        withContext(ioDispatcher) { store.updateSession(sessionId, request) }

    suspend fun deleteSession(sessionId: String) = withContext(ioDispatcher) { store.deleteSession(sessionId) }

    suspend fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null): SupervisionSessionDto =
        withContext(ioDispatcher) { store.recordSessionDecision(sessionId, status, advisorNote) }

    suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto =
        withContext(ioDispatcher) { store.createRevision(sessionId, request) }

    suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto =
        withContext(ioDispatcher) { store.updateRevision(revisionId, request) }

    suspend fun deleteRevision(revisionId: String) = withContext(ioDispatcher) { store.deleteRevision(revisionId) }

    suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse = withContext(ioDispatcher) { crossrefClient.lookupByDoi(doi) }

    suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse =
        withContext(ioDispatcher) { crossrefClient.lookupByQuery(query) }

    suspend fun getReferences(projectId: String): List<JournalReferenceDto> = withContext(ioDispatcher) { store.getReferences(projectId) }

    suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto =
        withContext(ioDispatcher) { store.createReference(projectId, request) }

    suspend fun deleteReference(referenceId: String) = withContext(ioDispatcher) { store.deleteReference(referenceId) }

    suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto =
        withContext(ioDispatcher) { store.linkReferenceToRevision(revisionId, request) }

    suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) =
        withContext(ioDispatcher) { store.unlinkReferenceFromRevision(revisionId, referenceId) }
}
