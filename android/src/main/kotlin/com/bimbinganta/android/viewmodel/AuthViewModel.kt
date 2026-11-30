package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.shared.model.StudentDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val isSubmitting: Boolean = false,
    val student: StudentDto? = null,
    val existingProfiles: List<StudentDto> = emptyList(),
    val errorMessage: String? = null,
)

class AuthViewModel(private val repository: BimbinganRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true, errorMessage = null) }
            try {
                val profiles = repository.listLocalStudents()
                val active = repository.restoreSession()
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        student = active,
                        existingProfiles = profiles,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        student = null,
                        errorMessage = e.message ?: "Gagal memuat profil lokal.",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun createProfile(fullName: String, nim: String, studyProgram: String, email: String = "") {
        if (fullName.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama lengkap mahasiswa wajib diisi.") }
            return
        }
        if (nim.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = "NIM mahasiswa minimal 4 karakter.") }
            return
        }
        if (studyProgram.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Program studi / fakultas wajib diisi.") }
            return
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
            _uiState.update { it.copy(errorMessage = "Format email opsional tidak valid.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val created = repository.createLocalProfile(
                    fullName = fullName.trim(),
                    nim = nim.trim(),
                    studyProgram = studyProgram.trim(),
                    email = cleanEmail.ifEmpty { null },
                )
                val profiles = repository.listLocalStudents()
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        student = created,
                        existingProfiles = profiles,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal menyimpan profil mahasiswa lokal.",
                    )
                }
            }
        }
    }

    fun selectProfile(studentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val selected = repository.selectExistingProfile(studentId)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        student = selected,
                        errorMessage = if (selected == null) "Profil lokal tidak ditemukan." else null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal membuka profil mahasiswa.",
                    )
                }
            }
        }
    }

    fun seedDemoData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val demoStudent = repository.seedDemoProfile()
                val profiles = repository.listLocalStudents()
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        student = demoStudent,
                        existingProfiles = profiles,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal membuat data contoh (demo).",
                    )
                }
            }
        }
    }

    fun switchProfile() {
        viewModelScope.launch {
            repository.switchProfile()
            val profiles = repository.listLocalStudents()
            _uiState.update {
                it.copy(
                    student = null,
                    existingProfiles = profiles,
                    errorMessage = null,
                )
            }
        }
    }
}
