package com.example.cmu_8230289_8230125_8230178.presentation.home

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaDayForecast
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherForecast
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import androidx.compose.ui.test.performScrollTo
import com.google.firebase.auth.FirebaseAuth
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var registerClicks = 0
    private var mapClicks = 0
    private var feedClicks = 0

    @Before
    fun setUp() {
        FirebaseAuth.getInstance().signOut()
        registerClicks = 0
        mapClicks = 0
        feedClicks = 0
    }

    private fun mountFullHomeScreen() {
        val viewModel = composeTestRule.onUiThread { HomeViewModel() }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                HomeScreen(
                    viewModel = viewModel,
                    onRegisterSightingClick = { registerClicks++ },
                    onExploreMapClick = { mapClicks++ },
                    onViewInFeedClick = { feedClicks++ }
                )
            }
        }
    }

    @Test
    fun homeScreen_ShowsLogoAndCallToAction() {
        mountFullHomeScreen()
        composeTestRule.onNodeWithText(str(R.string.welcome_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.home_ready_to_observe)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.home_register)).assertIsDisplayed().assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.home_view_map)).assertIsDisplayed().assertHasClickAction()
    }


    @Test
    fun homeScreen_WithoutHotAlert_DoesNotShowAlertCard() {
        mountFullHomeScreen()
        composeTestRule.onNodeWithText(str(R.string.home_hot_alert)).assertDoesNotExist()
        composeTestRule.onNodeWithText(str(R.string.home_view_in_feed)).assertDoesNotExist()
    }

    @Test
    fun clickRegistar_InvokesRegisterCallbackOnly() {
        mountFullHomeScreen()
        composeTestRule.onNodeWithText(str(R.string.home_register)).performClick()

        assertEquals(1, registerClicks)
        assertEquals(0, mapClicks)
    }

    @Test
    fun clickVerMapa_InvokesMapCallbackOnly() {
        mountFullHomeScreen()
        val viewMapText = str(R.string.home_view_map)
        composeTestRule.waitUntilTextExists(viewMapText)

        composeTestRule.onNodeWithText(viewMapText).performClick()

        assertEquals(1, mapClicks)
        assertEquals(0, registerClicks)
        assertEquals(0, feedClicks)
    }

    // --- Testes UI da Secção de Meteorologia IPMA (2.º Milestone) ---

    @Test
    fun weatherSection_DisplaysForecastAndAllowsLocationSelectionAndRefresh() {
        val porto = IpmaLocation("Porto", 1131200)
        val braga = IpmaLocation("Braga", 1030300)
        var selectedLocation: IpmaLocation? = null
        var refreshClicks = 0

        val forecast = IpmaWeatherForecast(
            locationName = "Porto",
            dataUpdate = "2026-12-11T10:00:00",
            days = listOf(
                IpmaDayForecast(
                    forecastDate = "2026-12-11",
                    minTemperature = 9.0,
                    maxTemperature = 17.0,
                    precipitationProbability = 15.0,
                    windDirection = "NO",
                    weatherTypeId = 1,
                    weatherDescription = "Céu limpo",
                    windSpeedDescription = "Fraco"
                ),
                IpmaDayForecast(
                    forecastDate = "2026-12-12",
                    minTemperature = 10.0,
                    maxTemperature = 16.0,
                    precipitationProbability = 40.0,
                    windDirection = "O",
                    weatherTypeId = 3,
                    weatherDescription = "Céu parcialmente nublado",
                    windSpeedDescription = "Moderado"
                )
            )
        )

        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                WeatherSection(
                    locations = listOf(porto, braga),
                    selectedLocation = porto,
                    forecast = forecast,
                    isLoading = false,
                    errorMessage = null,
                    onLocationSelected = { selectedLocation = it },
                    onRefresh = { refreshClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithText("Meteorologia").assertIsDisplayed()
        composeTestRule.onNodeWithText("Céu limpo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Máx. 17°  |  Mín. 9°").assertIsDisplayed()
        composeTestRule.onNodeWithText("Probabilidade de precipitação: 15%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vento: NO · Fraco").assertIsDisplayed()
        composeTestRule.onNodeWithText("Próximos dias").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Atualizar meteorologia").performClick()
        assertEquals(1, refreshClicks)

        composeTestRule.onNodeWithText("Porto").performClick()
        composeTestRule.onNodeWithText("Braga").performClick()
        assertEquals(braga, selectedLocation)
    }

    @Test
    fun weatherSection_ShowsErrorMessageWhenOffline() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                WeatherSection(
                    locations = emptyList(),
                    selectedLocation = null,
                    forecast = null,
                    isLoading = false,
                    errorMessage = "Não foi possível obter a previsão meteorológica.",
                    onLocationSelected = {},
                    onRefresh = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Não foi possível obter a previsão meteorológica.").assertIsDisplayed()
    }
}
