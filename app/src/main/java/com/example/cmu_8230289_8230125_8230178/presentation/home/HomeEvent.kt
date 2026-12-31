package com.example.cmu_8230289_8230125_8230178.presentation.home

import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation

sealed interface HomeEvent {

    object RefreshData : HomeEvent

    object ClearError : HomeEvent

    object RefreshWeather : HomeEvent

    data class SelectWeatherLocation(
        val location: IpmaLocation
    ) : HomeEvent
}
