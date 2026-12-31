package com.example.cmu_8230289_8230125_8230178.presentation.social

import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.User

data class SocialUiState(
    val friendsList: List<User> = emptyList(),
    val pendingRequests: List<User> = emptyList(),
    val pendingGroupInvites: List<Groups> = emptyList(),
    val sentRequests: List<User> = emptyList(),
    val sentRequestUserIds: Set<String> = emptySet(),
    val allUsersList: List<User> = emptyList(),
    val groupsList: List<Groups> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)