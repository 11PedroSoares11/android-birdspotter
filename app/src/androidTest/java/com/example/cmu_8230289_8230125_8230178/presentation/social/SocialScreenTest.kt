package com.example.cmu_8230289_8230125_8230178.presentation.social

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SocialScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun socialContent_ShowsHeaderAndTabs() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                SocialContent(
                    selectedTab = 0,
                    onTabSelected = {}
                )
            }
        }

        composeTestRule.waitUntilTextExists(str(R.string.social_feed))
        composeTestRule.onNodeWithText(str(R.string.nav_social)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_feed)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_rankings)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_friends)).assertIsDisplayed()
    }

    @Test
    fun socialContent_ClickTab_TriggersCallback() {
        var clickedTab = -1
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                SocialContent(
                    selectedTab = 0,
                    onTabSelected = { clickedTab = it }
                )
            }
        }

        composeTestRule.waitUntilTextExists(str(R.string.social_rankings))
        composeTestRule.onNodeWithText(str(R.string.social_rankings)).performClick()
        assertEquals(1, clickedTab)

        composeTestRule.onNodeWithText(str(R.string.social_friends)).performClick()
        assertEquals(2, clickedTab)
    }
}
