package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

import com.example.cmu_8230289_8230125_8230178.domain.model.User

data class RankingsUiState(
    val rankingUsers: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val selectedCategory: RankingCategory = RankingCategory.SPECIES,
    val errorMessage: String? = null
)