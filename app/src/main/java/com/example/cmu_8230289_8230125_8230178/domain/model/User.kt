package com.example.cmu_8230289_8230125_8230178.domain.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val bio: String = "",
    val totalDiscovered: Int = 0,
    val totalObservations: Int = 0,
    val streakDays: Int = 0,
    val lastActivityDate: String = "",
    val languageChoice: String = "pt"
)