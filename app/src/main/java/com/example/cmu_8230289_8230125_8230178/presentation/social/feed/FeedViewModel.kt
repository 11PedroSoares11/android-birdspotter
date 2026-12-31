package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class FeedFilter {
    ALL,
    REGION,
    FAVORITES
}

class FeedViewModel(
    private val repository: ISocialRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var sightingsListener: ListenerRegistration? = null
    private var favoritesListener: ListenerRegistration? = null

    private var allSightings: List<Observation> = emptyList()
    private var favoriteSpeciesNames: Set<String> = emptySet()

    init {
        startRealtimeUpdates()
    }

    private fun startRealtimeUpdates() {
        val currentUserId = repository.getCurrentUserId()

        sightingsListener = repository.listenToAllSightings(
            onUpdate = { sightings ->
                allSightings = sightings
                applyCurrentFilter()
            },
            onError = { error ->
                Log.e(
                    "FeedViewModel",
                    "Erro ao atualizar o feed: ${error.message}",
                    error
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage
                    )
                }
            }
        )

        if (currentUserId.isNotBlank()) {
            favoritesListener = repository.listenToFavoriteSpeciesNames(
                currentUserId = currentUserId,
                onUpdate = { names ->
                    favoriteSpeciesNames = names

                    if (_uiState.value.currentFilter == FeedFilter.FAVORITES) {
                        applyCurrentFilter()
                    }
                },
                onError = { error ->
                    Log.e(
                        "FeedViewModel",
                        "Erro ao atualizar favoritos: ${error.message}",
                        error
                    )
                }
            )
        }

        if (sightingsListener == null) {
            loadFeed()
        }
    }

    fun onEvent(event: FeedEvent) {
        when (event) {
            is FeedEvent.SetFilter -> {
                if (_uiState.value.currentFilter != event.filter) {
                    _uiState.update {
                        it.copy(currentFilter = event.filter)
                    }

                    if (allSightings.isEmpty() && sightingsListener == null) {
                        loadFeed()
                    } else {
                        applyCurrentFilter()
                    }
                }
            }

            is FeedEvent.RefreshFeed -> refreshFeed()
        }
    }

    fun loadFeed() {
        if (sightingsListener != null) return
        refreshFeed()
    }

    private fun refreshFeed() {
        val currentUserId = repository.getCurrentUserId()

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            try {
                allSightings = repository.getAllSightings()

                if (
                    _uiState.value.currentFilter == FeedFilter.FAVORITES &&
                    favoritesListener == null &&
                    currentUserId.isNotBlank()
                ) {
                    favoriteSpeciesNames =
                        repository.getFavoriteSpeciesNames(currentUserId)
                }

                applyCurrentFilter()
            } catch (e: Exception) {
                Log.e(
                    "FeedViewModel",
                    "Erro ao carregar avistamentos: ${e.message}",
                    e
                )

                _uiState.update {
                    it.copy(
                        errorMessage = e.localizedMessage,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun applyCurrentFilter() {
        val currentUserId = repository.getCurrentUserId()
        val filter = _uiState.value.currentFilter

        viewModelScope.launch {
            try {
                if (
                    filter == FeedFilter.FAVORITES &&
                    favoritesListener == null &&
                    currentUserId.isNotBlank()
                ) {
                    favoriteSpeciesNames =
                        repository.getFavoriteSpeciesNames(currentUserId)
                }

                val filtered = when (filter) {
                    FeedFilter.ALL -> allSightings

                    FeedFilter.REGION -> {
                        val userLat = 38.7369
                        val userLon = -9.1426

                        allSightings.filter { sighting ->
                            if (
                                sighting.latitude != 0.0 &&
                                sighting.longitude != 0.0
                            ) {
                                calculateDistanceMeters(
                                    userLat,
                                    userLon,
                                    sighting.latitude,
                                    sighting.longitude
                                ) <= 1000.0
                            } else {
                                true
                            }
                        }
                    }

                    FeedFilter.FAVORITES -> {
                        allSightings.filter { sighting ->
                            favoriteSpeciesNames.contains(
                                sighting.speciesName.trim().lowercase()
                            )
                        }
                    }
                }

                _uiState.update {
                    it.copy(
                        observations = filtered,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e(
                    "FeedViewModel",
                    "Erro ao aplicar filtro do feed: ${e.message}",
                    e
                )

                _uiState.update {
                    it.copy(
                        errorMessage = e.localizedMessage,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun calculateDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadius = 6371e3

        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)

        val deltaPhi = Math.toRadians(lat2 - lat1)
        val deltaLambda = Math.toRadians(lon2 - lon1)

        val a = sin(deltaPhi / 2).pow(2) +
                cos(phi1) *
                cos(phi2) *
                sin(deltaLambda / 2).pow(2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return earthRadius * c
    }

    override fun onCleared() {
        sightingsListener?.remove()
        favoritesListener?.remove()

        sightingsListener = null
        favoritesListener = null

        super.onCleared()
    }
}