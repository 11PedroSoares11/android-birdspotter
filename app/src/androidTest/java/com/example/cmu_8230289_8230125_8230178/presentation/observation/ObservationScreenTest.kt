package com.example.cmu_8230289_8230125_8230178.presentation.observation

import android.content.res.Configuration
import android.location.Location
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextGone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class ObservationScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleSpecies = listOf(
        BirdSpeciesInfo(
            id = "1",
            name = "Poupa",
            scientificName = "Upupa epops",
            type = "Bucerotiforme"
        ),
        BirdSpeciesInfo(
            id = "2",
            name = "Pardal-comum",
            scientificName = "Passer domesticus",
            type = "Passeriforme"
        )
    )

    private val portoLocation = Location("gps").apply {
        latitude = 41.157900
        longitude = -8.629100
        accuracy = 10f
    }

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        runBlocking {
            UserPreferences(context).saveLanguage("pt")
        }
    }

    private fun ptStr(@StringRes id: Int): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag("pt"))
        return context.createConfigurationContext(config).resources.getString(id)
    }

    private fun launchContent(
        uiState: ObservationUiState = ObservationUiState(knownSpeciesList = sampleSpecies),
        currentGpsLocation: Location? = null,
        isGettingGpsLocation: Boolean = false,
        gpsError: String? = null,
        onSetRegisterDialogVisible: (Boolean) -> Unit = {},
        onClearError: () -> Unit = {},
        onRequestGpsLocation: () -> Unit = {},
        onRegisterSighting: (String, String, String, String, String, Double, Double, Uri?) -> Unit =
            { _, _, _, _, _, _, _, _ -> }
    ) {
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                ObservationContent(
                    uiState = uiState,
                    currentGpsLocation = currentGpsLocation,
                    isGettingGpsLocation = isGettingGpsLocation,
                    gpsError = gpsError,
                    onSetRegisterDialogVisible = onSetRegisterDialogVisible,
                    onClearError = onClearError,
                    onRequestGpsLocation = onRequestGpsLocation,
                    onMotionDetected = {},
                    onRegisterSighting = onRegisterSighting
                )
            }
        }
    }

    @Test
    fun screen_ShowsHeaderCardAndMapTitle() {
        launchContent()

        composeTestRule.onNodeWithText(str(R.string.obs_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.obs_subtitle)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.obs_card_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.obs_register_new)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.obs_map_title)).assertIsDisplayed()
    }

    @Test
    fun clickRegisterNew_OpensDialogCallback() {
        var opened = false
        launchContent(onSetRegisterDialogVisible = { opened = it })

        composeTestRule.onNodeWithText(str(R.string.obs_register_new)).performClick()

        assertTrue(opened)
    }

    @Test
    fun dialog_ShowsFormFieldsAndPhotoButton() {
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies)
        )

        composeTestRule.onNodeWithText(ptStr(R.string.dialog_register_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(ptStr(R.string.dialog_add_photo)).assertIsDisplayed()
        composeTestRule.textField(ptStr(R.string.field_name)).assertIsDisplayed()
        composeTestRule.textField(ptStr(R.string.field_scientific_name)).assertIsDisplayed()
        composeTestRule.textField(ptStr(R.string.field_bird_type)).assertIsDisplayed()
    }

    @Test
    fun dialog_ClickAddPhoto_OpensCameraAndGalleryChoiceDialog() {
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies)
        )

        composeTestRule.onNodeWithText(ptStr(R.string.dialog_add_photo)).performClick()

        composeTestRule.onNodeWithText(ptStr(R.string.dialog_photo_source_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(ptStr(R.string.dialog_take_photo)).assertIsDisplayed()
        composeTestRule.onNodeWithText(ptStr(R.string.dialog_choose_gallery)).assertIsDisplayed()
    }

    @Test
    fun dialog_AutocompleteSelection_FillsScientificNameAndType() {
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies)
        )

        composeTestRule.textField(ptStr(R.string.field_name)).performTextInput("Pou")
        composeTestRule.waitUntilTextExists("Poupa")
        composeTestRule.onNodeWithText("Poupa").performClick()

        composeTestRule.textField(ptStr(R.string.field_name)).assertTextContains("Poupa")
        composeTestRule.textField(ptStr(R.string.field_scientific_name)).assertTextContains("Upupa epops")
        composeTestRule.textField(ptStr(R.string.field_bird_type)).assertTextContains("Bucerotiforme")
    }

    @Test
    fun dialog_GpsStates_ShowCoordinatesAndAllowRefresh() {
        var refreshCalls = 0
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies),
            currentGpsLocation = portoLocation,
            onRequestGpsLocation = { refreshCalls++ }
        )

        val expectedCoords = String.format(
            Locale.getDefault(),
            "Latitude: %.6f\nLongitude: %.6f\nPrecisão: ± %.0f m",
            portoLocation.latitude,
            portoLocation.longitude,
            portoLocation.accuracy
        )

        composeTestRule.onNodeWithText("Localização GPS").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(expectedCoords).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Obter / Atualizar localização").performScrollTo().performClick()

        assertEquals(1, refreshCalls)
    }

    @Test
    fun dialog_GpsError_DisplaysErrorMessage() {
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies),
            gpsError = "Sinal GPS indisponível"
        )

        composeTestRule.onNodeWithText("Sinal GPS indisponível").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(ptStr(R.string.btn_save_record)).assertIsNotEnabled()
    }

    @Test
    fun dialog_SaveButton_DisabledWithoutGpsOrSpeciesName() {
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies),
            currentGpsLocation = null
        )

        composeTestRule.textField(ptStr(R.string.field_name)).performTextInput("Poupa")
        composeTestRule.onNodeWithText(ptStr(R.string.btn_save_record)).assertIsNotEnabled()
    }

    @Test
    fun dialog_ValidFormWithGps_SubmitsSightingWithCoordinates() {
        var savedName = ""
        var savedScientific = ""
        var savedType = ""
        var savedComments = ""
        var savedLat = 0.0
        var savedLon = 0.0

        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies),
            currentGpsLocation = portoLocation,
            onRegisterSighting = { name, sci, type, _, comments, lat, lon, _ ->
                savedName = name
                savedScientific = sci
                savedType = type
                savedComments = comments
                savedLat = lat
                savedLon = lon
            }
        )

        composeTestRule.textField(ptStr(R.string.field_name)).performTextInput("Poupa")
        composeTestRule.textField(ptStr(R.string.field_scientific_name)).performTextInput("Upupa epops")
        composeTestRule.textField(ptStr(R.string.field_bird_type)).performTextInput("Bucerotiforme")
        composeTestRule.textField(ptStr(R.string.field_comments)).performScrollTo().performTextInput("Junto ao lago")

        val saveBtn = composeTestRule.onNodeWithText(ptStr(R.string.btn_save_record))
        saveBtn.assertIsEnabled()
        saveBtn.performClick()

        assertEquals("Poupa", savedName)
        assertEquals("Upupa epops", savedScientific)
        assertEquals("Bucerotiforme", savedType)
        assertEquals("Junto ao lago", savedComments)
        assertEquals(portoLocation.latitude, savedLat, 0.0001)
        assertEquals(portoLocation.longitude, savedLon, 0.0001)
    }

    @Test
    fun dialog_WhileSaving_HidesSaveLabel() {
        launchContent(
            uiState = ObservationUiState(
                showRegisterDialog = true,
                isSaving = true,
                knownSpeciesList = sampleSpecies
            ),
            currentGpsLocation = portoLocation
        )

        composeTestRule.onNodeWithText(ptStr(R.string.btn_save_record)).assertDoesNotExist()
    }

    @Test
    fun dialog_CancelButton_DismissesDialog() {
        var visibleState = true
        launchContent(
            uiState = ObservationUiState(showRegisterDialog = true, knownSpeciesList = sampleSpecies),
            onSetRegisterDialogVisible = { visibleState = it }
        )

        composeTestRule.onNodeWithText(ptStr(R.string.btn_cancel)).performClick()

        assertEquals(false, visibleState)
    }
}