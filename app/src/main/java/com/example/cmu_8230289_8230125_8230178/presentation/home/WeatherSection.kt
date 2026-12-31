package com.example.cmu_8230289_8230125_8230178.presentation.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaDayForecast
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherForecast
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherSection(
    locations: List<IpmaLocation>,
    selectedLocation: IpmaLocation?,
    forecast: IpmaWeatherForecast?,
    isLoading: Boolean,
    errorMessage: String?,
    onLocationSelected: (IpmaLocation) -> Unit,
    onRefresh: () -> Unit,
    isTablet: Boolean = false
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isTablet) 360.dp else 0.dp),
        shape = RoundedCornerShape(if (isTablet) 30.dp else 24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = 0.45f
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isTablet) 32.dp else 20.dp),
            verticalArrangement = if (isTablet) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(16.dp)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (isTablet) 6.dp else 3.dp)
                ) {
                    Text(
                        text = "Meteorologia",
                        style = if (isTablet) {
                            MaterialTheme.typography.titleLarge.copy(
                                fontSize = 29.sp,
                                lineHeight = 36.sp
                            )
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Previsão meteorológica do IPMA",
                        style = if (isTablet) {
                            MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.size(if (isTablet) 56.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Atualizar meteorologia",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isTablet) 28.dp else 24.dp)
                    )
                }
            }

            if (selectedLocation != null) {
                Box {
                    OutlinedButton(
                        onClick = {
                            expanded = true
                        },
                        modifier = Modifier.heightIn(min = if (isTablet) 54.dp else 0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(if (isTablet) 24.dp else 18.dp)
                        )

                        Spacer(modifier = Modifier.width(if (isTablet) 10.dp else 6.dp))

                        Text(
                            text = selectedLocation.local,
                            style = if (isTablet) {
                                MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp)
                            } else {
                                MaterialTheme.typography.bodyMedium
                            }
                        )

                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(if (isTablet) 26.dp else 24.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        }
                    ) {
                        locations.forEach { location ->
                            DropdownMenuItem(
                                text = {
                                    Text(location.local)
                                },
                                onClick = {
                                    expanded = false
                                    onLocationSelected(location)
                                }
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = if (isTablet) {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 26.sp
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium
                    }
                )
            }

            val today = forecast?.days?.firstOrNull()

            if (today != null) {
                TodayWeather(
                    day = today,
                    isTablet = isTablet
                )

                if (forecast.days.size > 1) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp)
                    ) {
                        Text(
                            text = "Próximos dias",
                            style = if (isTablet) {
                                MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp)
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(
                                rememberScrollState()
                            ),
                            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp)
                        ) {
                            forecast.days.forEachIndexed { index, day ->
                                WeatherDayCard(
                                    day = day,
                                    isToday = index == 0,
                                    isTablet = isTablet
                                )
                            }
                        }
                    }
                }
            } else if (!isLoading && errorMessage == null) {
                Text(
                    text = "A previsão meteorológica ainda não está disponível.",
                    style = if (isTablet) {
                        MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Fonte: Instituto Português do Mar e da Atmosfera (IPMA)",
                style = if (isTablet) {
                    MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TodayWeather(
    day: IpmaDayForecast,
    isTablet: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 16.dp)
    ) {
        Text(
            text = getWeatherEmoji(day.weatherTypeId),
            fontSize = if (isTablet) 68.sp else 46.sp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 5.dp)
        ) {
            Text(
                text = day.weatherDescription,
                style = if (isTablet) {
                    MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp)
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Máx. ${formatTemperature(day.maxTemperature)}  |  Mín. ${formatTemperature(day.minTemperature)}",
                style = if (isTablet) {
                    MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
                } else {
                    MaterialTheme.typography.bodyMedium
                }
            )
        }
    }

    day.precipitationProbability?.let { probability ->
        Text(
            text = "Probabilidade de precipitação: ${probability.roundToInt()}%",
            style = if (isTablet) {
                MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
            } else {
                MaterialTheme.typography.bodyMedium
            }
        )
    }

    if (!day.windDirection.isNullOrBlank()) {
        Text(
            text = buildString {
                append("Vento: ${day.windDirection}")
                if (!day.windSpeedDescription.isNullOrBlank()) {
                    append(" · ${day.windSpeedDescription}")
                }
            },
            style = if (isTablet) {
                MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
            } else {
                MaterialTheme.typography.bodyMedium
            }
        )
    }
}

@Composable
private fun WeatherDayCard(
    day: IpmaDayForecast,
    isToday: Boolean,
    isTablet: Boolean
) {
    Card(
        modifier = Modifier.width(if (isTablet) 136.dp else 108.dp),
        shape = RoundedCornerShape(if (isTablet) 20.dp else 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .padding(if (isTablet) 16.dp else 12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else 7.dp)
        ) {
            Text(
                text = if (isToday) {
                    "Hoje"
                } else {
                    formatForecastDate(day.forecastDate)
                },
                style = if (isTablet) {
                    MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                fontWeight = FontWeight.Bold
            )

            Text(
                text = getWeatherEmoji(day.weatherTypeId),
                fontSize = if (isTablet) 38.sp else 26.sp
            )

            Text(
                text = formatTemperature(day.maxTemperature),
                style = if (isTablet) {
                    MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp)
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Mín. ${formatTemperature(day.minTemperature)}",
                style = if (isTablet) {
                    MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            day.precipitationProbability?.let {
                Text(
                    text = "Chuva ${it.roundToInt()}%",
                    style = if (isTablet) {
                        MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatTemperature(
    temperature: Double?
): String {
    return temperature?.let {
        "${it.roundToInt()}°"
    } ?: "--"
}

private fun formatForecastDate(
    date: String
): String {
    return try {
        val parsedDate = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.ROOT
        ).parse(date)

        if (parsedDate != null) {
            SimpleDateFormat(
                "EEE dd/MM",
                Locale("pt", "PT")
            ).format(parsedDate)
        } else {
            date
        }
    } catch (e: Exception) {
        date
    }
}

private fun getWeatherEmoji(
    weatherTypeId: Int?
): String {
    return when (weatherTypeId) {
        1 -> "☀️"
        2, 3, 25 -> "🌤️"
        4, 5, 27 -> "☁️"
        6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 20, 23 -> "🌧️"
        16, 17, 26 -> "🌫️"
        18, 28, 29, 30 -> "❄️"
        19, 21 -> "⛈️"
        22 -> "🌡️"
        else -> "🌤️"
    }
}