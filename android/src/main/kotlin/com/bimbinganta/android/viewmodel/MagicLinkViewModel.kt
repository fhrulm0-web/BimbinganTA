package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MagicLinkUiState(
    val isLoading: Boolean = false,
    val isCreating: Boolean = false,
    val selectedExpiryDays: Int = 7,
    val pinInput: String = "",
    val pinError: String? = null,
    val links: List<ApprovalLinkDto> = emptyList(),
    val generatedLink: CreateApprovalLinkResponse? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

class MagicLinkViewModel(private val repository: BimbinganRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MagicLinkUiState())
    val uiState: StateFlow<MagicLinkUiState> = _uiState.asStateFlow()

    fun selectExpiryDays(days: Int) {
        if (days in listOf(3, 7, 14)) {
            _uiState.update { it.copy(selectedExpiryDays = days) }
        }
    }

    fun updatePinInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(pinInput = digitsOnly, pinError = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun clearGenerated() {
        _uiState.update { it.copy(generatedLink = null) }
    }

    fun loadLinks(sessionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val links = repository.getApprovalLinks(sessionId)
                _uiState.update { it.copy(isLoading = false, links = links) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat riwayat Magic Link.",
                    )
                }
            }
        }
    }

    fun createLink(sessionId: String, onCreated: (() -> Unit)? = null) {
        val pin = _uiState.value.pinInput.trim()
        if (pin.isNotEmpty() && (pin.length !in 4..6 || !pin.all { it.isDigit() })) {
            _uiState.update { it.copy(pinError = "PIN opsional harus terdiri dari 4–6 angka.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true, errorMessage = null, pinError = null) }
            try {
                val response = repository.createApprovalLink(
                    sessionId = sessionId,
                    request = CreateApprovalLinkRequest(
                        expiresInDays = _uiState.value.selectedExpiryDays,
                        pin = pin.ifEmpty { null },
                    ),
                )
                val updatedLinks = runCatching { repository.getApprovalLinks(sessionId) }
                    .getOrElse { listOf(response.link) + _uiState.value.links }
                _uiState.update {
                    it.copy(
                        isCreating = false,
                        generatedLink = response,
                        links = updatedLinks,
                        pinInput = "",
                        infoMessage = "Magic Link konfirmasi dosen siap dibagikan.",
                    )
                }
                onCreated?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCreating = false,
                        errorMessage = e.message ?: "Gagal membuat Magic Link konfirmasi.",
                    )
                }
            }
        }
    }

    fun revokeLink(sessionId: String, tokenId: String, onRevoked: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.revokeApprovalLink(tokenId)
                val updatedLinks = repository.getApprovalLinks(sessionId)
                val clearGen = _uiState.value.generatedLink?.link?.id == tokenId
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        links = updatedLinks,
                        generatedLink = if (clearGen) null else it.generatedLink,
                        infoMessage = "Tautan Magic Link telah dicabut.",
                    )
                }
                onRevoked?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal mencabut tautan.",
                    )
                }
            }
        }
    }
}
