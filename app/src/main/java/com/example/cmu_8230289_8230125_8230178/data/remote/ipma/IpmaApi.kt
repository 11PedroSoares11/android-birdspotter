package com.example.cmu_8230289_8230125_8230178.data.remote.ipma

import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaForecastResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocationsResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherTypesResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWindClassesResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface IpmaApi {

    // Lista de localidades disponíveis
    @GET("distrits-islands.json")
    suspend fun getLocations(): IpmaLocationsResponse

    // Previsão meteorológica de uma localidade
    @GET("forecast/meteorology/cities/daily/{globalIdLocal}.json")
    suspend fun getDailyForecast(
        @Path("globalIdLocal") globalIdLocal: Int
    ): IpmaForecastResponse

    // Descrições dos estados meteorológicos
    @GET("weather-type-classe.json")
    suspend fun getWeatherTypes(): IpmaWeatherTypesResponse

    // Descrições das classes de vento
    @GET("wind-speed-daily-classe.json")
    suspend fun getWindSpeedClasses(): IpmaWindClassesResponse
}
