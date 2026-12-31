package com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword

sealed interface ForgotPasswordEvent {
    data class EmailChanged(val email: String) : ForgotPasswordEvent
    object SendPasswordResetClicked : ForgotPasswordEvent
}