package com.bimbinganta.android.data

import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalLogDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import com.bimbinganta.shared.util.DoiNormalizer
import java.time.Instant
import java.util.UUID

/**
 * Pure JVM in-memory implementation of [LocalBimbinganStore] used for unit tests
 * and Compose previews without requiring Robolectric or Android SQLite.
 */
class InMemoryBimbinganStore : LocalBimbinganStore {

    private data class CacheEntry(val payload: String, val cachedAt: Long)

    private val students = mutableListOf<StudentDto>()
    private val projects = mutableListOf<ThesisProjectDto>()
    private val advisors = mutableListOf<AdvisorDto>()
    private val sessions = mutableListOf<SupervisionSessionDto>()
    private val revisions = mutableListOf<RevisionItemDto>()
    private val references = mutableListOf<JournalReferenceDto>()
    private val links = mutableListOf<RevisionReferenceLinkDto>()
    private val crossrefCache = mutableMapOf<String, CacheEntry>()

    override fun listStudents(): List<StudentDto> = students.reversed()

    override fun getStudentById(studentId: String): StudentDto? = students.firstOrNull { it.id == studentId }

    override fun createStudent(fullName: String, nim: String, studyProgram: String, email: String?): StudentDto {
        val cleanNim = nim.trim()
        val resolvedEmail = resolveStudentEmail(cleanNim, email)
        val dto = StudentDto(
            id = UUID.randomUUID().toString(),
            email = resolvedEmail,
            fullName = fullName.trim(),
            nim = cleanNim,
            studyProgram = studyProgram.trim(),
        )
        students.add(dto)
        return dto
    }

    override fun updateStudent(studentId: String, fullName: String, nim: String, studyProgram: String, email: String?): StudentDto {
        val idx = students.indexOfFirst { it.id == studentId }
        if (idx < 0) throw ApiException(404, "Profil mahasiswa tidak ditemukan.")
        val cleanNim = nim.trim()
        val updated = students[idx].copy(
            email = resolveStudentEmail(cleanNim, email),
            fullName = fullName.trim(),
            nim = cleanNim,
            studyProgram = studyProgram.trim(),
        )
        students[idx] = updated
        return updated
    }

    override fun deleteStudent(studentId: String) {
        students.removeAll { it.id == studentId }
        val removedProjectIds = projects.filter { it.studentId == studentId }.map { it.id }.toSet()
        projects.removeAll { it.id in removedProjectIds }
        advisors.removeAll { it.projectId in removedProjectIds }
        val removedSessionIds = sessions.filter { it.projectId in removedProjectIds }.map { it.id }.toSet()
        sessions.removeAll { it.id in removedSessionIds }
        val removedRevIds = revisions.filter { it.sessionId in removedSessionIds }.map { it.id }.toSet()
        revisions.removeAll { it.id in removedRevIds }
        val removedRefIds = references.filter { it.projectId in removedProjectIds }.map { it.id }.toSet()
        references.removeAll { it.id in removedRefIds }
        links.removeAll { it.revisionItemId in removedRevIds || it.journalReferenceId in removedRefIds }
    }

    override fun getWorkspaceSnapshot(studentId: String): WorkspaceSnapshot {
        val project = projects.lastOrNull { it.studentId == studentId } ?: return WorkspaceSnapshot()
        val projectAdvisors = advisors.filter { it.projectId == project.id }
        val projectSessions = getSessions(project.id)
        val projectReferences = getReferences(project.id)
        val stats = buildProjectStats(project.chaptersConfig, projectSessions)
        return WorkspaceSnapshot(
            project = project,
            advisors = projectAdvisors,
            stats = stats,
            sessions = projectSessions,
            references = projectReferences,
        )
    }

    override fun getCurrentProject(studentId: String): ProjectCurrentResponse {
        val snapshot = getWorkspaceSnapshot(studentId)
        return ProjectCurrentResponse(
            project = snapshot.project,
            advisors = snapshot.advisors,
            stats = snapshot.stats,
        )
    }

    override fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto {
        val dto = ThesisProjectDto(
            id = UUID.randomUUID().toString(),
            studentId = studentId,
            title = request.title.trim(),
            academicYear = request.academicYear.trim(),
            chaptersConfig = request.chaptersConfig?.takeIf { it.isNotEmpty() }
                ?: BimbinganConstants.DEFAULT_CHAPTERS,
        )
        projects.add(dto)
        return dto
    }

    override fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto {
        val idx = projects.indexOfFirst { it.id == projectId }
        if (idx < 0) throw ApiException(404, "Proyek Tugas Akhir tidak ditemukan.")
        val existing = projects[idx]
        val updated = existing.copy(
            title = request.title?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title,
            academicYear = request.academicYear?.trim()?.takeIf { it.isNotEmpty() } ?: existing.academicYear,
            chaptersConfig = request.chaptersConfig?.takeIf { it.isNotEmpty() } ?: existing.chaptersConfig,
        )
        projects[idx] = updated
        return updated
    }

    override fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto {
        val cleanRole = request.role.trim()
        val existingAdvisors = advisors.filter { it.projectId == projectId }
        validateAdvisorCreation(existingAdvisors, cleanRole)
        val dto = AdvisorDto(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            role = cleanRole,
            name = request.name.trim(),
            nidnNip = request.nidnNip?.trim()?.takeIf { it.isNotEmpty() },
        )
        advisors.add(dto)
        return dto
    }

    override fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto {
        val idx = advisors.indexOfFirst { it.id == advisorId }
        if (idx < 0) throw ApiException(404, "Data dosen pembimbing tidak ditemukan.")
        val existing = advisors[idx]
        val nextRole = request.role?.trim()?.takeIf { it.isNotEmpty() } ?: existing.role
        validateAdvisorRoleUpdate(advisors.filter { it.projectId == existing.projectId }, advisorId, nextRole)
        val updated = existing.copy(
            role = nextRole,
            name = request.name?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name,
            nidnNip = if (request.nidnNip != null) request.nidnNip?.trim()?.takeIf { it.isNotEmpty() } else existing.nidnNip,
        )
        advisors[idx] = updated
        return updated
    }

    override fun deleteAdvisor(advisorId: String) {
        val removedSessionIds = sessions.filter { it.advisorId == advisorId }.map { it.id }.toSet()
        advisors.removeAll { it.id == advisorId }
        sessions.removeAll { it.id in removedSessionIds }
        val removedRevIds = revisions.filter { it.sessionId in removedSessionIds }.map { it.id }.toSet()
        revisions.removeAll { it.id in removedRevIds }
        links.removeAll { it.revisionItemId in removedRevIds }
    }

    override fun getSessions(projectId: String, advisorId: String?, chapter: String?, status: String?): List<SupervisionSessionDto> {
        val advMap = advisors.filter { it.projectId == projectId }.associateBy { it.id }
        val refMap = getReferences(projectId).associateBy { it.id }
        return sessions
            .filter { s ->
                s.projectId == projectId &&
                    (advisorId.isNullOrBlank() || s.advisorId == advisorId) &&
                    (chapter.isNullOrBlank() || s.chapterFocus == chapter) &&
                    (status.isNullOrBlank() || s.approvalStatus.label == status)
            }
            .map { s ->
                val adv = advMap[s.advisorId]
                val sesRevisions = revisions.filter { it.sessionId == s.id }.map { rev ->
                    val linkedRefs = links.filter { it.revisionItemId == rev.id }
                        .mapNotNull { refMap[it.journalReferenceId] }
                    rev.copy(references = linkedRefs)
                }
                s.copy(
                    advisorName = adv?.name ?: s.advisorName,
                    advisorRole = adv?.role ?: s.advisorRole,
                    revisions = sesRevisions,
                )
            }
            .sortedByDescending { it.sessionDate }
    }

    override fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto {
        val adv = advisors.firstOrNull { it.id == request.advisorId }
            ?: throw ApiException(400, "Dosen pembimbing tidak valid.")
        val dto = SupervisionSessionDto(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            advisorId = adv.id,
            advisorName = adv.name,
            advisorRole = adv.role,
            sessionDate = request.sessionDate.trim(),
            method = request.method,
            chapterFocus = request.chapterFocus.trim(),
            summaryNotes = request.summaryNotes.trim(),
            approvalStatus = ApprovalStatus.DRAFT,
        )
        sessions.add(dto)
        return dto
    }

    override fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto {
        val idx = sessions.indexOfFirst { it.id == sessionId }
        if (idx < 0) throw ApiException(404, "Sesi bimbingan tidak ditemukan.")
        val existing = sessions[idx]
        val nextAdv = request.advisorId?.let { id -> advisors.firstOrNull { it.id == id } }
        val updated = existing.copy(
            advisorId = nextAdv?.id ?: existing.advisorId,
            advisorName = nextAdv?.name ?: existing.advisorName,
            advisorRole = nextAdv?.role ?: existing.advisorRole,
            sessionDate = request.sessionDate?.trim()?.takeIf { it.isNotEmpty() } ?: existing.sessionDate,
            method = request.method ?: existing.method,
            chapterFocus = request.chapterFocus?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapterFocus,
            summaryNotes = request.summaryNotes?.trim()?.takeIf { it.isNotEmpty() } ?: existing.summaryNotes,
        )
        sessions[idx] = updated
        return getSessions(updated.projectId).first { it.id == sessionId }
    }

    override fun deleteSession(sessionId: String) {
        sessions.removeAll { it.id == sessionId }
        val removedRevIds = revisions.filter { it.sessionId == sessionId }.map { it.id }.toSet()
        revisions.removeAll { it.id in removedRevIds }
        links.removeAll { it.revisionItemId in removedRevIds }
    }

    override fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String?): SupervisionSessionDto {
        val cleanNote = advisorNote?.trim()?.takeIf { it.isNotEmpty() }
        if (status == ApprovalStatus.NEEDS_REVISION && cleanNote.isNullOrBlank()) {
            throw ApiException(400, "Catatan perbaikan dosen wajib diisi saat menandai Perlu Perbaikan.")
        }
        val idx = sessions.indexOfFirst { it.id == sessionId }
        if (idx < 0) throw ApiException(404, "Sesi bimbingan tidak ditemukan.")
        val existing = sessions[idx]
        val now = Instant.now().toString()
        val nextLog = when (status) {
            ApprovalStatus.APPROVED -> ApprovalLogDto(
                id = "log-$sessionId",
                decision = ReviewDecision.ACC,
                advisorNote = cleanNote,
                decidedAt = now,
            )
            ApprovalStatus.NEEDS_REVISION -> ApprovalLogDto(
                id = "log-$sessionId",
                decision = ReviewDecision.REQUEST_REVISION,
                advisorNote = cleanNote,
                decidedAt = now,
            )
            ApprovalStatus.DRAFT, ApprovalStatus.WAITING -> existing.latestApproval
        }
        sessions[idx] = existing.copy(approvalStatus = status, latestApproval = nextLog)

        if (status == ApprovalStatus.APPROVED || status == ApprovalStatus.NEEDS_REVISION) {
            val targetRevStatus = if (status == ApprovalStatus.APPROVED) {
                RevisionStatus.ACCEPTED
            } else {
                RevisionStatus.NEEDS_REWORK
            }
            for (i in revisions.indices) {
                val r = revisions[i]
                if (r.sessionId == sessionId && r.status == RevisionStatus.COMPLETED) {
                    revisions[i] = r.copy(status = targetRevStatus)
                }
            }
        }
        return getSessions(existing.projectId).first { it.id == sessionId }
    }

    override fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto {
        val dto = RevisionItemDto(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            chapter = request.chapter.trim(),
            description = request.description.trim(),
            priority = request.priority,
            status = request.status,
            studentProgressNote = request.studentProgressNote?.trim()?.takeIf { it.isNotEmpty() },
        )
        revisions.add(dto)
        return dto
    }

    override fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto {
        val idx = revisions.indexOfFirst { it.id == revisionId }
        if (idx < 0) throw ApiException(404, "Item revisi tidak ditemukan.")
        val existing = revisions[idx]
        val updated = existing.copy(
            chapter = request.chapter?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapter,
            description = request.description?.trim()?.takeIf { it.isNotEmpty() } ?: existing.description,
            priority = request.priority ?: existing.priority,
            status = request.status ?: existing.status,
            studentProgressNote = if (request.studentProgressNote != null) {
                request.studentProgressNote?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                existing.studentProgressNote
            },
        )
        revisions[idx] = updated
        return updated
    }

    override fun deleteRevision(revisionId: String) {
        revisions.removeAll { it.id == revisionId }
        links.removeAll { it.revisionItemId == revisionId }
    }

    override fun getReferences(projectId: String): List<JournalReferenceDto> =
        references.filter { it.projectId == projectId }.reversed().map { ref ->
            val linkedIds = links.filter { it.journalReferenceId == ref.id }.map { it.revisionItemId }
            ref.copy(linkedRevisionIds = linkedIds)
        }

    override fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto {
        val normalizedDoi = request.doi?.let(DoiNormalizer::normalize)?.takeIf { it.isNotEmpty() }
        val canonical = normalizedDoi?.let(DoiNormalizer::canonicalKey)?.takeIf { it.isNotEmpty() }
        if (canonical != null) {
            val duplicate = references.any {
                it.projectId == projectId &&
                    it.doi?.let(DoiNormalizer::canonicalKey) == canonical
            }
            if (duplicate) {
                throw ApiException(
                    statusCode = 409,
                    message = "Jurnal dengan DOI tersebut sudah tersimpan di Pustaka TA Anda.",
                    code = "DUPLICATE_DOI",
                )
            }
        }
        val dto = JournalReferenceDto(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            doi = normalizedDoi,
            title = request.title.trim(),
            authors = request.authors,
            containerTitle = request.containerTitle?.trim()?.takeIf { it.isNotEmpty() },
            publishedYear = request.publishedYear,
            isManual = request.isManual,
            url = normalizedDoi?.let(DoiNormalizer::toUrl),
        )
        references.add(dto)
        return dto
    }

    override fun deleteReference(referenceId: String) {
        references.removeAll { it.id == referenceId }
        links.removeAll { it.journalReferenceId == referenceId }
    }

    override fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto {
        val existing = links.firstOrNull {
            it.revisionItemId == revisionId && it.journalReferenceId == request.journalReferenceId
        }
        if (existing != null) return existing
        val dto = RevisionReferenceLinkDto(
            id = UUID.randomUUID().toString(),
            revisionItemId = revisionId,
            journalReferenceId = request.journalReferenceId,
            contextNote = request.contextNote?.trim()?.takeIf { it.isNotEmpty() },
        )
        links.add(dto)
        return dto
    }

    override fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) {
        links.removeAll { it.revisionItemId == revisionId && it.journalReferenceId == referenceId }
    }

    override fun getCrossrefCache(cacheKey: String, nowEpochMillis: Long): String? {
        val entry = crossrefCache[cacheKey] ?: return null
        return if (nowEpochMillis - entry.cachedAt <= LocalBimbinganStore.CROSSREF_CACHE_TTL_MILLIS) {
            entry.payload
        } else {
            null
        }
    }

    override fun putCrossrefCache(cacheKey: String, payloadJson: String, nowEpochMillis: Long) {
        crossrefCache[cacheKey] = CacheEntry(payloadJson, nowEpochMillis)
    }

    override fun seedDemoData(): StudentDto = seedDemoDataIntoStore(this)
}
