
package com.example.cmu_8230289_8230125_8230178.presentation.home

import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherForecast

data class HomeUiState(

    val userProfile: User = User(),

    val showHotAlert: Boolean = false,

    val hotAlertMessage: String = "",

    val isLoading: Boolean = false,

    val errorMessage: String? = null,

    val weatherLocations: List<IpmaLocation> = emptyList(),

    val selectedWeatherLocation: IpmaLocation? = null,

    val weatherForecast: IpmaWeatherForecast? = null,

    val isWeatherLoading: Boolean = false,

    val weatherError: String? = null
)
