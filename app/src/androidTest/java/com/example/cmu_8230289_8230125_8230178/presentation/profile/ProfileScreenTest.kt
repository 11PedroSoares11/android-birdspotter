package com.example.cmu_8230289_8230125_8230178.presentation.profile

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.repository.IUserRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.invokeCallback
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.str
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ProfileScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IUserRepository
    private var editClicks = 0
    private var mapClicks = 0
    private var statsClicks = 0
    private var logoutClicks = 0

    @Before
    fun setUp() {
        repository = mock()
        editClicks = 0; mapClicks = 0; statsClicks = 0; logoutClicks = 0
    }

    private fun launch(profile: User?) {
        whenever(repository.getLocalUserProfileFlow(any())).thenReturn(flowOf(null))
        doAnswer { invocation ->
            profile?.let { invocation.invokeCallback(0, it) }
            null
        }.whenever(repository).getUserProfile(any(), any())

        val viewModel = composeTestRule.onUiThread { ProfileViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                ProfileScreen(
                    onEditProfileClick = { editClicks++ },
                    onMySightingsMapClick = { mapClicks++ },
                    onStatisticsClick = { statsClicks++ },
                    onLogoutClick = { logoutClicks++ },
                    viewModel = viewModel
                )
            }
        }
    }

    @Test
    fun profile_Loaded_ShowsNameAndEmail() {
        launch(User(uid = "u1", name = "Ana Silva", email = "ana@mail.com"))

        composeTestRule.onNodeWithText("Ana Silva").assertIsDisplayed()
        composeTestRule.onNodeWithText("ana@mail.com").assertIsDisplayed()
    }

    @Test
    fun profile_WithBlankNameAndEmail_ShowsFallbackTexts() {
        launch(User(uid = "u1"))

        composeTestRule.onNodeWithText("Utilizador").assertIsDisplayed()
        composeTestRule.onNodeWithText("Conta BirdSpotter").assertIsDisplayed()
    }

    @Test
    fun profile_StillLoading_ShowsLoadingText() {
        launch(profile = null)

        composeTestRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Utilizador").assertDoesNotExist()
    }

    @Test
    fun profile_ShowsAccountSectionAndActionButtons() {
        launch(User(uid = "u1", name = "Ana"))

        composeTestRule.onNodeWithText("A minha conta").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.profile_edit)).assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.profile_map)).assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.profile_stats)).assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.profile_logout)).assertHasClickAction()
    }

    @Test
    fun clickEditProfile_InvokesOnlyThatCallback() {
        launch(User(uid = "u1", name = "Ana"))
        composeTestRule.onNodeWithText(str(R.string.profile_edit)).performClick()
        assertEquals(listOf(1, 0, 0, 0), listOf(editClicks, mapClicks, statsClicks, logoutClicks))
    }

    @Test
    fun clickMySightingsMap_InvokesOnlyThatCallback() {
        launch(User(uid = "u1", name = "Ana"))
        composeTestRule.onNodeWithText(str(R.string.profile_map)).performClick()
        assertEquals(listOf(0, 1, 0, 0), listOf(editClicks, mapClicks, statsClicks, logoutClicks))
    }

    @Test
    fun clickStatistics_InvokesOnlyThatCallback() {
        launch(User(uid = "u1", name = "Ana"))
        composeTestRule.onNodeWithText(str(R.string.profile_stats)).performClick()
        assertEquals(listOf(0, 0, 1, 0), listOf(editClicks, mapClicks, statsClicks, logoutClicks))
    }

    @Test
    fun clickLogout_InvokesOnlyThatCallback() {
        launch(User(uid = "u1", name = "Ana"))
        composeTestRule.onNodeWithText(str(R.string.profile_logout))
            .performScrollTo()
            .performClick()
        assertEquals(listOf(0, 0, 0, 1), listOf(editClicks, mapClicks, statsClicks, logoutClicks))
    }
}