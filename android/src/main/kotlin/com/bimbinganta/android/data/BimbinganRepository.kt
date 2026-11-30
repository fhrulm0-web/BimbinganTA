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

class BimbinganRepository(private val api: BimbinganApi, private val preferences: SessionPreferences) {
    suspend fun listLocalStudents(): List<StudentDto> = api.listStudents()

    suspend fun createLocalProfile(fullName: String, nim: String, studyProgram: String, email: String? = null): StudentDto {
        val student = api.createStudent(fullName, nim, studyProgram, email)
        preferences.setActiveStudentId(student.id)
        return student
    }

    suspend fun selectExistingProfile(studentId: String): StudentDto? {
        val student = api.getStudent(studentId) ?: return null
        preferences.setActiveStudentId(student.id)
        return student
    }

    suspend fun seedDemoProfile(): StudentDto {
        val demoStudent = api.seedDemoData()
        preferences.setActiveStudentId(demoStudent.id)
        return demoStudent
    }

    suspend fun restoreSession(): StudentDto? {
        val activeId = preferences.getActiveStudentId() ?: return null
        val student = api.getStudent(activeId)
        if (student == null) {
            preferences.clearSession()
        }
        return student
    }

    suspend fun switchProfile() {
        preferences.clearSession()
    }

    suspend fun getCurrentProject(studentId: String): ProjectCurrentResponse = api.getCurrentProject(studentId)

    suspend fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto = api.createProject(studentId, request)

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

    suspend fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null): SupervisionSessionDto =
        api.recordSessionDecision(sessionId, status, advisorNote)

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
}
