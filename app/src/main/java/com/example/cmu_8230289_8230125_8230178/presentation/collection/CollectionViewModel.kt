package com.example.cmu_8230289_8230125_8230178.presentation.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.ICollectionRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CollectionViewModel(
    private val repository: ICollectionRepository
) : ViewModel() {

    private var collectionListener: ListenerRegistration? = null
    private var hasReceivedRemoteCollection = false

    private val _uiState = MutableStateFlow(CollectionUiState())
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    init {
        observeLocalCollection()
        listenToRemoteCollection()
    }

    private fun observeLocalCollection() {
        viewModelScope.launch {
            repository.getLocalCollection().collect { localList ->
                if (!hasReceivedRemoteCollection) {
                    updateCollection(localList, isRemote = false)
                }
            }
        }
    }

    private fun listenToRemoteCollection() {
        _uiState.update {
            it.copy(isLoading = it.birdsList.isEmpty())
        }

        collectionListener?.remove()

        collectionListener = repository.listenToUserCollection(
            onUpdate = { updatedList ->
                hasReceivedRemoteCollection = true
                updateCollection(updatedList, isRemote = true)
            },
            onError = {
                _uiState.update { it.copy(isLoading = false) }
            }
        )
    }

    private fun updateCollection(
        birds: List<BirdSpecies>,
        isRemote: Boolean
    ) {
        _uiState.update { currentState ->
            val selectedBird = currentState.selectedBird?.let { selected ->
                birds.find { it.id == selected.id }
            }

            currentState.copy(
                birdsList = birds,
                isLoading = birds.isEmpty() &&
                        !isRemote &&
                        !hasReceivedRemoteCollection,
                selectedBird = selectedBird
            )
        }
    }

    fun onEvent(event: CollectionEvent) {
        when (event) {
            is CollectionEvent.SearchQueryChanged -> {
                _uiState.update {
                    it.copy(searchQuery = event.query)
                }
            }

            is CollectionEvent.FilterTabSelected -> {
                _uiState.update {
                    val newTab =
                        if (it.selectedFilterTab == event.tab) "Todas"
                        else event.tab

                    it.copy(selectedFilterTab = newTab)
                }
            }

            is CollectionEvent.FiltersUpdated -> {
                _uiState.update {
                    it.copy(
                        selectedRegion = event.region,
                        selectedType = event.type
                    )
                }
            }

            is CollectionEvent.ToggleFavorite -> {
                toggleFavorite(
                    event.birdId,
                    event.currentFavoriteState
                )
            }

            is CollectionEvent.BirdSelected -> {
                _uiState.update {
                    it.copy(selectedBird = event.bird)
                }
            }

            is CollectionEvent.SetFilterSheetVisible -> {
                _uiState.update {
                    it.copy(showRegionTypeFilterSheet = event.isVisible)
                }
            }
        }
    }

    private fun toggleFavorite(
        birdId: String,
        currentFavoriteState: Boolean
    ) {
        viewModelScope.launch {
            val newState = !currentFavoriteState

            _uiState.update { state ->
                val updatedList = state.birdsList.map { bird ->
                    if (bird.id == birdId) {
                        bird.copy(isFavorite = newState)
                    } else {
                        bird
                    }
                }

                val updatedSelected = state.selectedBird?.let { selected ->
                    if (selected.id == birdId) {
                        selected.copy(isFavorite = newState)
                    } else {
                        selected
                    }
                }

                state.copy(
                    birdsList = updatedList,
                    selectedBird = updatedSelected
                )
            }

            repository.toggleFavorite(birdId, newState)
        }
    }

    override fun onCleared() {
        collectionListener?.remove()
        collectionListener = null
        super.onCleared()
    }
}