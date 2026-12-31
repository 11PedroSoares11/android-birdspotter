package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.whenever

class RankingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: ISocialRepository

    private val ana = User(uid = "1", name = "Ana", bio = "Ornitóloga", totalDiscovered = 20, totalObservations = 10)
    private val rui = User(uid = "2", name = "Rui", totalDiscovered = 5, totalObservations = 90)

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen(bySpecies: List<User> = listOf(ana, rui), byObservations: List<User> = listOf(rui, ana)) {
        runBlocking {
            whenever(repository.getRankings("totalDiscovered")).thenReturn(bySpecies)
            whenever(repository.getRankings("totalObservations")).thenReturn(byObservations)
        }
        val viewModel = composeTestRule.onUiThread { RankingsViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { RankingsScreen(viewModel = viewModel) }
        }
    }

    @Test
    fun rankings_ShowsBothCategoryButtons() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.rankings_total_species)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.rankings_total_birds)).assertIsDisplayed()
    }

    @Test
    fun rankings_BySpeciesByDefault_ShowsPositionsNamesAndScores() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Ana")

        composeTestRule.onNodeWithText("#1").assertIsDisplayed()
        composeTestRule.onNodeWithText("#2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ana").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rui").assertIsDisplayed()
        composeTestRule.onNodeWithText("20 ${str(R.string.species_suffix)}").assertIsDisplayed()
        composeTestRule.onNodeWithText("5 ${str(R.string.species_suffix)}").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ornitóloga").assertIsDisplayed()
        verifyBlocking(repository) { getRankings("totalDiscovered") }
    }

    @Test
    fun rankings_SwitchToTotalAves_LoadsAndShowsObservationScores() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Ana")

        composeTestRule.onNodeWithText(str(R.string.rankings_total_birds)).performClick()

        composeTestRule.waitUntilTextExists("90 ${str(R.string.birds_suffix)}")
        composeTestRule.onNodeWithText("10 ${str(R.string.birds_suffix)}").assertIsDisplayed()
        composeTestRule.onNodeWithText("20 ${str(R.string.species_suffix)}").assertDoesNotExist()
        verifyBlocking(repository, timeout(3_000)) { getRankings("totalObservations") }
    }

    @Test
    fun rankings_EmptyRanking_ShowsEmptyMessage() {
        launchScreen(bySpecies = emptyList())

        composeTestRule.waitUntilTextExists(str(R.string.rankings_empty))
        composeTestRule.onNodeWithText("#1").assertDoesNotExist()
    }

    @Test
    fun rankingItemCard_Species_ShowsPositionInitialNameAndScore() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                RankingItemCard(position = 1, user = ana, category = RankingCategory.SPECIES)
            }
        }

        composeTestRule.onNodeWithText("#1").assertIsDisplayed()
        composeTestRule.onNodeWithText("A").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ana").assertIsDisplayed()
        composeTestRule.onNodeWithText("20 ${str(R.string.species_suffix)}").assertIsDisplayed()
    }

    @Test
    fun rankingItemCard_TotalBirds_ShowsObservationScore() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                RankingItemCard(position = 2, user = rui, category = RankingCategory.TOTAL_BIRDS)
            }
        }

        composeTestRule.onNodeWithText("#2").assertIsDisplayed()
        composeTestRule.onNodeWithText("90 ${str(R.string.birds_suffix)}").assertIsDisplayed()
    }

    @Test
    fun rankingItemCard_WithoutBio_DoesNotShowBioLine() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                RankingItemCard(position = 3, user = rui, category = RankingCategory.SPECIES)
            }
        }

        composeTestRule.onNodeWithText("Rui").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ornitóloga").assertDoesNotExist()
    }
}
