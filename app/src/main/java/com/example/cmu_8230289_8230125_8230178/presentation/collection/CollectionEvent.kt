package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies

sealed interface CollectionEvent {
    data class SearchQueryChanged(val query: String) : CollectionEvent
    data class FilterTabSelected(val tab: String) : CollectionEvent
    data class FiltersUpdated(val region: String?, val type: String?) : CollectionEvent
    data class ToggleFavorite(val birdId: String, val currentFavoriteState: Boolean) : CollectionEvent
    data class BirdSelected(val bird: BirdSpecies?) : CollectionEvent
    data class SetFilterSheetVisible(val isVisible: Boolean) : CollectionEvent
}