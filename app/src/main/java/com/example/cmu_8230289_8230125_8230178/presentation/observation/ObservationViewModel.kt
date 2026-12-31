package com.example.cmu_8230289_8230125_8230178.presentation.observation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.IObservationRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.ISpeciesRepository
import java.text.Normalizer
import java.util.regex.Pattern

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BirdSpeciesInfo(
    val id: String = "",
    val name: String = "",
    val scientificName: String = "",
    val type: String = ""
)

class ObservationViewModel(
    private val observationRepository: IObservationRepository,
    private val speciesRepository: ISpeciesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ObservationUiState())

    val uiState: StateFlow<ObservationUiState> =
        _uiState.asStateFlow()

    init {
        observeLocalObservations()
        loadRecentObservations()
        loadKnownSpecies()
        syncPendingObservations()
    }

    private fun observeLocalObservations() {
        viewModelScope.launch {
            observationRepository.getLocalObservations().collect { list ->
                _uiState.update {
                    it.copy(
                        observations = list,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun syncPendingObservations() {
        viewModelScope.launch {
            observationRepository.syncUnsyncedObservations()
        }
    }

    private fun String.normalizeStr(): String {
        val normalized = Normalizer.normalize(
            this,
            Normalizer.Form.NFD
        )

        return Pattern.compile(
            "\\p{InCombiningDiacriticalMarks}+"
        )
            .matcher(normalized)
            .replaceAll("")
            .lowercase()
    }

    fun onEvent(event: ObservationEvent) {

        when (event) {

            is ObservationEvent.SetRegisterDialogVisible -> {
                _uiState.update {
                    it.copy(
                        showRegisterDialog = event.isVisible,
                        errorMessage = null
                    )
                }
            }

            is ObservationEvent.ClearError -> {
                _uiState.update {
                    it.copy(errorMessage = null)
                }
            }

            is ObservationEvent.RegisterSighting -> {
                registerSighting(
                    speciesName = event.speciesName,
                    scientificName = event.scientificName,
                    birdType = event.birdType,
                    location = event.location,
                    comments = event.comments,
                    latitude = event.latitude,
                    longitude = event.longitude,
                    imageUri = event.imageUri,
                    onSuccess = event.onSuccess
                )
            }
        }
    }

    private fun loadRecentObservations() {
        observationRepository.fetchAndCacheRecentObservations(
            onSuccess = { },
            onFailure = { }
        )
    }

    private fun loadKnownSpecies() {
        speciesRepository.getKnownSpecies(
            onSuccess = { list ->
                _uiState.update {
                    it.copy(knownSpeciesList = list)
                }
            },
            onFailure = {
                _uiState.update {
                    it.copy(knownSpeciesList = emptyList())
                }
            }
        )
    }

    private fun registerSighting(
        speciesName: String,
        scientificName: String,
        birdType: String,
        location: String,
        comments: String,
        latitude: Double,
        longitude: Double,
        imageUri: Uri?,
        onSuccess: () -> Unit
    ) {

        if (speciesName.isBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = "O nome da espécie é obrigatório."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null
            )
        }

        val normalizedQuery = speciesName.trim().normalizeStr()

        val matchedSpecies = _uiState.value.knownSpeciesList.find {
                species ->
            species.name.trim().normalizeStr() == normalizedQuery ||
                    species.scientificName.trim().normalizeStr() == normalizedQuery
        }

        val successCallback: () -> Unit = {

            _uiState.update {
                it.copy(
                    isSaving = false,
                    showRegisterDialog = false
                )
            }

            onSuccess()
        }

        val errorCallback: (String) -> Unit = { errorMsg ->

            _uiState.update {
                it.copy(
                    isSaving = false,
                    errorMessage = errorMsg
                )
            }
        }

        if (location.isBlank()) {
            observationRepository.registerSighting(
                speciesName = speciesName,
                scientificName = scientificName,
                birdType = birdType,
                comments = comments,
                latitude = latitude,
                longitude = longitude,
                imageUri = imageUri,
                matchedSpecies = matchedSpecies,
                onSuccess = successCallback,
                onError = errorCallback
            )

        } else {
            observationRepository.registerSighting(
                speciesName = speciesName,
                scientificName = scientificName,
                birdType = birdType,
                location = location,
                comments = comments,
                latitude = latitude,
                longitude = longitude,
                imageUri = imageUri,
                matchedSpecies = matchedSpecies,
                onSuccess = successCallback,
                onError = errorCallback
            )
        }
    }
}