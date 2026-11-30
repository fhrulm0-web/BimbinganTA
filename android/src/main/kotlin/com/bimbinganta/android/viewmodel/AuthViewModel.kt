package com.bimbinganta.android.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.StudentDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val isSubmitting: Boolean = false,
    val isRegisterMode: Boolean = false,
    val student: StudentDto? = null,
    val serverUrl: String = "",
    val errorMessage: String? = null,
)

class AuthViewModel(private val repository: BimbinganRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val url = repository.getBaseUrl()
            _uiState.update { it.copy(serverUrl = url) }
        }
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSession = true, errorMessage = null) }
            try {
                val student = repository.restoreSession()
                _uiState.update { it.copy(isCheckingSession = false, student = student) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        student = null,
                        errorMessage = e.message ?: "Gagal memeriksa sesi masuk.",
                    )
                }
            }
        }
    }

    fun toggleMode(registerMode: Boolean) {
        _uiState.update { it.copy(isRegisterMode = registerMode, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun updateServerUrl(newUrl: String) {
        viewModelScope.launch {
            repository.setBaseUrl(newUrl)
            val saved = repository.getBaseUrl()
            _uiState.update { it.copy(serverUrl = saved, errorMessage = null) }
        }
    }

    fun login(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            _uiState.update { it.copy(errorMessage = "Masukkan alamat email mahasiswa yang valid.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Kata sandi minimal 6 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val res = repository.login(AuthLoginRequest(email = cleanEmail, password = password))
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        student = res.student,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal masuk. Periksa email dan kata sandi Anda.",
                    )
                }
            }
        }
    }

    fun register(fullName: String, nim: String, studyProgram: String, email: String, password: String) {
        if (fullName.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Nama lengkap mahasiswa wajib diisi.") }
            return
        }
        if (nim.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = "NIM mahasiswa wajib diisi dengan benar.") }
            return
        }
        if (studyProgram.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Program studi/fakultas wajib diisi.") }
            return
        }
        if (email.trim().isEmpty() || !email.contains("@")) {
            _uiState.update { it.copy(errorMessage = "Masukkan alamat email yang valid.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Kata sandi minimal 6 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val res = repository.register(
                    AuthRegisterRequest(
                        email = email.trim(),
                        password = password,
                        fullName = fullName.trim(),
                        nim = nim.trim(),
                        studyProgram = studyProgram.trim(),
                    ),
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        student = res.student,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message ?: "Gagal mendaftarkan akun mahasiswa.",
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                it.copy(
                    student = null,
                    isRegisterMode = false,
                    errorMessage = null,
                )
            }
        }
    }
}
