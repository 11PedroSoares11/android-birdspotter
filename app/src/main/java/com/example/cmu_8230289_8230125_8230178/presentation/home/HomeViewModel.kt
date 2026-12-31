package com.example.cmu_8230289_8230125_8230178.presentation.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.IUserRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.IpmaWeatherRepository
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class HomeViewModel(
    private val userRepository: IUserRepository? = null,
    private val weatherRepository: IpmaWeatherRepository =
        IpmaWeatherRepository()
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _uiState = MutableStateFlow(HomeUiState())

    val uiState: StateFlow<HomeUiState> =
        _uiState.asStateFlow()

    init {
        startListeningToUser()
        loadWeatherLocations()
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.ClearError -> {
                _uiState.update {
                    it.copy(
                        errorMessage = null,
                        weatherError = null
                    )
                }
            }

            HomeEvent.RefreshData -> {
                startListeningToUser()
                loadWeatherLocations()
            }

            HomeEvent.RefreshWeather -> {
                val currentState = _uiState.value
                val selectedLocation = currentState.selectedWeatherLocation

                if (
                    selectedLocation == null ||
                    currentState.weatherLocations.isEmpty()
                ) {
                    loadWeatherLocations()
                } else {
                    loadWeatherForecast(selectedLocation)
                }
            }

            is HomeEvent.SelectWeatherLocation -> {
                _uiState.update {
                    it.copy(
                        selectedWeatherLocation = event.location,
                        weatherForecast = null,
                        weatherError = null
                    )
                }

                loadWeatherForecast(event.location)
            }
        }
    }

    private fun startListeningToUser() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update {
                        it.copy(
                            errorMessage = error.localizedMessage
                        )
                    }

                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val user = snapshot.toObject(User::class.java)
                        ?.copy(uid = snapshot.id)

                    if (user != null) {
                        _uiState.update {
                            it.copy(userProfile = user)
                        }

                        userRepository?.checkAndUpdateStreak(user)
                        checkHotAlert(user)
                    }
                }
            }
    }

    private fun checkHotAlert(user: User) {
        val uid = auth.currentUser?.uid ?: return

        viewModelScope.launch {
            try {
                val progressSnapshot = db.collection("users")
                    .document(uid)
                    .collection("user_progress")
                    .whereEqualTo("isFavorite", true)
                    .get()
                    .await()

                val favoriteSpeciesIds =
                    progressSnapshot.documents.map { it.id }

                if (favoriteSpeciesIds.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            showHotAlert = false,
                            hotAlertMessage = ""
                        )
                    }

                    return@launch
                }

                val favoriteBirdNames = mutableSetOf<String>()

                favoriteSpeciesIds.chunked(10).forEach { chunk ->
                    val speciesSnapshot = db.collection("species")
                        .whereIn(
                            com.google.firebase.firestore.FieldPath.documentId(),
                            chunk
                        )
                        .get()
                        .await()

                    speciesSnapshot.documents.forEach { doc ->
                        doc.getString("name")?.let {
                            favoriteBirdNames.add(it.trim().lowercase())
                        }
                    }
                }

                val sightingsSnapshot = db.collection("sightings")
                    .orderBy(
                        "createdAt",
                        Query.Direction.DESCENDING
                    )
                    .limit(10)
                    .get()
                    .await()

                var alertFound = false
                var alertMsg = ""

                for (doc in sightingsSnapshot.documents) {
                    val sightingUserId = doc.getString("userId") ?: ""

                    if (sightingUserId == uid) continue

                    val speciesName =
                        doc.getString("speciesName") ?: continue

                    val observerName =
                        doc.getString("observerName") ?: "Alguém"

                    if (
                        favoriteBirdNames.contains(
                            speciesName.trim().lowercase()
                        )
                    ) {
                        alertMsg =
                            "Foi avistado(a) um(a) '$speciesName' por $observerName recentemente na tua zona de interesse!"

                        alertFound = true
                        break
                    }
                }

                _uiState.update {
                    it.copy(
                        showHotAlert = alertFound,
                        hotAlertMessage = alertMsg
                    )
                }
            } catch (e: Exception) {
                Log.e(
                    "HomeViewModel",
                    "Erro ao verificar hot alert: ${e.message}",
                    e
                )

                _uiState.update {
                    it.copy(showHotAlert = false)
                }
            }
        }
    }

    private fun loadWeatherLocations() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isWeatherLoading = true,
                    weatherError = null
                )
            }

            try {
                val locations = weatherRepository.getLocations()

                val previousLocation =
                    _uiState.value.selectedWeatherLocation

                val selectedLocation =
                    locations.firstOrNull {
                        it.globalIdLocal == previousLocation?.globalIdLocal
                    }
                        ?: locations.firstOrNull {
                            it.local.equals("Porto", ignoreCase = true)
                        }
                        ?: locations.firstOrNull()

                _uiState.update {
                    it.copy(
                        weatherLocations = locations,
                        selectedWeatherLocation = selectedLocation,
                        isWeatherLoading = false
                    )
                }

                if (
                    selectedLocation != null &&
                    _uiState.value.weatherForecast == null
                ) {
                    loadWeatherForecast(selectedLocation)
                }
            } catch (e: Exception) {
                Log.e(
                    "HomeViewModel",
                    "Erro ao carregar localidades IPMA",
                    e
                )

                _uiState.update {
                    it.copy(
                        isWeatherLoading = false,
                        weatherError =
                            "Não foi possível carregar as localidades."
                    )
                }
            }
        }
    }

    private fun loadWeatherForecast(location: IpmaLocation) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isWeatherLoading = true,
                    weatherError = null
                )
            }

            try {
                val forecast = weatherRepository.getForecast(location)

                _uiState.update {
                    it.copy(
                        weatherForecast = forecast,
                        selectedWeatherLocation = location,
                        isWeatherLoading = false,
                        weatherError = null
                    )
                }
            } catch (e: Exception) {
                Log.e(
                    "HomeViewModel",
                    "Erro ao carregar meteorologia IPMA",
                    e
                )

                _uiState.update {
                    it.copy(
                        isWeatherLoading = false,
                        weatherError =
                            "Não foi possível obter a previsão meteorológica. Verifica a ligação à Internet."
                    )
                }
            }
        }
    }
}