package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.social.SocialViewModel
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.whenever

class FriendsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: ISocialRepository
    private var currentFriendIds = mutableListOf<String>()
    private var currentRequestIds = mutableListOf<String>()

    private val amiga = User(uid = "a", name = "Amiga", bio = "Observadora", streakDays = 3, totalDiscovered = 12, totalObservations = 30)
    private val pedro = User(uid = "b", name = "Pedro")
    private val carlos = User(uid = "c", name = "Carlos")
    private val eva = User(uid = "d", name = "Eva")

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen(
        users: List<User> = listOf(amiga, pedro, carlos, eva),
        friendIds: List<String> = listOf("a"),
        requestIds: List<String> = listOf("b"),
        sentTo: Set<String> = setOf("c")
    ) {
        currentFriendIds = friendIds.toMutableList()
        currentRequestIds = requestIds.toMutableList()

        whenever(repository.getCurrentUserId()).thenReturn("me")
        runBlocking {
            whenever(repository.getAllOtherUsers(any())).thenReturn(users)
            whenever(repository.getFriendIds(any())).thenAnswer { currentFriendIds.toList() }
            whenever(repository.getPendingRequestIds(any())).thenAnswer { currentRequestIds.toList() }
            whenever(repository.getPendingGroupInvites(any())).thenReturn(emptyList())
            whenever(repository.checkSentRequest(any(), any())).thenAnswer { sentTo.contains(it.getArgument<String>(0)) }
            whenever(repository.getGroups()).thenReturn(emptyList())
        }
        val viewModel = composeTestRule.onUiThread { SocialViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme { FriendsScreen(viewModel = viewModel) }
        }
        composeTestRule.waitUntilTextExists(str(R.string.social_friends))
    }

    @Test
    fun screen_ShowsThreeSectionButtons_WithPendingRequestCounter() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.social_friends)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_groups)).assertIsDisplayed()
        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (1)").assertIsDisplayed()
    }

    @Test
    fun friendsSection_ShowsFriendsAndSuggestions() {
        launchScreen()
        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (1)")

        composeTestRule.onNodeWithText("Amiga").assertIsDisplayed()
        composeTestRule.onNodeWithText("Observadora").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_suggestions_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Eva").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_add)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_sent)).assertIsNotEnabled()
    }

    @Test
    fun friendsSection_NoFriends_ShowsEmptyMessage() {
        launchScreen(friendIds = emptyList())
        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (0)")

        composeTestRule.onNodeWithText(str(R.string.no_friends_found)).assertIsDisplayed()
    }

    @Test
    fun clickAdicionar_SendsRequestAndButtonBecomesEnviado() {
        launchScreen()
        composeTestRule.waitUntilTextExists(str(R.string.social_add))

        composeTestRule.onNodeWithText(str(R.string.social_add)).performClick()

        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithText(str(R.string.social_sent)).fetchSemanticsNodes().size == 2
        }
        composeTestRule.onAllNodesWithText(str(R.string.social_sent)).assertCountEquals(2)
        verifyBlocking(repository, timeout(3_000)) { sendFriendRequest("d", "me") }
    }

    @Test
    fun search_FiltersFriendsByName() {
        launchScreen()
        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (1)")

        composeTestRule.textField(str(R.string.search_friends_placeholder)).performTextInput("Eva")

        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (0)")
        composeTestRule.onNodeWithText("${str(R.string.social_my_friends_count)} (0)").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.no_friends_found)).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Eva")[1].assertIsDisplayed()
    }

    @Test
    fun clickPerfil_OpensDialogWithFriendStatistics_AndFecharClosesIt() {
        launchScreen()
        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (1)")

        composeTestRule.onNodeWithText(str(R.string.social_profile_btn)).performClick()

        composeTestRule.onNodeWithText(str(R.string.social_stats_label)).assertIsDisplayed()
        composeTestRule.onNodeWithText("3 ${str(R.string.days)}").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.stats_streak)).assertIsDisplayed()
        composeTestRule.onNodeWithText("12").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.stats_discovered)).assertIsDisplayed()
        composeTestRule.onNodeWithText("30").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_observations_count)).assertIsDisplayed()

        composeTestRule.onNodeWithText(str(R.string.btn_close)).performClick()
        composeTestRule.onNodeWithText(str(R.string.social_stats_label)).assertDoesNotExist()
    }

    @Test
    fun clickRemover_RemovesFriend() {
        launchScreen()
        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (1)")

        currentFriendIds.remove("a")
        composeTestRule.onNodeWithText(str(R.string.social_remove_btn)).performClick()

        composeTestRule.waitUntilTextExists("${str(R.string.social_my_friends_count)} (0)")
        verifyBlocking(repository, timeout(3_000)) { removeFriend("a", "me") }
    }

    @Test
    fun requestsSection_ReceivedTab_ShowsRequestWithAcceptAndRejectActions() {
        launchScreen()

        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (1)").performClick()

        composeTestRule.onNodeWithText("${str(R.string.social_requests_received)} (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("${str(R.string.social_requests_sent)} (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pedro").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_sent_friend_request)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(str(R.string.btn_accept)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(str(R.string.btn_reject)).assertIsDisplayed()
    }

    @Test
    fun acceptRequest_CallsRepositoryAndEmptiesReceivedList() {
        launchScreen()
        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (1)").performClick()

        currentRequestIds.remove("b")
        currentFriendIds.add("b")
        composeTestRule.onNodeWithContentDescription(str(R.string.btn_accept)).performClick()

        composeTestRule.waitUntilTextExists(str(R.string.social_no_requests_received))
        verifyBlocking(repository, timeout(3_000)) { acceptRequest("b", "me") }
    }

    @Test
    fun rejectRequest_CallsRepositoryAndEmptiesReceivedList() {
        launchScreen()
        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (1)").performClick()

        currentRequestIds.remove("b")
        composeTestRule.onNodeWithContentDescription(str(R.string.btn_reject)).performClick()

        composeTestRule.waitUntilTextExists(str(R.string.social_no_requests_received))
        verifyBlocking(repository, timeout(3_000)) { rejectRequest("b", "me") }
    }

    @Test
    fun requestsSection_NoReceivedRequests_ShowsEmptyMessage() {
        launchScreen(requestIds = emptyList())

        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (0)").performClick()

        composeTestRule.onNodeWithText(str(R.string.social_no_requests_received)).assertIsDisplayed()
    }

    @Test
    fun requestsSection_SentTab_ShowsWaitingRequestAndCancelRemovesIt() {
        launchScreen()
        composeTestRule.onNodeWithText("${str(R.string.requests_tab)} (1)").performClick()

        composeTestRule.onNodeWithText("${str(R.string.social_requests_sent)} (1)").performClick()
        composeTestRule.onNodeWithText("Carlos").assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.social_waiting_response)).assertIsDisplayed()

        composeTestRule.onNodeWithText(str(R.string.btn_cancel_request)).performClick()

        composeTestRule.waitUntilTextExists(str(R.string.social_no_sent_requests))
        verifyBlocking(repository, timeout(3_000)) { cancelSentRequest("c", "me") }
    }

    @Test
    fun groupsSection_ShowsGroupSearchField() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.social_groups)).performClick()

        composeTestRule.textField(str(R.string.groups_search_placeholder)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(str(R.string.groups_create_title)).assertIsDisplayed()
    }
}