package com.example.cmu_8230289_8230125_8230178.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "observations")
data class ObservationEntity(
    @PrimaryKey
    val id: String,

    val userId: String,
    val observerName: String,
    val speciesName: String,
    val scientificName: String,
    val birdType: String,
    val comments: String,

    @ColumnInfo(defaultValue = "''")
    val location: String = "",

    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)