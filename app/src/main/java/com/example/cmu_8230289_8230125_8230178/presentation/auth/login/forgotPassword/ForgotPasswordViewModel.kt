package com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.AuthRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(
    private val authRepository: IAuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEvent(event: ForgotPasswordEvent) {
        when (event) {
            is ForgotPasswordEvent.EmailChanged -> {
                _uiState.update { it.copy(email = event.email, message = null) }
            }
            is ForgotPasswordEvent.SendPasswordResetClicked -> {
                sendPasswordReset()
            }
        }
    }

    private fun sendPasswordReset() {
        val currentState = _uiState.value
        if (currentState.email.isBlank()) {
            _uiState.update { it.copy(message = "Por favor, introduz o teu email.", isSuccess = false) }
            return
        }

        _uiState.update { it.copy(isLoading = true, message = null) }

        viewModelScope.launch {
            try {
                authRepository.sendPasswordResetEmail(currentState.email.trim())
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccess = true,
                        message = "Email de recuperação enviado com sucesso!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccess = false,
                        message = e.message ?: "Erro ao enviar email de recuperação."
                    )
                }
            }
        }
    }
}