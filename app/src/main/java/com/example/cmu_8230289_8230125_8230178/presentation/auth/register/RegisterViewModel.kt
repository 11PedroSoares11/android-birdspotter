package com.example.cmu_8230289_8230125_8230178.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.AuthRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val authRepository: IAuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onEvent(event: RegisterEvent) {
        when (event) {
            is RegisterEvent.NameChanged -> {
                _uiState.update { it.copy(name = event.name, registerError = null) }
            }
            is RegisterEvent.EmailChanged -> {
                _uiState.update { it.copy(email = event.email, registerError = null) }
            }
            is RegisterEvent.PasswordChanged -> {
                _uiState.update { it.copy(password = event.password, registerError = null) }
            }
            is RegisterEvent.RegisterClicked -> {
                registerUser()
            }
        }
    }

    private fun registerUser() {
        val currentState = _uiState.value
        if (currentState.email.isBlank() || currentState.password.isBlank() || currentState.name.isBlank()) {
            _uiState.update { it.copy(registerError = "Por favor, preenche todos os campos.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, registerError = null) }

        viewModelScope.launch {
            try {
                authRepository.register(currentState.name, currentState.email.trim(), currentState.password)
                _uiState.update { it.copy(isLoading = false, isRegisterSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        registerError = e.localizedMessage ?: "Erro desconhecido no registo."
                    )
                }
            }
        }
    }

    fun onRegisterNavigationHandled() {
        _uiState.update { it.copy(isRegisterSuccess = false) }
    }
}