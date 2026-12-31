package com.example.cmu_8230289_8230125_8230178.presentation.profile

sealed interface ProfileEvent {
    object LoadProfile : ProfileEvent
    object LoadSightings : ProfileEvent
    data class UpdateProfile(val newName: String, val newPhotoUrl: String?, val onSuccess: () -> Unit) : ProfileEvent
    data class UpdatePassword(val newPass: String, val onSuccess: () -> Unit) : ProfileEvent
    data class ChangeLanguage(val languageCode: String, val onSuccess: () -> Unit = {}) : ProfileEvent
    data class DeleteAccount(val onSuccess: () -> Unit) : ProfileEvent
    object ClearError : ProfileEvent
}