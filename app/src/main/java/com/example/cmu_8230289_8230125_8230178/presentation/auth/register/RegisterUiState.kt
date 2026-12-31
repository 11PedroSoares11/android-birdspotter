package com.example.cmu_8230289_8230125_8230178.presentation.auth.register

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val registerError: String? = null,
    val isRegisterSuccess: Boolean = false
)