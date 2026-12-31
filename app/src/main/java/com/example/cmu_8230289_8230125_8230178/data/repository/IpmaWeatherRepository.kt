package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.IpmaRetrofitClient
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaDayForecast
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherForecast
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.IpmaApi

class IpmaWeatherRepository(
    private val api: IpmaApi = IpmaRetrofitClient.api
) {

    suspend fun getLocations(): List<IpmaLocation> {

        return api.getLocations().data
            .mapNotNull { location ->

                val id = location.globalIdLocal
                    ?: return@mapNotNull null

                val name = location.local.trim()

                if (name.isBlank()) {
                    null
                } else {
                    IpmaLocation(
                        local = name,
                        globalIdLocal = id
                    )
                }
            }
            .distinctBy { it.globalIdLocal }
            .sortedBy { it.local }
    }

    suspend fun getForecast(
        location: IpmaLocation
    ): IpmaWeatherForecast {

        val response = api.getDailyForecast(
            location.globalIdLocal
        )

        val weatherDescriptions = runCatching {
            api.getWeatherTypes().data.associate {
                it.idWeatherType to it.descriptionPt.orEmpty()
            }
        }.getOrDefault(emptyMap())

        val windDescriptions = runCatching {
            api.getWindSpeedClasses().data.mapNotNull { item ->

                val id = item.classWindSpeed?.toIntOrNull()
                    ?: return@mapNotNull null

                id to item.descriptionPt.orEmpty()
            }.toMap()
        }.getOrDefault(emptyMap())

        val days = response.data.map { item ->

            val weatherId = item.idWeatherType

            IpmaDayForecast(
                forecastDate = item.forecastDate,

                minTemperature = item.tMin?.toDoubleOrNull(),

                maxTemperature = item.tMax?.toDoubleOrNull(),

                precipitationProbability =
                    item.precipitaProb?.toDoubleOrNull(),

                windDirection = item.predWindDir,

                weatherTypeId = weatherId,

                weatherDescription =
                    weatherId?.let { weatherDescriptions[it] }
                        ?.takeIf { it.isNotBlank() }
                        ?: getFallbackWeatherDescription(weatherId),

                windSpeedDescription =
                    item.classWindSpeed?.let {
                        windDescriptions[it]
                    }
            )
        }

        return IpmaWeatherForecast(
            locationName = location.local,
            dataUpdate = response.dataUpdate,
            days = days
        )
    }

    private fun getFallbackWeatherDescription(
        id: Int?
    ): String {

        return when (id) {
            1 -> "Céu limpo"
            2 -> "Céu pouco nublado"
            3 -> "Céu parcialmente nublado"
            4 -> "Céu muito nublado ou encoberto"
            5 -> "Nuvens altas"
            6 -> "Aguaceiros ou chuva"
            7 -> "Aguaceiros fracos"
            8 -> "Aguaceiros fortes"
            9 -> "Chuva ou aguaceiros"
            10 -> "Chuva fraca ou chuvisco"
            11 -> "Chuva forte"
            12 -> "Períodos de chuva"
            13 -> "Períodos de chuva fraca"
            14 -> "Períodos de chuva forte"
            15 -> "Chuvisco"
            16 -> "Neblina"
            17 -> "Nevoeiro"
            18 -> "Neve"
            19 -> "Trovoada"
            20 -> "Aguaceiros e possibilidade de trovoada"
            21 -> "Granizo"
            22 -> "Geada"
            23 -> "Chuva e possibilidade de trovoada"
            24 -> "Nebulosidade convectiva"
            25 -> "Céu com períodos de muito nublado"
            26 -> "Nevoeiro"
            27 -> "Céu nublado"
            28 -> "Aguaceiros de neve"
            29, 30 -> "Chuva e neve"
            else -> "Sem informação meteorológica"
        }
    }
}
