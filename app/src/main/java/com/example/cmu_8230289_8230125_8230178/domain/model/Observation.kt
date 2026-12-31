package com.example.cmu_8230289_8230125_8230178.domain.model

import com.google.firebase.Timestamp

data class Observation(
    val id: String = "",
    val userId: String = "",
    val observerName: String = "",
    val speciesName: String = "",
    val birdType: String = "",
    val location: String = "",
    val comments: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageUrl: String = "",
    val createdAt: Timestamp = Timestamp.now()
)