package com.example.cmu_8230289_8230125_8230178.presentation.social

import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.User

sealed interface SocialEvent {
    object LoadData : SocialEvent
    object LoadGroups : SocialEvent
    data class CreateGroup(val name: String, val description: String, val memberUids: List<String>) : SocialEvent
    data class SendFriendRequest(val user: User) : SocialEvent
    data class CancelSentRequest(val user: User) : SocialEvent
    data class AcceptRequest(val user: User) : SocialEvent
    data class RejectRequest(val user: User) : SocialEvent
    data class RemoveFriend(val user: User) : SocialEvent
    data class AcceptGroupInvite(val group: Groups) : SocialEvent
    data class RejectGroupInvite(val group: Groups) : SocialEvent
    data class ProcessShareCode(val code: String) : SocialEvent
}