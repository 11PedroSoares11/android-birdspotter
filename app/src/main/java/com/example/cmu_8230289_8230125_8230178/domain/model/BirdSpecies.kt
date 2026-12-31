package com.example.cmu_8230289_8230125_8230178.domain.model

data class BirdSpecies(
    val id: String = "",
    val name: String = "",
    val scientificName: String = "",
    val isDiscovered: Boolean = false,
    val isFavorite: Boolean = false,
    val sightingsCount: Int = 0,
    val region: String = "",
    val type: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val isCustom: Boolean = false
)