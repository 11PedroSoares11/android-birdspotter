package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.social.SocialViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.social.friends.groups.GroupsScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextGone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.whenever

class GroupsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: ISocialRepository

    private val rui = User(uid = "r", name = "Rui")
    private val grupo = Groups(
        id = "g1",
        name = "Observadores do Porto",
        description = "Encontro ao sábado no Parque da Cidade",
        members = listOf("Eu", "Rui"),
        creatorId = "me"
    )

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen(groups: List<Groups> = listOf(grupo), friends: List<User> = listOf(rui)) {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        runBlocking {
            whenever(repository.getAllOtherUsers(any())).thenReturn(friends)
            whenever(repository.getFriendIds(any())).thenReturn(friends.map { it.uid })
            whenever(repository.getPendingRequestIds(any())).thenReturn(emptyList())
            whenever(repository.getPendingGroupInvites(any())).thenReturn(emptyList())
            whenever(repository.checkSentRequest(any(), any())).thenReturn(false)
            whenever(repository.getGroups()).thenReturn(groups)
        }
        val viewModel = composeTestRule.onUiThread { SocialViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { GroupsScreen(friendsList = friends, viewModel = viewModel) }
        }
    }

    private fun openCreateDialog() {
        composeTestRule.onNodeWithContentDescription(str(R.string.groups_create_title)).performClick()
        composeTestRule.waitUntilTextExists(str(R.string.groups_create_title))
    }

    @Test
    fun groups_ShowsGroupCardWithMembers() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Observadores do Porto")

        composeTestRule.onNodeWithText("${str(R.string.groups_members_label)} (2): Eu, Rui").assertIsDisplayed()
    }

    @Test
    fun search_HidesGroupsThatDoNotMatch() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Observadores do Porto")

        composeTestRule.textField(str(R.string.groups_search_placeholder)).performTextInput("zzz")

        composeTestRule.onNodeWithText("Observadores do Porto").assertDoesNotExist()
    }

    @Test
    fun search_IsCaseInsensitive() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Observadores do Porto")

        composeTestRule.textField(str(R.string.groups_search_placeholder)).performTextInput("PORTO")

        composeTestRule.onNodeWithText("Observadores do Porto").assertIsDisplayed()
    }

    @Test
    fun clickGroup_OpensDetailsDialog_AndFecharClosesIt() {
        launchScreen()
        composeTestRule.waitUntilTextExists("Observadores do Porto")

        composeTestRule.onNodeWithText("Observadores do Porto").performClick()

        val participantsHeader = "${str(R.string.groups_participants_label)} (2):"
        composeTestRule.onNodeWithText("Encontro ao sábado no Parque da Cidade").assertIsDisplayed()
        composeTestRule.onNodeWithText(participantsHeader).assertIsDisplayed()

        composeTestRule.onNodeWithText(str(R.string.btn_close)).performClick()
        composeTestRule.waitUntilTextGone(participantsHeader)
    }

    @Test
    fun createDialog_ShowsFieldsAndFriendsToSelect() {
        launchScreen()
        openCreateDialog()

        composeTestRule.textField(str(R.string.groups_name_label)).assertIsDisplayed()
        composeTestRule.textField(str(R.string.groups_desc_label)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.groups_select_friends)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Rui").assertIsDisplayed()
    }

    @Test
    fun createDialog_ValidGroup_CallsRepositoryWithSelectedFriend() {
        launchScreen()
        openCreateDialog()
        val captor = argumentCaptor<Groups>()

        composeTestRule.textField(str(R.string.groups_name_label)).performTextInput("Novo Grupo")
        composeTestRule.textField(str(R.string.groups_desc_label)).performTextInput("Parque")
        composeTestRule.onNodeWithText("Rui").performClick()
        composeTestRule.onNodeWithText(str(R.string.btn_create)).performClick()

        verifyBlocking(repository, timeout(3_000)) { createGroupWithInvites(captor.capture(), any()) }
        assertEquals("Novo Grupo", captor.firstValue.name)
        assertEquals("Parque", captor.firstValue.description)
        composeTestRule.waitUntilTextGone(str(R.string.groups_create_title))
    }

    @Test
    fun createDialog_BlankName_DoesNotCreateAndKeepsDialogOpen() {
        launchScreen()
        openCreateDialog()

        composeTestRule.onNodeWithText(str(R.string.btn_create)).performClick()

        composeTestRule.onNodeWithText(str(R.string.groups_create_title)).assertIsDisplayed()
        verifyBlocking(repository, never()) { createGroupWithInvites(any(), any()) }
    }

    @Test
    fun createDialog_Cancel_ClosesDialogWithoutCreating() {
        launchScreen()
        openCreateDialog()

        composeTestRule.onNodeWithText(str(R.string.btn_cancel)).performClick()

        composeTestRule.waitUntilTextGone(str(R.string.groups_create_title))
        verifyBlocking(repository, never()) { createGroupWithInvites(any(), any()) }
    }

    @Test
    fun clickShareQrNfc_InvokesShareGroupCallback() {
        var sharedGroup: Groups? = null
        whenever(repository.getCurrentUserId()).thenReturn("me")
        runBlocking {
            whenever(repository.getAllOtherUsers(any())).thenReturn(listOf(rui))
            whenever(repository.getFriendIds(any())).thenReturn(listOf(rui.uid))
            whenever(repository.getPendingRequestIds(any())).thenReturn(emptyList())
            whenever(repository.getPendingGroupInvites(any())).thenReturn(emptyList())
            whenever(repository.checkSentRequest(any(), any())).thenReturn(false)
            whenever(repository.getGroups()).thenReturn(listOf(grupo))
        }
        val viewModel = composeTestRule.onUiThread { SocialViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                GroupsScreen(
                    friendsList = listOf(rui),
                    onShareGroupClick = { sharedGroup = it },
                    viewModel = viewModel
                )
            }
        }

        composeTestRule.waitUntilTextExists("Observadores do Porto")
        composeTestRule.onNodeWithContentDescription("Partilhar Grupo QR/NFC").performClick()

        assertEquals(grupo, sharedGroup)
    }
}