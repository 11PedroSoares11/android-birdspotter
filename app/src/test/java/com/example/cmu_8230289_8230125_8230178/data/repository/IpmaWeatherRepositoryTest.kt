package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.IpmaApi
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaDailyForecastDto
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaForecastResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocationDto
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocationsResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherTypeDto
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherTypesResponse
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWindClassDto
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWindClassesResponse
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class IpmaWeatherRepositoryTest {

    private lateinit var api: IpmaApi
    private lateinit var repository: IpmaWeatherRepository

    @Before
    fun setUp() {
        api = mock()
        repository = IpmaWeatherRepository(api)
    }

    @Test
    fun getLocations_FiltersInvalidDeduplicatesTrimsAndSortsAlphabetically() = runTest {
        whenever(api.getLocations()).thenReturn(
            IpmaLocationsResponse(
                data = listOf(
                    IpmaLocationDto(local = "  Porto  ", globalIdLocal = 1131200),
                    IpmaLocationDto(local = "Aveiro", globalIdLocal = 1010500),
                    IpmaLocationDto(local = "Porto Duplicado", globalIdLocal = 1131200),
                    IpmaLocationDto(local = "Sem ID", globalIdLocal = null),
                    IpmaLocationDto(local = "   ", globalIdLocal = 9999999)
                )
            )
        )

        val result = repository.getLocations()

        assertThat(result).containsExactly(
            IpmaLocation(local = "Aveiro", globalIdLocal = 1010500),
            IpmaLocation(local = "Porto", globalIdLocal = 1131200)
        ).inOrder()
    }

    @Test
    fun getForecast_MapsTemperaturesDescriptionsAndWindProperly() = runTest {
        val porto = IpmaLocation(local = "Porto", globalIdLocal = 1131200)
        whenever(api.getDailyForecast(1131200)).thenReturn(
            IpmaForecastResponse(
                globalIdLocal = 1131200,
                dataUpdate = "2026-12-11T10:00:00",
                data = listOf(
                    IpmaDailyForecastDto(
                        forecastDate = "2026-12-11",
                        tMin = "9.5",
                        tMax = "17.2",
                        precipitaProb = "20.0",
                        predWindDir = "NO",
                        idWeatherType = 1,
                        classWindSpeed = 2
                    )
                )
            )
        )
        whenever(api.getWeatherTypes()).thenReturn(
            IpmaWeatherTypesResponse(
                data = listOf(IpmaWeatherTypeDto(idWeatherType = 1, descriptionPt = "Céu limpo"))
            )
        )
        whenever(api.getWindSpeedClasses()).thenReturn(
            IpmaWindClassesResponse(
                data = listOf(IpmaWindClassDto(classWindSpeed = "2", descriptionPt = "Moderado"))
            )
        )

        val forecast = repository.getForecast(porto)

        assertThat(forecast.locationName).isEqualTo("Porto")
        assertThat(forecast.dataUpdate).isEqualTo("2026-12-11T10:00:00")
        assertThat(forecast.days).hasSize(1)

        val day = forecast.days.first()
        assertThat(day.forecastDate).isEqualTo("2026-12-11")
        assertThat(day.minTemperature).isEqualTo(9.5)
        assertThat(day.maxTemperature).isEqualTo(17.2)
        assertThat(day.precipitationProbability).isEqualTo(20.0)
        assertThat(day.windDirection).isEqualTo("NO")
        assertThat(day.weatherDescription).isEqualTo("Céu limpo")
        assertThat(day.windSpeedDescription).isEqualTo("Moderado")
    }

    @Test
    fun getForecast_WhenAuxEndpointsFail_UsesFallbackWeatherDescriptions() = runTest {
        val lisboa = IpmaLocation(local = "Lisboa", globalIdLocal = 1110600)
        whenever(api.getDailyForecast(1110600)).thenReturn(
            IpmaForecastResponse(
                data = listOf(
                    IpmaDailyForecastDto(
                        forecastDate = "2026-12-11",
                        tMin = "11.0",
                        tMax = "16.0",
                        precipitaProb = "80.0",
                        idWeatherType = 6,
                        classWindSpeed = 1
                    ),
                    IpmaDailyForecastDto(
                        forecastDate = "2026-12-12",
                        idWeatherType = null
                    )
                )
            )
        )
        whenever(api.getWeatherTypes()).thenThrow(RuntimeException("Erro tipos"))
        whenever(api.getWindSpeedClasses()).thenThrow(RuntimeException("Erro vento"))

        val forecast = repository.getForecast(lisboa)

        assertThat(forecast.days).hasSize(2)
        assertThat(forecast.days[0].weatherDescription).isEqualTo("Aguaceiros ou chuva")
        assertThat(forecast.days[0].windSpeedDescription).isNull()
        assertThat(forecast.days[1].weatherDescription).isEqualTo("Sem informação meteorológica")
    }

    @Test
    fun getForecast_WhenPrimaryEndpointFails_ThrowsException() = runTest {
        val porto = IpmaLocation(local = "Porto", globalIdLocal = 1131200)
        whenever(api.getDailyForecast(1131200)).thenThrow(RuntimeException("Sem rede"))

        var thrown: Throwable? = null
        try {
            repository.getForecast(porto)
        } catch (e: Throwable) {
            thrown = e
        }

        assertThat(thrown).isInstanceOf(RuntimeException::class.java)
        assertThat(thrown?.message).isEqualTo("Sem rede")
    }
}