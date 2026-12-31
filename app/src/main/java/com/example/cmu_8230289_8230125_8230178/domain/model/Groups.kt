package com.example.cmu_8230289_8230125_8230178.domain.model

data class Groups(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val members: List<String> = emptyList(),
    val memberIds: List<String> = emptyList(),
    val creatorId: String = ""
)