package com.example.cmu_8230289_8230125_8230178.presentation.profile

import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.ProfileSighting

data class ProfileUiState(
    val userProfile: User = User(),
    val userSightings: List<ProfileSighting> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)