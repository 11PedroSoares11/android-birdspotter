package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RankingCategory {
    SPECIES,
    TOTAL_BIRDS
}

class RankingsViewModel(
    private val repository: ISocialRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RankingsUiState())
    val uiState: StateFlow<RankingsUiState> = _uiState.asStateFlow()

    private var rankingsListener: ListenerRegistration? = null

    init {
        loadRankings()
    }

    fun onEvent(event: RankingsEvent) {
        when (event) {
            is RankingsEvent.SetCategory -> {
                if (_uiState.value.selectedCategory != event.category) {
                    _uiState.update {
                        it.copy(selectedCategory = event.category)
                    }

                    loadRankings()
                }
            }

            is RankingsEvent.LoadRankings -> loadRankings()
        }
    }

    private fun loadRankings() {
        val orderField = when (_uiState.value.selectedCategory) {
            RankingCategory.SPECIES -> "totalDiscovered"
            RankingCategory.TOTAL_BIRDS -> "totalObservations"
        }

        rankingsListener?.remove()

        rankingsListener = repository.listenToRankings(
            orderField = orderField,
            onUpdate = { users ->
                _uiState.update {
                    it.copy(
                        rankingUsers = users,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            },
            onError = { error ->
                Log.e(
                    "RankingsViewModel",
                    "Erro ao atualizar rankings: ${error.message}",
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

        if (rankingsListener == null) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(isLoading = true, errorMessage = null)
                }

                try {
                    val users: List<User> =
                        repository.getRankings(orderField)

                    _uiState.update {
                        it.copy(
                            rankingUsers = users,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                } catch (e: Exception) {
                    Log.e(
                        "RankingsViewModel",
                        "Erro ao carregar rankings: ${e.message}",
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
        } else {
            _uiState.update {
                it.copy(isLoading = it.rankingUsers.isEmpty())
            }
        }
    }

    override fun onCleared() {
        rankingsListener?.remove()
        rankingsListener = null
        super.onCleared()
    }
}