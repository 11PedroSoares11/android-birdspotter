package com.example.cmu_8230289_8230125_8230178.presentation.auth

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.presentation.auth.welcomeScreen.WelcomeScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.str
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WelcomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var loginClicks = 0
    private var registerClicks = 0

    @Before
    fun setUp() {
        loginClicks = 0
        registerClicks = 0
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                WelcomeScreen(
                    onNavigateToLogin = { loginClicks++ },
                    onNavigateToRegister = { registerClicks++ }
                )
            }
        }
    }

    @Test
    fun welcomeScreen_ShowsLogoAndTagline() {
        composeTestRule.onNodeWithContentDescription("Logótipo BirdSpotter").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.welcome_subtitle)).assertIsDisplayed()
    }

    @Test
    fun welcomeScreen_ShowsRegisterAndLoginButtons() {
        composeTestRule.onNodeWithText(str(R.string.welcome_register)).assertIsDisplayed().assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun clickRegister_InvokesOnlyRegisterCallback() {
        composeTestRule.onNodeWithText(str(R.string.welcome_register)).performClick()

        assertEquals(1, registerClicks)
        assertEquals(0, loginClicks)
    }

    @Test
    fun clickLogin_InvokesOnlyLoginCallback() {
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        assertEquals(1, loginClicks)
        assertEquals(0, registerClicks)
    }
}