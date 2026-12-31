package com.example.cmu_8230289_8230125_8230178.presentation.observation

import com.example.cmu_8230289_8230125_8230178.domain.model.Observation

data class ObservationUiState(
    val observations: List<Observation> = emptyList(),
    val knownSpeciesList: List<BirdSpeciesInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val showRegisterDialog: Boolean = false
)