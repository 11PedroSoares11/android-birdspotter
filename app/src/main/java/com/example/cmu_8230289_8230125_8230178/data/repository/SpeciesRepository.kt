package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.data.local.dao.BirdDao
import com.example.cmu_8230289_8230125_8230178.presentation.observation.BirdSpeciesInfo
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface ISpeciesRepository {
    val scope: CoroutineScope

    fun getKnownSpecies(
        onSuccess: (List<BirdSpeciesInfo>) -> Unit,
        onFailure: (Exception) -> Unit
    )
}

class SpeciesRepository(
    private val birdDao: BirdDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ISpeciesRepository {
    override val scope = CoroutineScope(Dispatchers.IO)

    override fun getKnownSpecies(
        onSuccess: (List<BirdSpeciesInfo>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        firestore.collection("species")
            .get()
            .addOnSuccessListener { result ->
                val speciesList = result.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val scientificName = doc.getString("scientificName") ?: ""
                    val type = doc.getString("type") ?: ""
                    BirdSpeciesInfo(
                        id = doc.id,
                        name = name,
                        scientificName = scientificName,
                        type = type
                    )
                }
                onSuccess(speciesList)
            }
            .addOnFailureListener { exception ->
                scope.launch {
                    try {
                        val localBirds = birdDao.getAllBirds().first()
                        if (localBirds.isNotEmpty()) {
                            val speciesList = localBirds.map { bird ->
                                BirdSpeciesInfo(
                                    id = bird.id,
                                    name = bird.name,
                                    scientificName = bird.scientificName,
                                    type = bird.type
                                )
                            }
                            onSuccess(speciesList)
                        } else {
                            onFailure(exception)
                        }
                    } catch (e: Exception) {
                        onFailure(exception)
                    }
                }
            }
    }
}