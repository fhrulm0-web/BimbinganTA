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
    val infoMessage: String? = null,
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

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun validateProfileInput(fullName: String, nim: String, studyProgram: String, email: String): String? {
        if (fullName.trim().length < 2) return "Nama lengkap mahasiswa wajib diisi."
        if (nim.trim().length < 4) return "NIM mahasiswa minimal 4 karakter."
        if (studyProgram.trim().length < 2) return "Program studi / fakultas wajib diisi."
        val cleanEmail = email.trim()
        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
            return "Format email opsional tidak valid."
        }
        return null
    }

    fun createProfile(fullName: String, nim: String, studyProgram: String, email: String = "") {
        val validationError = validateProfileInput(fullName, nim, studyProgram, email)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        val cleanEmail = email.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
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

    fun updateProfile(
        studentId: String,
        fullName: String,
        nim: String,
        studyProgram: String,
        email: String = "",
        onUpdated: (() -> Unit)? = null,
    ) {
        val validationError = validateProfileInput(fullName, nim, studyProgram, email)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        val cleanEmail = email.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
            try {
                val updated = repository.updateLocalProfile(
                    studentId = studentId,
                    fullName = fullName.trim(),
                    nim = nim.trim(),
                    studyProgram = studyProgram.trim(),
                    email = cleanEmail.ifEmpty { null },
                )
                val profiles = repository.listLocalStudents()
                _uiState.update { state ->
                    state.copy(
                        isSubmitting = false,
                        student = if (state.student?.id == studentId) updated else state.student,
                        existingProfiles = profiles,
                        errorMessage = null,
                        infoMessage = "Profil mahasiswa diperbarui.",
                    )
                }
                onUpdated?.invoke()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal memperbarui profil mahasiswa.",
                    )
                }
            }
        }
    }

    fun deleteProfile(studentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
            try {
                repository.deleteLocalProfile(studentId)
                val profiles = repository.listLocalStudents()
                _uiState.update { state ->
                    state.copy(
                        isSubmitting = false,
                        student = if (state.student?.id == studentId) null else state.student,
                        existingProfiles = profiles,
                        errorMessage = null,
                        infoMessage = "Profil mahasiswa dihapus.",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal menghapus profil mahasiswa.",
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
