package com.example.cmu_8230289_8230125_8230178.presentation.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.data.repository.IUserRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.ProfileStatisticsScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.invokeCallback
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ProfileStatisticsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IUserRepository
    private var backClicks = 0

    @Before
    fun setUp() {
        repository = mock()
        backClicks = 0
        whenever(repository.getLocalUserProfileFlow(any())).thenReturn(flowOf(null))
    }

    private fun launch(profile: User? = null, failure: Exception? = null) {
        doAnswer { invocation ->
            when {
                profile != null -> invocation.invokeCallback(0, profile)
                failure != null -> invocation.invokeCallback(1, failure)
            }
            null
        }.whenever(repository).getUserProfile(any(), any())

        val viewModel = composeTestRule.onUiThread { ProfileViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                ProfileStatisticsScreen(onBackClick = { backClicks++ }, viewModel = viewModel)
            }
        }
    }

    @Test
    fun statistics_Loaded_ShowsAllThreeCardsWithValues() {
        launch(User(uid = "u1", name = "Ana", totalObservations = 7, totalDiscovered = 4, streakDays = 3))

        composeTestRule.onNodeWithText("As Minhas Estatísticas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total de Avistamentos").assertIsDisplayed()
        composeTestRule.onNodeWithText("7").assertIsDisplayed()
        composeTestRule.onNodeWithText("Espécies Descobertas").assertIsDisplayed()
        composeTestRule.onNodeWithText("4").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dias Seguidos (Streak)").assertIsDisplayed()
        composeTestRule.onNodeWithText("3 dias").assertIsDisplayed()
    }

    @Test
    fun statistics_NewUser_ShowsZeros() {
        launch(User(uid = "u1", name = "Novo"))

        composeTestRule.onNodeWithText("0 dias").assertIsDisplayed()
    }

    @Test
    fun statistics_StillLoading_DoesNotShowCards() {
        launch()

        composeTestRule.onNodeWithText("As Minhas Estatísticas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total de Avistamentos").assertDoesNotExist()
    }

    @Test
    fun statistics_LoadFailure_ShowsErrorInsteadOfCards() {
        launch(failure = RuntimeException("Falha ao carregar perfil"))

        composeTestRule.onNodeWithText("Falha ao carregar perfil").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total de Avistamentos").assertDoesNotExist()
    }

    @Test
    fun clickBack_InvokesCallback() {
        launch(User(uid = "u1"))
        composeTestRule.onNodeWithText("← Voltar ao perfil").performClick()
        assertEquals(1, backClicks)
    }
}