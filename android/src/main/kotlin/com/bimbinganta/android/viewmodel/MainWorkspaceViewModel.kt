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
                val current = repository.getCurrentProject(targetStudentId)
                val project = current.project
                val sessions = if (project != null) repository.getSessions(project.id) else emptyList()
                val refs = if (project != null) repository.getReferences(project.id) else emptyList()
                _uiState.update {
                    it.copy(
                        activeStudentId = targetStudentId,
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadedOnce = true,
                        project = project,
                        advisors = current.advisors,
                        stats = current.stats,
                        sessions = sessions,
                        references = refs,
                    )
                }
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

    fun saveProject(title: String, academicYear: String, chapters: List<String>, onSaved: (() -> Unit)? = null) {
        val studentId = _uiState.value.activeStudentId ?: return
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

        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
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
                loadWorkspace(studentId = studentId, silent = true)
                _uiState.update {
                    it.copy(
                        isMutating = false,
                        infoMessage = "Profil proyek Tugas Akhir berhasil disimpan.",
                    )
                }
                onSaved?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isMutating = false,
                        errorMessage = e.message ?: "Gagal menyimpan proyek Tugas Akhir.",
                    )
                }
            }
        }
    }

    fun addAdvisor(role: String, name: String, nidnNip: String?) {
        val projectId = _uiState.value.project?.id ?: run {
            _uiState.update { it.copy(errorMessage = "Simpan judul proyek TA terlebih dahulu sebelum menambah pembimbing.") }
            return
        }
        if (name.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama dosen pembimbing wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.createAdvisor(
                    projectId,
                    CreateAdvisorRequest(
                        role = role,
                        name = name.trim(),
                        nidnNip = nidnNip?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Data dosen pembimbing ditambahkan.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menambahkan dosen pembimbing.")
                }
            }
        }
    }

    fun updateAdvisor(advisorId: String, role: String, name: String, nidnNip: String?) {
        if (name.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama dosen pembimbing wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.updateAdvisor(
                    advisorId,
                    UpdateAdvisorRequest(
                        role = role,
                        name = name.trim(),
                        nidnNip = nidnNip?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Data dosen pembimbing diperbarui.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal memperbarui data pembimbing.")
                }
            }
        }
    }

    fun deleteAdvisor(advisorId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.deleteAdvisor(advisorId)
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Dosen pembimbing dihapus.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menghapus dosen pembimbing.")
                }
            }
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
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                val created = repository.createSession(
                    projectId,
                    CreateSessionRequest(
                        advisorId = advisorId,
                        sessionDate = sessionDate.trim(),
                        method = method,
                        chapterFocus = chapterFocus.trim(),
                        summaryNotes = summaryNotes.trim(),
                    ),
                )
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Sesi bimbingan berhasil dicatat.") }
                onCreated?.invoke(created)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal mencatat sesi bimbingan.")
                }
            }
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
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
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
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Sesi bimbingan diperbarui.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal memperbarui sesi bimbingan.")
                }
            }
        }
    }

    fun deleteSession(sessionId: String, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.deleteSession(sessionId)
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Sesi bimbingan dihapus.") }
                onDeleted?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menghapus sesi bimbingan.")
                }
            }
        }
    }

    fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null) {
        if (status == ApprovalStatus.NEEDS_REVISION && advisorNote.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Catatan dosen wajib diisi saat menandai Perlu Perbaikan.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.recordSessionDecision(sessionId, status, advisorNote)
                loadWorkspace(silent = true)
                val feedback = when (status) {
                    ApprovalStatus.APPROVED -> "Status sesi dicatat Diterima (ACC) & item Selesai disinkronkan ke Diterima."
                    ApprovalStatus.NEEDS_REVISION -> "Catatan perbaikan dosen dicatat & item Selesai ditandai Perlu Perbaikan Ulang."
                    ApprovalStatus.WAITING -> "Status sesi diperbarui menjadi Menunggu Konfirmasi Dosen."
                    ApprovalStatus.DRAFT -> "Status sesi dikembalikan ke Draft Mahasiswa."
                }
                _uiState.update { it.copy(isMutating = false, infoMessage = feedback) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal mencatat keputusan dosen.")
                }
            }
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
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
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
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Item revisi ditambahkan.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menambah item revisi.")
                }
            }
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
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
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
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Item revisi diperbarui.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal memperbarui item revisi.")
                }
            }
        }
    }

    fun deleteRevision(revisionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.deleteRevision(revisionId)
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Item revisi dihapus.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menghapus item revisi.")
                }
            }
        }
    }

    fun linkReferenceToRevision(revisionId: String, referenceId: String, contextNote: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.linkReferenceToRevision(
                    revisionId,
                    LinkReferenceRequest(
                        journalReferenceId = referenceId,
                        contextNote = contextNote?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Referensi jurnal ditautkan ke revisi.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal menautkan referensi jurnal.")
                }
            }
        }
    }

    fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            try {
                repository.unlinkReferenceFromRevision(revisionId, referenceId)
                loadWorkspace(silent = true)
                _uiState.update { it.copy(isMutating = false, infoMessage = "Tautan referensi dilepas dari revisi.") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMutating = false, errorMessage = e.message ?: "Gagal melepas tautan referensi.")
                }
            }
        }
    }
}
