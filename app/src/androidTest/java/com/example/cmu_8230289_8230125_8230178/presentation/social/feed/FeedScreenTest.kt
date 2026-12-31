package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextGone
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class FeedScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: ISocialRepository

    private val pertoDeLisboa = Observation(
        id = "1", observerName = "João", speciesName = "Pardal", birdType = "Passeriforme",
        comments = "Lindo canto", latitude = 38.7419, longitude = -9.1426
    )
    private val porto = Observation(
        id = "2", observerName = "Rita", speciesName = "Gaivota",
        latitude = 41.1579, longitude = -8.6291
    )

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen(
        sightings: List<Observation> = listOf(pertoDeLisboa, porto),
        favoriteNames: Set<String> = emptySet()
    ) {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        runBlocking {
            doReturn(sightings).whenever(repository).getAllSightings()
            doReturn(favoriteNames).whenever(repository).getFavoriteSpeciesNames(any())
        }
        val viewModel = composeTestRule.onUiThread { FeedViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { FeedScreen(viewModel = viewModel) }
        }
    }

    @Test
    fun feed_ShowsFilterButtonsAndDefaultTitle() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.feed_general)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.feed_region)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.collection_favorites)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.feed_title_all)).assertIsDisplayed()
    }

    @Test
    fun feed_ShowsSightingCards() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Pardal")

        composeTestRule.onNodeWithText("João").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gaivota").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rita").assertIsDisplayed()
    }

    @Test
    fun feed_NoSightings_ShowsEmptyMessage() {
        launchScreen(sightings = emptyList())

        composeTestRule.waitUntilTextExists(str(R.string.feed_empty_all))
    }

    @Test
    fun clickRegiao_ChangesTitleAndKeepsOnlyNearbySightings() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Gaivota")

        composeTestRule.onNodeWithText(str(R.string.feed_region)).performClick()

        composeTestRule.onNodeWithText(str(R.string.feed_title_region)).assertIsDisplayed()
        composeTestRule.waitUntilTextGone("Gaivota")
        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
    }

    @Test
    fun clickRegiao_NothingNearby_ShowsRegionEmptyMessage() {
        launchScreen(sightings = listOf(porto))
        composeTestRule.waitUntilTextExists("Gaivota")

        composeTestRule.onNodeWithText(str(R.string.feed_region)).performClick()

        composeTestRule.waitUntilTextExists(str(R.string.feed_empty_region))
    }

    @Test
    fun clickFavoritos_ShowsOnlyFavoriteSpecies() {
        launchScreen(favoriteNames = setOf("gaivota"))
        composeTestRule.waitUntilTextExists("Pardal")

        composeTestRule.onNodeWithText(str(R.string.collection_favorites)).performClick()

        composeTestRule.onNodeWithText(str(R.string.feed_title_favorites)).assertIsDisplayed()
        composeTestRule.waitUntilTextGone("Pardal")
        composeTestRule.onNodeWithText("Gaivota").assertIsDisplayed()
    }

    @Test
    fun clickFavoritos_NoFavorites_ShowsFavoritesEmptyMessage() {
        launchScreen(favoriteNames = emptySet())
        composeTestRule.waitUntilTextExists("Pardal")

        composeTestRule.onNodeWithText(str(R.string.collection_favorites)).performClick()

        composeTestRule.waitUntilTextExists(str(R.string.feed_empty_favorites))
    }

    @Test
    fun clickGeral_AfterOtherFilter_ShowsEverythingAgain() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Gaivota")
        composeTestRule.onNodeWithText(str(R.string.feed_region)).performClick()
        composeTestRule.waitUntilTextGone("Gaivota")

        composeTestRule.onNodeWithText(str(R.string.feed_general)).performClick()

        composeTestRule.waitUntilTextExists("Gaivota")
        composeTestRule.onNodeWithText(str(R.string.feed_title_all)).assertIsDisplayed()
    }

    @Test
    fun sightingCard_ShowsObserverSpeciesTypeCommentAndGps() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { SightingFeedCard(observation = pertoDeLisboa) }
        }

        composeTestRule.onNodeWithText("J").assertIsDisplayed()
        composeTestRule.onNodeWithText("João").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tipo: Passeriforme").assertIsDisplayed()
        composeTestRule.onNodeWithText("\"Lindo canto\"").assertIsDisplayed()
        val expectedGps = "GPS: ${String.format("%.4f", 38.7419)}, ${String.format("%.4f", -9.1426)}"
        composeTestRule.onNodeWithText(expectedGps).assertIsDisplayed()
    }

    @Test
    fun sightingCard_WithoutCoordinates_ShowsGeneralFieldRecord() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                SightingFeedCard(observation = Observation(observerName = "Ana", speciesName = "Corvo"))
            }
        }

        composeTestRule.onNodeWithText("Registo Geral de Campo").assertIsDisplayed()
    }

    @Test
    fun sightingCard_WithoutTypeAndComment_HidesThoseLines() {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                SightingFeedCard(observation = Observation(observerName = "Ana", speciesName = "Corvo"))
            }
        }

        composeTestRule.onNodeWithText("Tipo: ", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("\"\"").assertDoesNotExist()
    }
}
