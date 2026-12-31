package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.example.cmu_8230289_8230125_8230178.presentation.collection.birdCard.BirdDetailsScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BirdDetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val aguia = BirdSpecies(
        id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos",
        region = "Norte", type = "Rapina", isDiscovered = true, sightingsCount = 3,
        description = "Grande ave de rapina."
    )

    private fun launch(
        bird: BirdSpecies = aguia,
        onBack: () -> Unit = {},
        onFavorite: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                BirdDetailsScreen(bird = bird, onBackClick = onBack, onToggleFavorite = onFavorite)
            }
        }
    }

    @Test
    fun details_ShowsNameScientificNameAndTitle() {
        launch()
        composeTestRule.waitUntil(5_000) {
            runCatching { composeTestRule.onNodeWithText("Águia-real").assertExists(); true }.getOrDefault(false)
        }

        composeTestRule.onNodeWithText("Detalhes da Espécie").assertIsDisplayed()
        composeTestRule.onNodeWithText("Águia-real").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aquila chrysaetos").assertIsDisplayed()
    }

    @Test
    fun details_DiscoveredBird_ShowsFoundStatusAndSightings() {
        launch()

        composeTestRule.onNodeWithText("Encontrado").assertExists()
        composeTestRule.onNodeWithText("Vezes observadas:").assertExists()
        composeTestRule.onNodeWithText("3 vezes").assertExists()
    }

    @Test
    fun details_UndiscoveredBird_ShowsNotFoundStatus() {
        launch(bird = aguia.copy(isDiscovered = false, sightingsCount = 0))

        composeTestRule.onNodeWithText("Não Encontrado").assertExists()
        composeTestRule.onNodeWithText("0 vezes").assertExists()
    }

    @Test
    fun details_ShowsTypeRegionAndDescription() {
        launch()

        composeTestRule.onNodeWithText("Tipo").assertExists()
        composeTestRule.onNodeWithText("Rapina").assertExists()
        composeTestRule.onNodeWithText("Região Habitual").assertExists()
        composeTestRule.onNodeWithText("Norte").assertExists()
        composeTestRule.onNodeWithText("Descrição:").assertExists()
        composeTestRule.onNodeWithText("Grande ave de rapina.").assertExists()
    }

    @Test
    fun details_WithoutImage_ShowsPlaceholder() {
        launch(bird = aguia.copy(imageUrl = null))
        composeTestRule.onNodeWithText("📷 Sem fotografia disponível").assertIsDisplayed()
    }

    @Test
    fun details_WithImageUrl_ShowsPhotoInsteadOfPlaceholder() {
        launch(bird = aguia.copy(imageUrl = "https://exemplo.invalid/aguia.jpg"))

        composeTestRule.onNodeWithContentDescription("Foto de Águia-real").assertExists()
        composeTestRule.onNodeWithText("📷 Sem fotografia disponível").assertDoesNotExist()
    }

    @Test
    fun clickBack_InvokesCallback() {
        var backClicks = 0
        launch(onBack = { backClicks++ })

        composeTestRule.onNodeWithContentDescription("Voltar").assertHasClickAction().performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun clickFavorite_InvokesCallback() {
        var favoriteClicks = 0
        launch(onFavorite = { favoriteClicks++ })

        composeTestRule.onNodeWithContentDescription("Favorito").assertHasClickAction().performClick()

        assertEquals(1, favoriteClicks)
    }
}
