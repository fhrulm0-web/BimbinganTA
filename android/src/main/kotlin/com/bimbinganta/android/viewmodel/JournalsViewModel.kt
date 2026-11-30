package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.ApiException
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.util.CitationFormatter
import com.bimbinganta.shared.util.DoiNormalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class JournalTab(val label: String) {
    DOI("Cari via DOI"),
    KEYWORD("Kata Kunci"),
    LIBRARY("Pustaka TA"),
}

data class JournalsUiState(
    val activeTab: JournalTab = JournalTab.DOI,
    val doiQuery: String = "",
    val keywordQuery: String = "",
    val libraryFilter: String = "",
    val isSearching: Boolean = false,
    val isSaving: Boolean = false,
    val lookupSource: String? = null,
    val lookupItems: List<CrossrefWorkItemDto> = emptyList(),
    val hasSearched: Boolean = false,
    val references: List<JournalReferenceDto> = emptyList(),
    val showManualDialog: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
) {
    val normalizedDoiPreview: String
        get() = DoiNormalizer.normalize(doiQuery)

    val savedDoiKeys: Set<String>
        get() = references.mapNotNull { it.doi?.let(DoiNormalizer::canonicalKey) }
            .filter { it.isNotEmpty() }
            .toSet()

    val filteredReferences: List<JournalReferenceDto>
        get() {
            val q = libraryFilter.trim().lowercase()
            if (q.isEmpty()) return references
            return references.filter { ref ->
                ref.title.lowercase().contains(q) ||
                    (ref.doi?.lowercase()?.contains(q) == true) ||
                    (ref.containerTitle?.lowercase()?.contains(q) == true) ||
                    ref.authors.any { a ->
                        listOfNotNull(a.given, a.family, a.name).joinToString(" ").lowercase().contains(q)
                    }
            }
        }
}

class JournalsViewModel(private val repository: BimbinganRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalsUiState())
    val uiState: StateFlow<JournalsUiState> = _uiState.asStateFlow()

    fun selectTab(tab: JournalTab) {
        _uiState.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun updateDoiQuery(query: String) {
        _uiState.update { it.copy(doiQuery = query, errorMessage = null) }
    }

    fun updateKeywordQuery(query: String) {
        _uiState.update { it.copy(keywordQuery = query, errorMessage = null) }
    }

    fun updateLibraryFilter(query: String) {
        _uiState.update { it.copy(libraryFilter = query) }
    }

    fun setManualDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showManualDialog = visible, errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun loadReferences(projectId: String) {
        viewModelScope.launch {
            try {
                val refs = repository.getReferences(projectId)
                _uiState.update { it.copy(references = refs) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "Gagal memuat pustaka referensi TA.")
                }
            }
        }
    }

    fun searchByDoi() {
        val normalized = DoiNormalizer.normalize(_uiState.value.doiQuery)
        if (!DoiNormalizer.isValidFormat(normalized)) {
            _uiState.update {
                it.copy(
                    errorMessage = "Format DOI tidak valid. Contoh: 10.1038/s41586-021-03292-x atau https://doi.org/10.xxxx/...",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, errorMessage = null, hasSearched = false) }
            try {
                val res = repository.lookupJournalsByDoi(normalized)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        lookupSource = res.source,
                        lookupItems = res.items,
                        errorMessage = if (res.items.isEmpty()) {
                            "DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual."
                        } else {
                            null
                        },
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        lookupItems = emptyList(),
                        lookupSource = null,
                        errorMessage = e.message
                            ?: "DOI tidak ditemukan di Crossref. Anda tetap dapat mencatat referensi secara manual.",
                    )
                }
            }
        }
    }

    fun searchByKeyword() {
        val q = _uiState.value.keywordQuery.trim()
        if (q.length < 3) {
            _uiState.update {
                it.copy(errorMessage = "Masukkan minimal 3 karakter kata kunci judul, penulis, atau topik.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, errorMessage = null, hasSearched = false) }
            try {
                val res = repository.lookupJournalsByQuery(q)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        lookupSource = res.source,
                        lookupItems = res.items.take(10),
                        errorMessage = if (res.items.isEmpty()) {
                            "Tidak ditemukan jurnal Crossref yang cocok untuk \"$q\"."
                        } else {
                            null
                        },
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        lookupItems = emptyList(),
                        lookupSource = null,
                        errorMessage =
                        e.message ?: "Gagal mencari jurnal di Crossref. Coba lagi atau gunakan input manual.",
                    )
                }
            }
        }
    }

    fun saveCrossrefWork(projectId: String, item: CrossrefWorkItemDto, onSaved: (() -> Unit)? = null) {
        val key = DoiNormalizer.canonicalKey(item.doi)
        if (key.isNotEmpty() && key in _uiState.value.savedDoiKeys) {
            _uiState.update {
                it.copy(infoMessage = "Jurnal dengan DOI ini sudah tersimpan di Pustaka TA Anda.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val saved = repository.createReference(
                    projectId,
                    CreateReferenceRequest(
                        doi = DoiNormalizer.normalize(item.doi),
                        title = item.title,
                        authors = item.authors,
                        containerTitle = item.containerTitle,
                        publishedYear = item.publishedYear,
                        isManual = false,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        references = listOf(saved) + it.references.filterNot { r -> r.id == saved.id },
                        infoMessage = "Jurnal berhasil disimpan ke Pustaka TA.",
                    )
                }
                onSaved?.invoke()
            } catch (e: ApiException) {
                val friendly = if (e.statusCode == 409) {
                    "Jurnal dengan DOI ini sudah ada di Pustaka TA Anda."
                } else {
                    e.message
                }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        infoMessage = if (e.statusCode == 409) friendly else null,
                        errorMessage = if (e.statusCode == 409) null else friendly,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = e.message ?: "Gagal menyimpan jurnal ke Pustaka TA.")
                }
            }
        }
    }

    fun saveManualReference(
        projectId: String,
        title: String,
        authorsRaw: String,
        containerTitle: String,
        yearRaw: String,
        doiRaw: String,
        onSaved: (() -> Unit)? = null,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            _uiState.update { it.copy(errorMessage = "Judul referensi minimal 3 karakter.") }
            return
        }
        val yearInt = yearRaw.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        if (yearRaw.isNotBlank() && (yearInt == null || yearInt !in 1900..2100)) {
            _uiState.update { it.copy(errorMessage = "Tahun terbit harus berupa angka 4 digit yang valid.") }
            return
        }
        val normalizedDoi = doiRaw.trim().takeIf { it.isNotEmpty() }?.let(DoiNormalizer::normalize)
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val saved = repository.createReference(
                    projectId,
                    CreateReferenceRequest(
                        doi = normalizedDoi,
                        title = cleanTitle,
                        authors = FormatUtils.parseManualAuthors(authorsRaw),
                        containerTitle = containerTitle.trim().takeIf { it.isNotEmpty() },
                        publishedYear = yearInt,
                        isManual = true,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showManualDialog = false,
                        references = listOf(saved) + it.references.filterNot { r -> r.id == saved.id },
                        activeTab = JournalTab.LIBRARY,
                        infoMessage = "Referensi manual berhasil ditambahkan ke Pustaka TA.",
                    )
                }
                onSaved?.invoke()
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = if (e.statusCode == 409) {
                            "Referensi dengan DOI tersebut sudah tersimpan di Pustaka TA."
                        } else {
                            e.message
                        },
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = e.message ?: "Gagal menyimpan referensi manual.")
                }
            }
        }
    }

    fun deleteReference(referenceId: String, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.deleteReference(referenceId)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        references = it.references.filterNot { r -> r.id == referenceId },
                        infoMessage = "Referensi dihapus dari Pustaka TA.",
                    )
                }
                onDeleted?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = e.message ?: "Gagal menghapus referensi.")
                }
            }
        }
    }

    fun formatApa7(reference: JournalReferenceDto): String = CitationFormatter.formatApa7(reference)

    fun formatIeee(reference: JournalReferenceDto): String = CitationFormatter.formatIeee(reference)
}
