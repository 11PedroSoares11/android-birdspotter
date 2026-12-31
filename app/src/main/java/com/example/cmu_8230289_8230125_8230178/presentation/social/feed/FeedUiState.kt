package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import com.example.cmu_8230289_8230125_8230178.domain.model.Observation

data class FeedUiState(
    val observations: List<Observation> = emptyList(),
    val isLoading: Boolean = false,
    val currentFilter: FeedFilter = FeedFilter.ALL,
    val errorMessage: String? = null
)