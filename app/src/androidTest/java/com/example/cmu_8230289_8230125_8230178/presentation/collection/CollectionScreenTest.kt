package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.ICollectionRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.invokeCallback
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextGone
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.whenever

class CollectionScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: ICollectionRepository

    private val aguia = BirdSpecies(
        id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos",
        region = "Norte", type = "Rapina", isDiscovered = true, isFavorite = true,
        sightingsCount = 3, description = "Grande ave de rapina."
    )
    private val pardal = BirdSpecies(
        id = "2", name = "Pardal", scientificName = "Passer domesticus",
        region = "Sul", type = "Passeriforme"
    )
    private val melro = BirdSpecies(
        id = "3", name = "Melro-preto", scientificName = "Turdus merula",
        region = "Norte", type = "Passeriforme", isDiscovered = true
    )

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launch(birds: List<BirdSpecies> = listOf(aguia, pardal, melro)) {
        whenever(repository.getLocalCollection()).thenReturn(flowOf(birds))
        val viewModel = composeTestRule.onUiThread { CollectionViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { CollectionScreen(viewModel = viewModel) }
        }
        if (birds.isNotEmpty()) composeTestRule.waitUntilTextExists(birds.first().name)
    }

    @Test
    fun header_ShowsTitleAndDiscoveredCounter() {
        launch()

        composeTestRule.onNodeWithText(str(R.string.collection_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText("2/3").assertIsDisplayed()
    }

    @Test
    fun list_ShowsAllBirdsWithScientificNames() {
        launch()

        composeTestRule.onNodeWithText("Águia-real").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aquila chrysaetos").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Melro-preto").assertIsDisplayed()
    }

    @Test
    fun list_ShowsOneFavoriteButtonPerBird_AndDiscoveredIconOnlyForFoundBirds() {
        launch()

        composeTestRule.onAllNodesWithContentDescription("Favorito")
            .assertCountEquals(3)
            .assertAll(hasClickAction())
        composeTestRule.onAllNodesWithContentDescription("Descoberta").assertCountEquals(2)
    }

    @Test
    fun emptyCollection_ShowsZeroCounterAndNoCards() {
        whenever(repository.listenToUserCollection(any(), any())).doAnswer {
            it.invokeCallback(0, emptyList<BirdSpecies>())
            null
        }
        launch(birds = emptyList())

        composeTestRule.waitUntilTextExists("0/0")
        composeTestRule.onAllNodesWithContentDescription("Favorito").assertCountEquals(0)
    }

    @Test
    fun search_IgnoresAccents_AndHidesNonMatchingBirds() {
        launch()

        composeTestRule.textField(str(R.string.collection_search_placeholder)).performTextInput("aguia")

        composeTestRule.onNodeWithText("Águia-real").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pardal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Melro-preto").assertDoesNotExist()
    }

    @Test
    fun search_WithoutMatches_HidesAllCards_ButKeepsGlobalCounter() {
        launch()

        composeTestRule.textField(str(R.string.collection_search_placeholder)).performTextInput("dinossauro")

        composeTestRule.onAllNodesWithContentDescription("Favorito").assertCountEquals(0)
        composeTestRule.onNodeWithText("2/3").assertIsDisplayed()
    }

    @Test
    fun chipEncontradas_ShowsOnlyDiscoveredBirds_AndSecondClickRestoresAll() {
        launch()

        composeTestRule.onNodeWithText(str(R.string.collection_discovered)).performClick()
        composeTestRule.onNodeWithText("Pardal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Águia-real").assertIsDisplayed()
        composeTestRule.onNodeWithText("Melro-preto").assertIsDisplayed()

        composeTestRule.onNodeWithText(str(R.string.collection_discovered)).performClick()
        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
    }

    @Test
    fun chipNaoEncontradas_ShowsOnlyUndiscoveredBirds() {
        launch()

        composeTestRule.onNodeWithText(str(R.string.collection_not_discovered)).performClick()

        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Águia-real").assertDoesNotExist()
        composeTestRule.onNodeWithText("Melro-preto").assertDoesNotExist()
    }

    @Test
    fun chipFavoritos_ShowsOnlyFavoriteBirds() {
        launch()

        composeTestRule.onNodeWithText("${str(R.string.collection_favorites)} ⭐").performClick()

        composeTestRule.onNodeWithText("Águia-real").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pardal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Melro-preto").assertDoesNotExist()
    }

    @Test
    fun clickBird_OpensDetailsScreen_AndBackReturnsToList() {
        launch()

        composeTestRule.onNodeWithText("Pardal").performClick()
        composeTestRule.onNodeWithText("Detalhes da Espécie").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vezes observadas:").assertExists()

        composeTestRule.onNodeWithContentDescription("Voltar").performClick()
        composeTestRule.onNodeWithText(str(R.string.collection_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Detalhes da Espécie").assertDoesNotExist()
    }

    @Test
    fun details_ShowDataOfTheSelectedBird() {
        launch()

        composeTestRule.onNodeWithText("Águia-real").performClick()

        composeTestRule.onNodeWithText("Encontrado").assertExists()
        composeTestRule.onNodeWithText("3 vezes").assertExists()
        composeTestRule.onNodeWithText("Grande ave de rapina.").assertExists()
    }

    @Test
    fun clickFavoriteOnList_PersistsToggleInRepository() {
        launch()

        composeTestRule.onAllNodesWithContentDescription("Favorito")[1].performClick()

        verifyBlocking(repository, timeout(3_000)) { toggleFavorite("2", true) }
    }

    @Test
    fun filterSheet_SelectingRegion_FiltersTheList() {
        launch()

        composeTestRule.onNodeWithContentDescription("Filtros de Região e Tipo").performClick()
        composeTestRule.waitUntilTextExists(str(R.string.filter_sheet_title))

        composeTestRule.onNodeWithText(str(R.string.filter_all_regions)).performClick()
        composeTestRule.onNodeWithText("Sul").performClick()
        composeTestRule.onNodeWithText(str(R.string.btn_apply_filters)).performClick()

        composeTestRule.waitUntilTextGone("Melro-preto")
        composeTestRule.onNodeWithText("Pardal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Águia-real").assertDoesNotExist()
    }
}
