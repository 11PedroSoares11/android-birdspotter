package com.example.cmu_8230289_8230125_8230178.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import org.junit.Rule
import org.junit.Test

class AppNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun BottomNavHost() {
        var currentRoute by remember { mutableStateOf(Screen.Home.route) }

        Column {
            Box(modifier = Modifier.weight(1f)) {
                when (currentRoute) {
                    Screen.Home.route -> Text("INICIO_SCREEN")
                    Screen.Collection.route -> Text("COLECAO_SCREEN")
                    Screen.Observation.route -> Text("OBSERVACAO_SCREEN")
                    Screen.Social.route -> Text("SOCIAL_SCREEN")
                    Screen.Profile.route -> Text("PERFIL_SCREEN")
                }
            }

            NavigationBar {
                val items = listOf(
                    Screen.Home,
                    Screen.Collection,
                    Screen.Observation,
                    Screen.Social,
                    Screen.Profile
                )
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = { currentRoute = screen.route }
                    )
                }
            }
        }
    }

    @Test
    fun appNavigation_StartsOnHomeScreen() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                BottomNavHost()
            }
        }

        composeTestRule.onNodeWithText("INICIO_SCREEN").assertIsDisplayed()
    }

    @Test
    fun appNavigation_SwitchTabs() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                BottomNavHost()
            }
        }

        composeTestRule.onNodeWithText("Coleção").performClick()
        composeTestRule.onNodeWithText("COLECAO_SCREEN").assertIsDisplayed()

        composeTestRule.onNodeWithText("Observação").performClick()
        composeTestRule.onNodeWithText("OBSERVACAO_SCREEN").assertIsDisplayed()

        composeTestRule.onNodeWithText("Social").performClick()
        composeTestRule.onNodeWithText("SOCIAL_SCREEN").assertIsDisplayed()

        composeTestRule.onNodeWithText("Perfil").performClick()
        composeTestRule.onNodeWithText("PERFIL_SCREEN").assertIsDisplayed()

        composeTestRule.onNodeWithText("Início").performClick()
        composeTestRule.onNodeWithText("INICIO_SCREEN").assertIsDisplayed()
    }
}