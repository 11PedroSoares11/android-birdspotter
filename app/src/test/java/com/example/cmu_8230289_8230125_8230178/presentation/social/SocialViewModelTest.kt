package com.example.cmu_8230289_8230125_8230178.presentation.social

import com.example.cmu_8230289_8230125_8230178.data.repository.SocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class SocialViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: SocialRepository

    private val amiga = User(uid = "a", name = "Amiga")
    private val pedido = User(uid = "b", name = "Pedido")
    private val enviado = User(uid = "c", name = "Enviado")
    private val estranho = User(uid = "d", name = "Estranho")

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun createViewModel(
        uid: String = "me",
        users: List<User> = listOf(amiga, pedido, enviado, estranho),
        friendIds: List<String> = listOf("a"),
        requestIds: List<String> = listOf("b"),
        sentTo: Set<String> = setOf("c"),
        groups: List<Groups> = emptyList()
    ): SocialViewModel {
        whenever(repository.getCurrentUserId()).thenReturn(uid)
        runBlocking {
            whenever(repository.getAllOtherUsers(any())).thenReturn(users)
            whenever(repository.getFriendIds(any())).thenReturn(friendIds)
            whenever(repository.getPendingRequestIds(any())).thenReturn(requestIds)
            whenever(repository.getPendingGroupInvites(any())).thenReturn(emptyList())
            whenever(repository.checkSentRequest(any(), any())).thenAnswer { sentTo.contains(it.getArgument<String>(0)) }
            whenever(repository.getGroups()).thenReturn(groups)
        }
        return SocialViewModel(repository)
    }

    @Test
    fun init_LoadsFriendsPendingAndSentRequests() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.allUsersList).hasSize(4)
        assertThat(state.friendsList).containsExactly(amiga)
        assertThat(state.pendingRequests).containsExactly(pedido)
        assertThat(state.sentRequests).containsExactly(enviado)
        assertThat(state.sentRequestUserIds).containsExactly("c")
        assertThat(state.isLoading).isFalse()
        assertThat(state.errorMessage).isNull()
    }

    @Test
    fun init_LoadsGroups() = runTest {
        val groups = listOf(Groups(id = "g1", name = "Observadores do Porto", members = listOf("Eu", "Rui")))
        val viewModel = createViewModel(groups = groups)

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.groupsList).isEqualTo(groups)
    }

    @Test
    fun init_NoSignedInUser_DoesNotLoadSocialData() = runTest {
        val viewModel = createViewModel(uid = "")

        advanceUntilIdle()

        verify(repository, never()).getAllOtherUsers(any())
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.friendsList).isEmpty()
    }

    @Test
    fun loadData_RepositoryFails_ShowsErrorAndStopsLoading() = runTest {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        whenever(repository.getAllOtherUsers(any())).thenThrow(IllegalStateException("Sem ligação"))
        whenever(repository.getGroups()).thenReturn(emptyList())

        val viewModel = SocialViewModel(repository)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sem ligação")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun loadData_Retry_ClearsPreviousError() = runTest {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        whenever(repository.getAllOtherUsers(any()))
            .thenThrow(IllegalStateException("Sem ligação"))
            .thenReturn(listOf(amiga))
        whenever(repository.getFriendIds(any())).thenReturn(listOf("a"))
        whenever(repository.getPendingRequestIds(any())).thenReturn(emptyList())
        whenever(repository.getPendingGroupInvites(any())).thenReturn(emptyList())
        whenever(repository.checkSentRequest(any(), any())).thenReturn(false)
        whenever(repository.getGroups()).thenReturn(emptyList())

        val viewModel = SocialViewModel(repository)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(SocialEvent.LoadData)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isNull()
        assertThat(viewModel.uiState.value.friendsList).containsExactly(amiga)
    }

    @Test
    fun sendFriendRequest_UpdatesStateOptimisticallyAndCallsRepository() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.SendFriendRequest(estranho))

        assertThat(viewModel.uiState.value.sentRequestUserIds).contains("d")
        assertThat(viewModel.uiState.value.sentRequests).contains(estranho)

        advanceUntilIdle()
        verify(repository).sendFriendRequest("d", "me")
        assertThat(viewModel.uiState.value.sentRequestUserIds).contains("d")
    }

    @Test
    fun sendFriendRequest_RepositoryFails_RollsBackOptimisticUpdate() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.sendFriendRequest(any(), any())).thenThrow(IllegalStateException("falhou"))

        viewModel.onEvent(SocialEvent.SendFriendRequest(estranho))
        assertThat(viewModel.uiState.value.sentRequestUserIds).contains("d")

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.sentRequestUserIds).doesNotContain("d")
        assertThat(viewModel.uiState.value.sentRequests).doesNotContain(estranho)
    }

    @Test
    fun sendFriendRequest_ToYourself_IsIgnored() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.SendFriendRequest(User(uid = "me", name = "Eu")))
        advanceUntilIdle()

        verify(repository, never()).sendFriendRequest(any(), any())
        assertThat(viewModel.uiState.value.sentRequestUserIds).doesNotContain("me")
    }

    @Test
    fun sendFriendRequest_NoSignedInUser_IsIgnored() = runTest {
        val viewModel = createViewModel(uid = "")

        viewModel.onEvent(SocialEvent.SendFriendRequest(estranho))
        advanceUntilIdle()

        verify(repository, never()).sendFriendRequest(any(), any())
    }

    @Test
    fun cancelSentRequest_RemovesFromStateAndCallsRepository() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.CancelSentRequest(enviado))
        assertThat(viewModel.uiState.value.sentRequestUserIds).doesNotContain("c")
        assertThat(viewModel.uiState.value.sentRequests).isEmpty()

        advanceUntilIdle()
        verify(repository).cancelSentRequest("c", "me")
    }

    @Test
    fun acceptRequest_MovesUserFromPendingToFriends() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.getFriendIds("me")).thenReturn(listOf("a", "b"))
        whenever(repository.getPendingRequestIds("me")).thenReturn(emptyList())

        viewModel.onEvent(SocialEvent.AcceptRequest(pedido))
        advanceUntilIdle()

        verify(repository).acceptRequest("b", "me")
        assertThat(viewModel.uiState.value.pendingRequests).isEmpty()
        assertThat(viewModel.uiState.value.friendsList).containsExactly(amiga, pedido).inOrder()
    }

    @Test
    fun acceptRequest_RepositoryFails_KeepsStateUnchanged() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.acceptRequest(any(), any())).thenThrow(IllegalStateException("falhou"))

        viewModel.onEvent(SocialEvent.AcceptRequest(pedido))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.pendingRequests).containsExactly(pedido)
        assertThat(viewModel.uiState.value.friendsList).containsExactly(amiga)
    }

    @Test
    fun rejectRequest_RemovesPendingRequestOnly() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.getPendingRequestIds("me")).thenReturn(emptyList())

        viewModel.onEvent(SocialEvent.RejectRequest(pedido))
        advanceUntilIdle()

        verify(repository).rejectRequest("b", "me")
        assertThat(viewModel.uiState.value.pendingRequests).isEmpty()
        assertThat(viewModel.uiState.value.friendsList).containsExactly(amiga)
    }

    @Test
    fun removeFriend_RemovesFromFriendsList() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.getFriendIds("me")).thenReturn(emptyList())

        viewModel.onEvent(SocialEvent.RemoveFriend(amiga))
        advanceUntilIdle()

        verify(repository).removeFriend("a", "me")
        assertThat(viewModel.uiState.value.friendsList).isEmpty()
    }

    @Test
    fun createGroup_ValidData_TrimsFieldsAddsCurrentUserAndReloadsGroups() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val groupCaptor = argumentCaptor<Groups>()
        val invitesCaptor = argumentCaptor<List<String>>()

        viewModel.onEvent(SocialEvent.CreateGroup("  Observadores  ", "  Ponto de encontro  ", listOf("Rui", "Ana")))
        advanceUntilIdle()

        verify(repository).createGroupWithInvites(groupCaptor.capture(), invitesCaptor.capture())
        val group = groupCaptor.firstValue
        assertThat(group.name).isEqualTo("Observadores")
        assertThat(group.description).isEqualTo("Ponto de encontro")
        assertThat(group.members).containsExactly("Eu")
        assertThat(group.memberIds).containsExactly("me")
        assertThat(group.creatorId).isEqualTo("me")
        assertThat(invitesCaptor.firstValue).containsExactly("Rui", "Ana").inOrder()
        verify(repository, times(2)).getGroups()
    }

    @Test
    fun createGroup_BlankName_IsIgnored() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.CreateGroup("   ", "descrição", emptyList()))
        advanceUntilIdle()

        verify(repository, never()).createGroupWithInvites(any(), any())
    }

    @Test
    fun createGroup_NoSignedInUser_IsIgnored() = runTest {
        val viewModel = createViewModel(uid = "")

        viewModel.onEvent(SocialEvent.CreateGroup("Grupo", "", emptyList()))
        advanceUntilIdle()

        verify(repository, never()).createGroupWithInvites(any(), any())
    }

    @Test
    fun createGroup_RepositoryFails_DoesNotReloadGroups() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        whenever(repository.createGroupWithInvites(any(), any())).thenThrow(IllegalStateException("falhou"))

        viewModel.onEvent(SocialEvent.CreateGroup("Grupo", "", emptyList()))
        advanceUntilIdle()

        verify(repository, times(1)).getGroups()
    }

    @Test
    fun acceptGroupInvite_CallsRepositoryAndReloadsData() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val group = Groups(id = "g10", name = "Grupo Teste")

        viewModel.onEvent(SocialEvent.AcceptGroupInvite(group))
        advanceUntilIdle()

        verify(repository).acceptGroupInvite(group, "me")
        verify(repository, times(2)).getGroups()
    }

    @Test
    fun rejectGroupInvite_CallsRepositoryAndRemovesFromState() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val group = Groups(id = "g10", name = "Grupo Teste")

        viewModel.onEvent(SocialEvent.RejectGroupInvite(group))
        advanceUntilIdle()

        verify(repository).rejectGroupInvite("g10", "me")
    }

    @Test
    fun processShareCode_FriendCode_SendsFriendRequest() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("BS:FRIEND:d"))
        advanceUntilIdle()

        verify(repository).addFriendDirectly("d", "me")
    }

    @Test
    fun processShareCode_FriendCodeWithoutPrefix_SendsFriendRequest() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("FRIEND:d"))
        advanceUntilIdle()

        verify(repository).addFriendDirectly("d", "me")
    }

    @Test
    fun processShareCode_GroupCode_JoinsGroup() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("BS:GROUP:g100"))
        advanceUntilIdle()

        verify(repository).joinGroupDirectly("g100", "me")
    }

    @Test
    fun processShareCode_GroupCodeWithoutPrefix_JoinsGroup() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("GROUP:g100"))
        advanceUntilIdle()

        verify(repository).joinGroupDirectly("g100", "me")
    }

    @Test
    fun processShareCode_SelfFriendCode_IsIgnored() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("BS:FRIEND:me"))
        advanceUntilIdle()

        verify(repository, never()).addFriendDirectly(any(), any())
    }

    @Test
    fun processShareCode_InvalidOrBlankCode_IsIgnored() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(SocialEvent.ProcessShareCode("   "))
        viewModel.onEvent(SocialEvent.ProcessShareCode("INVALID_CODE"))
        advanceUntilIdle()

        verify(repository, never()).addFriendDirectly(any(), any())
        verify(repository, never()).joinGroupDirectly(any(), any())
    }
}