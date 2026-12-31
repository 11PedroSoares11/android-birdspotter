package com.example.cmu_8230289_8230125_8230178.presentation.observation

import android.net.Uri

sealed interface ObservationEvent {

    data class RegisterSighting(
        val speciesName: String,
        val scientificName: String,
        val birdType: String,
        val location: String = "",
        val comments: String,
        val latitude: Double,
        val longitude: Double,
        val imageUri: Uri?,
        val onSuccess: () -> Unit
    ) : ObservationEvent

    data class SetRegisterDialogVisible(
        val isVisible: Boolean
    ) : ObservationEvent

    object ClearError : ObservationEvent
}