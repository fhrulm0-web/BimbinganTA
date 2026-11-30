package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.LocalPdfGenerator
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExportPdfResult(val bytes: ByteArray, val fileName: String)

data class ExportPdfUiState(
    val selectedAdvisorId: String? = null,
    val fromDate: String = "",
    val toDate: String = "",
    val isExporting: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

class ExportPdfViewModel(
    private val localPdfGenerator: LocalPdfGenerator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExportPdfUiState())
    val uiState: StateFlow<ExportPdfUiState> = _uiState.asStateFlow()

    fun selectAdvisor(advisorId: String?) {
        _uiState.update { it.copy(selectedAdvisorId = advisorId, errorMessage = null) }
    }

    fun updateFromDate(value: String) {
        _uiState.update { it.copy(fromDate = value.trim(), errorMessage = null) }
    }

    fun updateToDate(value: String) {
        _uiState.update { it.copy(toDate = value.trim(), errorMessage = null) }
    }

    fun resetFilters() {
        _uiState.update { it.copy(selectedAdvisorId = null, fromDate = "", toDate = "", errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun previewSessions(allSessions: List<SupervisionSessionDto>): List<SupervisionSessionDto> {
        val state = _uiState.value
        return allSessions.filter { session ->
            val matchAdvisor = state.selectedAdvisorId == null || session.advisorId == state.selectedAdvisorId
            val matchDate = FormatUtils.isDateInRange(session.sessionDate, state.fromDate, state.toDate)
            matchAdvisor && matchDate
        }.sortedBy { it.sessionDate }
    }

    fun exportPdf(
        student: StudentDto,
        project: ThesisProjectDto,
        advisors: List<AdvisorDto>,
        allSessions: List<SupervisionSessionDto>,
        onPdfReady: (ExportPdfResult) -> Unit,
    ) {
        val state = _uiState.value
        if (!FormatUtils.isValidIsoDate(state.fromDate) || !FormatUtils.isValidIsoDate(state.toDate)) {
            _uiState.update { it.copy(errorMessage = "Format tanggal harus YYYY-MM-DD (contoh: 2026-05-01).") }
            return
        }
        val filtered = previewSessions(allSessions)
        val advisor = advisors.firstOrNull { it.id == state.selectedAdvisorId }
        val fileName = "${FormatUtils.sanitizeFileName("kartu_bimbingan_${student.nim}_${advisor?.role ?: "semua"}")}.pdf"

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null, infoMessage = null) }
            try {
                val pdfBytes = withContext(ioDispatcher) {
                    localPdfGenerator.generateControlCardPdf(
                        student = student,
                        project = project,
                        advisor = advisor,
                        sessions = filtered,
                        fromDate = state.fromDate.takeIf { it.isNotBlank() },
                        toDate = state.toDate.takeIf { it.isNotBlank() },
                    )
                }
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        infoMessage = "Kartu Kendali Bimbingan PDF berhasil dibuat (siap dicetak & TTD basah).",
                    )
                }
                onPdfReady(ExportPdfResult(bytes = pdfBytes, fileName = fileName))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.message ?: "Gagal membuat file PDF Kartu Kendali.",
                    )
                }
            }
        }
    }
}
