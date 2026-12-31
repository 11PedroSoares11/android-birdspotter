package com.example.cmu_8230289_8230125_8230178.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "birds")
data class BirdEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val scientificName: String,
    val type: String,
    val region: String,
    val description: String,
    val imageUrl: String,
    val isDiscovered: Boolean = false,
    val isFavorite: Boolean = false,
    val sightingsCount: Int = 0,
    val isCustom: Boolean = false,
    val isSynced: Boolean = true
)