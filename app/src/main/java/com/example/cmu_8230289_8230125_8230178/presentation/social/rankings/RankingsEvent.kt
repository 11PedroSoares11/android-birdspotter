package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

sealed interface RankingsEvent {
    data class SetCategory(val category: RankingCategory) : RankingsEvent
    object LoadRankings : RankingsEvent
}