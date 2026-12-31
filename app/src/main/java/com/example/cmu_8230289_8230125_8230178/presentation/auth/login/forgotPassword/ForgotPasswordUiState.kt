package com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword

data class ForgotPasswordUiState(
    val email: String = "",
    val message: String? = null,
    val isSuccess: Boolean = false,
    val isLoading: Boolean = false
)