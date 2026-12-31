
package com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model

import com.google.gson.annotations.SerializedName

data class IpmaLocationsResponse(
    @SerializedName("data")
    val data: List<IpmaLocationDto> = emptyList()
)

data class IpmaLocationDto(
    @SerializedName("local")
    val local: String = "",

    @SerializedName("globalIdLocal")
    val globalIdLocal: Int? = null
)

data class IpmaForecastResponse(
    @SerializedName("data")
    val data: List<IpmaDailyForecastDto> = emptyList(),

    @SerializedName("globalIdLocal")
    val globalIdLocal: Int? = null,

    @SerializedName("dataUpdate")
    val dataUpdate: String? = null
)

data class IpmaDailyForecastDto(
    @SerializedName("forecastDate")
    val forecastDate: String = "",

    @SerializedName("precipitaProb")
    val precipitaProb: String? = null,

    @SerializedName("tMin")
    val tMin: String? = null,

    @SerializedName("tMax")
    val tMax: String? = null,

    @SerializedName("predWindDir")
    val predWindDir: String? = null,

    @SerializedName("idWeatherType")
    val idWeatherType: Int? = null,

    @SerializedName("classWindSpeed")
    val classWindSpeed: Int? = null
)

data class IpmaWeatherTypesResponse(
    @SerializedName("data")
    val data: List<IpmaWeatherTypeDto> = emptyList()
)

data class IpmaWeatherTypeDto(
    @SerializedName("idWeatherType")
    val idWeatherType: Int = -99,

    @SerializedName("descWeatherTypePT")
    val descriptionPt: String? = null
)

data class IpmaWindClassesResponse(
    @SerializedName("data")
    val data: List<IpmaWindClassDto> = emptyList()
)

data class IpmaWindClassDto(
    @SerializedName("classWindSpeed")
    val classWindSpeed: String? = null,

    @SerializedName("descClassWindSpeedDailyPT")
    val descriptionPt: String? = null
)

// Modelos utilizados pela aplicação

data class IpmaLocation(
    val local: String,
    val globalIdLocal: Int
)

data class IpmaDayForecast(
    val forecastDate: String,
    val minTemperature: Double?,
    val maxTemperature: Double?,
    val precipitationProbability: Double?,
    val windDirection: String?,
    val weatherTypeId: Int?,
    val weatherDescription: String,
    val windSpeedDescription: String?
)

data class IpmaWeatherForecast(
    val locationName: String,
    val dataUpdate: String?,
    val days: List<IpmaDayForecast>
)
