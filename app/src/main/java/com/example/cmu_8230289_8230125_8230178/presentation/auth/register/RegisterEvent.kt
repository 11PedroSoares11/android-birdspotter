package com.example.cmu_8230289_8230125_8230178.presentation.auth.register

sealed interface RegisterEvent {
    data class NameChanged(val name: String) : RegisterEvent
    data class EmailChanged(val email: String) : RegisterEvent
    data class PasswordChanged(val password: String) : RegisterEvent
    object RegisterClicked : RegisterEvent
}