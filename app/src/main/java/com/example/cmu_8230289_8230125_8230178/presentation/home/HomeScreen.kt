package com.example.cmu_8230289_8230125_8230178.presentation.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.ui.adaptive.isTabletDevice

private val BirdGreenDark = Color(0xFF1B5E3B)
private val BirdGreenLight = Color(0xFF5BA83A)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onRegisterSightingClick: () -> Unit = {},
    onExploreMapClick: () -> Unit = {},
    onViewInFeedClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(uiState.selectedWeatherLocation) {
        uiState.selectedWeatherLocation?.let {
            UserPreferences(context).saveWeatherLocation(it)
        }
    }

    HomeContent(
        uiState = uiState,
        onRegisterSightingClick = onRegisterSightingClick,
        onExploreMapClick = onExploreMapClick,
        onViewInFeedClick = onViewInFeedClick,
        onWeatherLocationSelected = {
            viewModel.onEvent(HomeEvent.SelectWeatherLocation(it))
        },
        onRefreshWeather = {
            viewModel.onEvent(HomeEvent.RefreshWeather)
        }
    )
}

@Composable
fun HomeContent(
    uiState: HomeUiState,
    onRegisterSightingClick: () -> Unit = {},
    onExploreMapClick: () -> Unit = {},
    onViewInFeedClick: () -> Unit = {},
    onWeatherLocationSelected: (IpmaLocation) -> Unit = {},
    onRefreshWeather: () -> Unit = {}
) {
    val isTablet = isTabletDevice()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1100.dp)
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTablet) 36.dp else 20.dp,
                    vertical = if (isTablet) 24.dp else 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(
                if (isTablet) 24.dp else 16.dp
            )
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = BirdGreenDark)) {
                        append("Bird")
                    }
                    withStyle(SpanStyle(color = BirdGreenLight)) {
                        append("Spotter")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isTablet) 10.dp else 4.dp),
                textAlign = TextAlign.Center,
                style = if (isTablet) {
                    MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 40.sp,
                        lineHeight = 48.sp
                    )
                } else {
                    MaterialTheme.typography.headlineLarge
                },
                fontWeight = FontWeight.ExtraBold
            )

            QuickActionCard(
                isTablet = false,
                onRegisterSightingClick = onRegisterSightingClick,
                onExploreMapClick = onExploreMapClick
            )

            WeatherSection(
                locations = uiState.weatherLocations,
                selectedLocation = uiState.selectedWeatherLocation,
                forecast = uiState.weatherForecast,
                isLoading = uiState.isWeatherLoading,
                errorMessage = uiState.weatherError,
                onLocationSelected = onWeatherLocationSelected,
                onRefresh = onRefreshWeather,
                isTablet = false
            )

            if (uiState.showHotAlert) {
                HotAlertCard(
                    message = uiState.hotAlertMessage,
                    isTablet = false,
                    onViewInFeedClick = onViewInFeedClick
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    isTablet: Boolean,
    onRegisterSightingClick: () -> Unit,
    onExploreMapClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isTablet) 360.dp else 0.dp),
        shape = RoundedCornerShape(if (isTablet) 30.dp else 24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isTablet) 36.dp else 24.dp),
            verticalArrangement = if (isTablet) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(16.dp)
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    if (isTablet) 14.dp else 6.dp
                )
            ) {
                Text(
                    text = stringResource(R.string.home_ready_to_observe),
                    style = if (isTablet) {
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = 29.sp,
                            lineHeight = 36.sp
                        )
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text(
                    text = stringResource(R.string.home_card_desc),
                    style = if (isTablet) {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 19.sp,
                            lineHeight = 28.sp
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    lineHeight = if (isTablet) 28.sp else 20.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 12.dp)
            ) {
                Button(
                    onClick = onRegisterSightingClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isTablet) 62.dp else 48.dp),
                    shape = RoundedCornerShape(if (isTablet) 16.dp else 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTablet) 24.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isTablet) 10.dp else 8.dp))
                    Text(
                        text = stringResource(R.string.home_register),
                        style = if (isTablet) {
                            MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp)
                        } else {
                            MaterialTheme.typography.labelLarge
                        }
                    )
                }

                OutlinedButton(
                    onClick = onExploreMapClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isTablet) 62.dp else 48.dp),
                    shape = RoundedCornerShape(if (isTablet) 16.dp else 12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTablet) 24.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isTablet) 10.dp else 8.dp))
                    Text(
                        text = stringResource(R.string.home_view_map),
                        style = if (isTablet) {
                            MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp)
                        } else {
                            MaterialTheme.typography.labelLarge
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HotAlertCard(
    message: String,
    isTablet: Boolean,
    onViewInFeedClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isTablet) 260.dp else 0.dp),
        shape = RoundedCornerShape(if (isTablet) 30.dp else 24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFEBEE)
        )
    ) {
        Column(
            modifier = Modifier.padding(if (isTablet) 32.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 22.dp else 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 20.dp else 16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 64.dp else 52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFE53935),
                        modifier = Modifier.size(if (isTablet) 34.dp else 28.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_hot_alert),
                        style = if (isTablet) {
                            MaterialTheme.typography.titleMedium.copy(fontSize = 24.sp)
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC62828)
                    )

                    Text(
                        text = message,
                        style = if (isTablet) {
                            MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = Color(0xFF424242),
                        lineHeight = if (isTablet) 27.sp else 20.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onViewInFeedClick,
                    modifier = Modifier.height(if (isTablet) 54.dp else 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE53935),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.home_view_in_feed),
                        style = if (isTablet) {
                            MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp)
                        } else {
                            MaterialTheme.typography.labelLarge
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTablet) 20.dp else 16.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Home - Modo Claro")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Home - Modo Escuro"
)
@Composable
fun HomeScreenPreview() {
    MaterialTheme {
        HomeContent(
            uiState = HomeUiState(
                userProfile = User(
                    totalDiscovered = 14,
                    streakDays = 5
                ),
                showHotAlert = true,
                hotAlertMessage = "Foi avistada uma Águia-real a menos de 5km de ti!"
            ),
            onRegisterSightingClick = {},
            onExploreMapClick = {},
            onViewInFeedClick = {}
        )
    }
}