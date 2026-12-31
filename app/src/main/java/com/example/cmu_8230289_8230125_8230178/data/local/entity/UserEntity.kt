package com.example.cmu_8230289_8230125_8230178.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val uid: String,
    val name: String,
    val email: String,
    val photoUrl: String?,
    val bio: String = "",
    val totalDiscovered: Int = 0,
    val totalObservations: Int = 0,
    val streakDays: Int = 0,
    val lastActivityDate: String = "",
    val languageChoice: String = "pt",
    val isSynced: Boolean = true
)