package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectStatsDto
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RevisionWithSession(val revision: RevisionItemDto, val session: SupervisionSessionDto)

data class WorkspaceUiState(
    val activeStudentId: String? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val project: ThesisProjectDto? = null,
    val advisors: List<AdvisorDto> = emptyList(),
    val stats: ProjectStatsDto = ProjectStatsDto(),
    val sessions: List<SupervisionSessionDto> = emptyList(),
    val references: List<JournalReferenceDto> = emptyList(),
    val sessionFilterAdvisorId: String? = null,
    val sessionFilterChapter: String? = null,
    val sessionFilterStatus: ApprovalStatus? = null,
    val revisionFilterChapter: String? = null,
    val revisionFilterPriority: RevisionPriority? = null,
    val revisionFilterStatus: RevisionStatus? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
) {
    val chapters: List<String>
        get() = project?.chaptersConfig?.takeIf { it.isNotEmpty() } ?: BimbinganConstants.DEFAULT_CHAPTERS

    val filteredSessions: List<SupervisionSessionDto>
        get() = sessions.filter { session ->
            val matchAdvisor = sessionFilterAdvisorId == null || session.advisorId == sessionFilterAdvisorId
            val matchChapter = sessionFilterChapter == null || session.chapterFocus == sessionFilterChapter
            val matchStatus = sessionFilterStatus == null || session.approvalStatus == sessionFilterStatus
            matchAdvisor && matchChapter && matchStatus
        }.sortedByDescending { it.sessionDate }

    val allRevisions: List<RevisionWithSession>
        get() = sessions.flatMap { session ->
            session.revisions.map { rev -> RevisionWithSession(rev, session) }
        }

    val filteredRevisions: List<RevisionWithSession>
        get() = allRevisions.filter { (rev, _) ->
            val matchChapter = revisionFilterChapter == null || rev.chapter == revisionFilterChapter
            val matchPriority = revisionFilterPriority == null || rev.priority == revisionFilterPriority
            val matchStatus = revisionFilterStatus == null || rev.status == revisionFilterStatus
            matchChapter && matchPriority && matchStatus
        }

    val highPriorityPendingRevisions: List<RevisionWithSession>
        get() = allRevisions.filter { (rev, _) ->
            rev.priority == RevisionPriority.HIGH && !rev.status.isDone
        }

    fun findSession(sessionId: String): SupervisionSessionDto? = sessions.firstOrNull { it.id == sessionId }
}

class MainWorkspaceViewModel(private val repository: BimbinganRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkspaceUiState())
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    fun reset() {
        _uiState.value = WorkspaceUiState()
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun loadWorkspace(studentId: String? = _uiState.value.activeStudentId, silent: Boolean = false) {
        val targetStudentId = studentId ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeStudentId = targetStudentId,
                    isLoading = !silent && !it.hasLoadedOnce,
                    isRefreshing = silent || it.hasLoadedOnce,
                    errorMessage = null,
                )
            }
            try {
                refreshWorkspaceInternal(targetStudentId)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadedOnce = true,
                        errorMessage = e.message ?: "Gagal memuat data proyek Tugas Akhir.",
                    )
                }
            }
        }
    }

    private suspend fun refreshWorkspaceInternal(studentId: String) {
        val snapshot = repository.getWorkspaceSnapshot(studentId)
        _uiState.update {
            it.copy(
                activeStudentId = studentId,
                isLoading = false,
                isRefreshing = false,
                hasLoadedOnce = true,
                project = snapshot.project,
                advisors = snapshot.advisors,
                stats = snapshot.stats,
                sessions = snapshot.sessions,
                references = snapshot.references,
            )
        }
    }

    private fun runMutation(
        fallbackError: String,
        successMessage: String,
        onSuccess: (() -> Unit)? = null,
        block: suspend (studentId: String) -> Unit,
    ) {
        val studentId = _uiState.value.activeStudentId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                block(studentId)
                refreshWorkspaceInternal(studentId)
                _uiState.update { it.copy(isMutating = false, infoMessage = successMessage) }
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isMutating = false,
                        errorMessage = e.message ?: fallbackError,
                    )
                }
            }
        }
    }

    fun saveProject(title: String, academicYear: String, chapters: List<String>, onSaved: (() -> Unit)? = null) {
        val cleanTitle = title.trim()
        val cleanYear = academicYear.trim()
        val cleanChapters = chapters.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanTitle.length < 5) {
            _uiState.update { it.copy(errorMessage = "Judul skripsi/TA minimal 5 karakter.") }
            return
        }
        if (cleanYear.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Tahun akademik wajib diisi (mis. 2025/2026).") }
            return
        }
        val finalChapters = cleanChapters.ifEmpty { BimbinganConstants.DEFAULT_CHAPTERS }

        runMutation(
            fallbackError = "Gagal menyimpan proyek Tugas Akhir.",
            successMessage = "Profil proyek Tugas Akhir berhasil disimpan.",
            onSuccess = onSaved,
        ) { studentId ->
            val existing = _uiState.value.project
            if (existing == null) {
                repository.createProject(
                    studentId = studentId,
                    request = CreateProjectRequest(
                        title = cleanTitle,
                        academicYear = cleanYear,
                        chaptersConfig = finalChapters,
                    ),
                )
            } else {
                repository.updateProject(
                    existing.id,
                    UpdateProjectRequest(
                        title = cleanTitle,
                        academicYear = cleanYear,
                        chaptersConfig = finalChapters,
                    ),
                )
            }
        }
    }

    fun addAdvisor(role: String, name: String, nidnNip: String?) {
        val projectId = _uiState.value.project?.id ?: run {
            _uiState.update { it.copy(errorMessage = "Simpan judul proyek TA terlebih dahulu sebelum menambah pembimbing.") }
            return
        }
        if (_uiState.value.advisors.size >= BimbinganConstants.MAX_ADVISORS_PER_PROJECT) {
            _uiState.update {
                it.copy(errorMessage = "Maksimal ${BimbinganConstants.MAX_ADVISORS_PER_PROJECT} dosen pembimbing per proyek Tugas Akhir.")
            }
            return
        }
        if (name.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama dosen pembimbing wajib diisi.") }
            return
        }
        runMutation(
            fallbackError = "Gagal menambahkan dosen pembimbing.",
            successMessage = "Data dosen pembimbing ditambahkan.",
        ) {
            repository.createAdvisor(
                projectId,
                CreateAdvisorRequest(
                    role = role,
                    name = name.trim(),
                    nidnNip = nidnNip?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
    }

    fun updateAdvisor(advisorId: String, role: String, name: String, nidnNip: String?) {
        if (name.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama dosen pembimbing wajib diisi.") }
            return
        }
        runMutation(
            fallbackError = "Gagal memperbarui data pembimbing.",
            successMessage = "Data dosen pembimbing diperbarui.",
        ) {
            repository.updateAdvisor(
                advisorId,
                UpdateAdvisorRequest(
                    role = role,
                    name = name.trim(),
                    nidnNip = nidnNip?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
    }

    fun deleteAdvisor(advisorId: String) {
        runMutation(
            fallbackError = "Gagal menghapus dosen pembimbing.",
            successMessage = "Dosen pembimbing dihapus.",
        ) {
            repository.deleteAdvisor(advisorId)
        }
    }

    fun setSessionFilters(
        advisorId: String? = _uiState.value.sessionFilterAdvisorId,
        chapter: String? = _uiState.value.sessionFilterChapter,
        status: ApprovalStatus? = _uiState.value.sessionFilterStatus,
    ) {
        _uiState.update {
            it.copy(
                sessionFilterAdvisorId = advisorId,
                sessionFilterChapter = chapter,
                sessionFilterStatus = status,
            )
        }
    }

    fun clearSessionFilters() {
        _uiState.update {
            it.copy(
                sessionFilterAdvisorId = null,
                sessionFilterChapter = null,
                sessionFilterStatus = null,
            )
        }
    }

    fun setRevisionFilters(
        chapter: String? = _uiState.value.revisionFilterChapter,
        priority: RevisionPriority? = _uiState.value.revisionFilterPriority,
        status: RevisionStatus? = _uiState.value.revisionFilterStatus,
    ) {
        _uiState.update {
            it.copy(
                revisionFilterChapter = chapter,
                revisionFilterPriority = priority,
                revisionFilterStatus = status,
            )
        }
    }

    fun clearRevisionFilters() {
        _uiState.update {
            it.copy(
                revisionFilterChapter = null,
                revisionFilterPriority = null,
                revisionFilterStatus = null,
            )
        }
    }

    fun createSession(
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
        onCreated: ((SupervisionSessionDto) -> Unit)? = null,
    ) {
        val projectId = _uiState.value.project?.id ?: return
        if (advisorId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Pilih dosen pembimbing untuk sesi ini.") }
            return
        }
        if (summaryNotes.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Ringkasan arahan bimbingan wajib diisi.") }
            return
        }
        var createdSession: SupervisionSessionDto? = null
        runMutation(
            fallbackError = "Gagal mencatat sesi bimbingan.",
            successMessage = "Sesi bimbingan berhasil dicatat.",
            onSuccess = { createdSession?.let { onCreated?.invoke(it) } },
        ) {
            createdSession = repository.createSession(
                projectId,
                CreateSessionRequest(
                    advisorId = advisorId,
                    sessionDate = sessionDate.trim(),
                    method = method,
                    chapterFocus = chapterFocus.trim(),
                    summaryNotes = summaryNotes.trim(),
                ),
            )
        }
    }

    fun updateSession(
        sessionId: String,
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
    ) {
        if (summaryNotes.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Ringkasan arahan bimbingan tidak boleh kosong.") }
            return
        }
        runMutation(
            fallbackError = "Gagal memperbarui sesi bimbingan.",
            successMessage = "Sesi bimbingan diperbarui.",
        ) {
            repository.updateSession(
                sessionId,
                UpdateSessionRequest(
                    advisorId = advisorId,
                    sessionDate = sessionDate.trim(),
                    method = method,
                    chapterFocus = chapterFocus.trim(),
                    summaryNotes = summaryNotes.trim(),
                ),
            )
        }
    }

    fun deleteSession(sessionId: String, onDeleted: (() -> Unit)? = null) {
        runMutation(
            fallbackError = "Gagal menghapus sesi bimbingan.",
            successMessage = "Sesi bimbingan dihapus.",
            onSuccess = onDeleted,
        ) {
            repository.deleteSession(sessionId)
        }
    }

    fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null) {
        if (status == ApprovalStatus.NEEDS_REVISION && advisorNote.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Catatan dosen wajib diisi saat menandai Perlu Perbaikan.")
            }
            return
        }
        val feedback = when (status) {
            ApprovalStatus.APPROVED -> "Status sesi dicatat Diterima (ACC) & item Selesai disinkronkan ke Diterima."
            ApprovalStatus.NEEDS_REVISION -> "Catatan perbaikan dosen dicatat & item Selesai ditandai Perlu Perbaikan Ulang."
            ApprovalStatus.WAITING -> "Status sesi diperbarui menjadi Menunggu Konfirmasi Dosen."
            ApprovalStatus.DRAFT -> "Status sesi dikembalikan ke Draft Mahasiswa."
        }
        runMutation(
            fallbackError = "Gagal mencatat keputusan dosen.",
            successMessage = feedback,
        ) {
            repository.recordSessionDecision(sessionId, status, advisorNote)
        }
    }

    fun createRevision(
        sessionId: String,
        chapter: String,
        description: String,
        priority: RevisionPriority,
        status: RevisionStatus,
        studentProgressNote: String?,
    ) {
        if (description.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Deskripsi item revisi wajib diisi.") }
            return
        }
        runMutation(
            fallbackError = "Gagal menambah item revisi.",
            successMessage = "Item revisi ditambahkan.",
        ) {
            repository.createRevision(
                sessionId,
                CreateRevisionRequest(
                    chapter = chapter.trim(),
                    description = description.trim(),
                    priority = priority,
                    status = status,
                    studentProgressNote = studentProgressNote?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
    }

    fun updateRevision(
        revisionId: String,
        chapter: String? = null,
        description: String? = null,
        priority: RevisionPriority? = null,
        status: RevisionStatus? = null,
        studentProgressNote: String? = null,
    ) {
        runMutation(
            fallbackError = "Gagal memperbarui item revisi.",
            successMessage = "Item revisi diperbarui.",
        ) {
            repository.updateRevision(
                revisionId,
                UpdateRevisionRequest(
                    chapter = chapter?.trim(),
                    description = description?.trim(),
                    priority = priority,
                    status = status,
                    studentProgressNote = studentProgressNote?.trim(),
                ),
            )
        }
    }

    fun deleteRevision(revisionId: String) {
        runMutation(
            fallbackError = "Gagal menghapus item revisi.",
            successMessage = "Item revisi dihapus.",
        ) {
            repository.deleteRevision(revisionId)
        }
    }

    fun linkReferenceToRevision(revisionId: String, referenceId: String, contextNote: String? = null) {
        runMutation(
            fallbackError = "Gagal menautkan referensi jurnal.",
            successMessage = "Referensi jurnal ditautkan ke revisi.",
        ) {
            repository.linkReferenceToRevision(
                revisionId,
                LinkReferenceRequest(
                    journalReferenceId = referenceId,
                    contextNote = contextNote?.trim()?.takeIf { it.isNotEmpty() },
                ),
            )
        }
    }

    fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) {
        runMutation(
            fallbackError = "Gagal melepas tautan referensi.",
            successMessage = "Tautan referensi dilepas dari revisi.",
        ) {
            repository.unlinkReferenceFromRevision(revisionId, referenceId)
        }
    }
}
