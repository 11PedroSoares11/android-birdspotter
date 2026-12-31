package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

sealed interface FeedEvent {
    data class SetFilter(val filter: FeedFilter) : FeedEvent
    object RefreshFeed : FeedEvent
}