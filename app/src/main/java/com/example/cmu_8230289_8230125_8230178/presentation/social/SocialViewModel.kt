package com.example.cmu_8230289_8230125_8230178.presentation.social

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cmu_8230289_8230125_8230178.data.repository.ISocialRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.SocialRealtimeData
import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SocialViewModel(
    private val repository: ISocialRepository
) : ViewModel() {

    val currentUserId: String
        get() = repository.getCurrentUserId()

    private val _uiState = MutableStateFlow(SocialUiState())
    val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

    private var socialListener: ListenerRegistration? = null

    init {
        startRealtimeUpdates()
    }

    fun onEvent(event: SocialEvent) {
        when (event) {
            is SocialEvent.LoadData -> loadSocialData()
            is SocialEvent.LoadGroups -> loadGroups()
            is SocialEvent.CreateGroup ->
                createGroup(event.name, event.description, event.memberUids)
            is SocialEvent.SendFriendRequest ->
                sendFriendRequest(event.user)
            is SocialEvent.CancelSentRequest ->
                cancelSentRequest(event.user)
            is SocialEvent.AcceptRequest ->
                acceptRequest(event.user)
            is SocialEvent.RejectRequest ->
                rejectRequest(event.user)
            is SocialEvent.RemoveFriend ->
                removeFriend(event.user)
            is SocialEvent.AcceptGroupInvite ->
                acceptGroupInvite(event.group)
            is SocialEvent.RejectGroupInvite ->
                rejectGroupInvite(event.group)
            is SocialEvent.ProcessShareCode ->
                processShareCode(event.code)
        }
    }

    private fun startRealtimeUpdates() {
        val uid = currentUserId
        if (uid.isBlank()) return

        _uiState.update {
            it.copy(isLoading = true, errorMessage = null)
        }

        socialListener?.remove()

        socialListener = repository.listenToSocialData(
            currentUid = uid,
            onUpdate = ::applyRealtimeData,
            onError = { error ->
                Log.e(
                    "SocialViewModel",
                    "Erro ao atualizar dados sociais: ${error.message}",
                    error
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage
                    )
                }
            }
        )

        if (socialListener == null) {
            loadSocialData()
            loadGroups()
        }
    }

    private fun applyRealtimeData(data: SocialRealtimeData) {
        val friends = data.allUsers.filter {
            it.uid in data.friendIds
        }

        val pendingRequests = data.allUsers.filter {
            it.uid in data.pendingRequestIds
        }

        val sentRequests = data.allUsers.filter {
            it.uid in data.sentRequestIds
        }

        _uiState.update { state ->
            state.copy(
                allUsersList = data.allUsers,
                friendsList = friends,
                pendingRequests = pendingRequests,
                sentRequests = sentRequests,
                sentRequestUserIds = data.sentRequestIds,
                pendingGroupInvites = data.pendingGroupInvites,
                groupsList = data.groups,
                isLoading = false,
                errorMessage = null
            )
        }
    }

    private fun loadSocialData() {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            try {
                val allUsers = repository.getAllOtherUsers(uid)

                val friendIds =
                    repository.getFriendIds(uid).toSet()

                val friendsList = allUsers.filter {
                    it.uid in friendIds
                }

                val requestIds =
                    repository.getPendingRequestIds(uid).toSet()

                val pendingRequests = allUsers.filter {
                    it.uid in requestIds
                }

                val pendingGroupInvites =
                    repository.getPendingGroupInvites(uid)

                val sentList = mutableListOf<User>()

                allUsers.forEach { otherUser ->
                    if (repository.checkSentRequest(otherUser.uid, uid)) {
                        sentList.add(otherUser)
                    }
                }

                val sentRequestUserIds =
                    sentList.map { it.uid }.toSet()

                _uiState.update { state ->
                    state.copy(
                        allUsersList = allUsers,
                        friendsList = friendsList,
                        pendingRequests = pendingRequests,
                        pendingGroupInvites = pendingGroupInvites,
                        sentRequests = sentList,
                        sentRequestUserIds = sentRequestUserIds,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao carregar dados: ${e.message}",
                    e
                )

                _uiState.update {
                    it.copy(
                        errorMessage = e.localizedMessage,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun loadGroups() {
        viewModelScope.launch {
            try {
                val groups = repository.getGroups()

                _uiState.update {
                    it.copy(groupsList = groups)
                }
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao carregar grupos: ${e.message}",
                    e
                )
            }
        }
    }

    private fun createGroup(
        name: String,
        description: String,
        memberUids: List<String>
    ) {
        val uid = currentUserId

        if (uid.isBlank() || name.isBlank()) return

        val creatorName = "Eu"

        val newGroup = Groups(
            name = name.trim(),
            description = description.trim(),
            members = listOf(creatorName),
            memberIds = listOf(uid),
            creatorId = uid
        )

        viewModelScope.launch {
            try {
                repository.createGroupWithInvites(
                    newGroup,
                    memberUids
                )

                loadGroups()
                loadSocialData()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao criar grupo com convites: ${e.message}",
                    e
                )
            }
        }
    }

    private fun sendFriendRequest(targetUser: User) {
        val uid = currentUserId

        if (uid.isBlank() || uid == targetUser.uid) return

        _uiState.update { state ->
            state.copy(
                sentRequestUserIds =
                    state.sentRequestUserIds + targetUser.uid,
                sentRequests =
                    (state.sentRequests + targetUser).distinctBy { it.uid }
            )
        }

        viewModelScope.launch {
            try {
                repository.sendFriendRequest(
                    targetUser.uid,
                    uid
                )
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao enviar pedido: ${e.message}",
                    e
                )

                _uiState.update { state ->
                    state.copy(
                        sentRequestUserIds =
                            state.sentRequestUserIds - targetUser.uid,
                        sentRequests =
                            state.sentRequests.filterNot {
                                it.uid == targetUser.uid
                            }
                    )
                }
            }
        }
    }

    private fun cancelSentRequest(targetUser: User) {
        val uid = currentUserId
        if (uid.isBlank()) return

        _uiState.update { state ->
            state.copy(
                sentRequestUserIds =
                    state.sentRequestUserIds - targetUser.uid,
                sentRequests =
                    state.sentRequests.filterNot {
                        it.uid == targetUser.uid
                    }
            )
        }

        viewModelScope.launch {
            try {
                repository.cancelSentRequest(
                    targetUser.uid,
                    uid
                )
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao cancelar pedido: ${e.message}",
                    e
                )

                loadSocialData()
            }
        }
    }

    private fun acceptRequest(user: User) {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            try {
                repository.acceptRequest(user.uid, uid)
                loadSocialData()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao aceitar pedido: ${e.message}",
                    e
                )
            }
        }
    }

    private fun rejectRequest(user: User) {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            try {
                repository.rejectRequest(user.uid, uid)
                loadSocialData()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao rejeitar pedido: ${e.message}",
                    e
                )
            }
        }
    }

    private fun removeFriend(user: User) {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            try {
                repository.removeFriend(user.uid, uid)
                loadSocialData()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao remover amigo: ${e.message}",
                    e
                )
            }
        }
    }

    private fun acceptGroupInvite(group: Groups) {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            try {
                repository.acceptGroupInvite(group, uid)
                loadSocialData()
                loadGroups()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao aceitar convite de grupo: ${e.message}",
                    e
                )
            }
        }
    }

    private fun rejectGroupInvite(group: Groups) {
        val uid = currentUserId
        if (uid.isBlank()) return

        viewModelScope.launch {
            try {
                repository.rejectGroupInvite(group.id, uid)
                loadSocialData()
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao rejeitar convite de grupo: ${e.message}",
                    e
                )
            }
        }
    }

    private fun processShareCode(code: String) {
        val uid = currentUserId

        if (uid.isBlank() || code.isBlank()) return

        viewModelScope.launch {
            try {
                val cleanCode = code.trim()

                if (
                    cleanCode.contains("BS:FRIEND:") ||
                    cleanCode.startsWith("FRIEND:")
                ) {
                    val targetUid =
                        cleanCode.substringAfter("FRIEND:").trim()

                    if (targetUid.isNotBlank() && targetUid != uid) {
                        repository.addFriendDirectly(targetUid, uid)
                        loadSocialData()
                    }
                } else if (
                    cleanCode.contains("BS:GROUP:") ||
                    cleanCode.startsWith("GROUP:")
                ) {
                    val groupId =
                        cleanCode.substringAfter("GROUP:").trim()

                    if (groupId.isNotBlank()) {
                        repository.joinGroupDirectly(groupId, uid)
                        loadGroups()
                        loadSocialData()
                    }
                }
            } catch (e: Exception) {
                Log.e(
                    "SocialViewModel",
                    "Erro ao processar código QR/NFC: ${e.message}",
                    e
                )
            }
        }
    }

    override fun onCleared() {
        socialListener?.remove()
        socialListener = null
        super.onCleared()
    }
}