package com.example.cmu_8230289_8230125_8230178.data.repository

import android.util.Log
import com.example.cmu_8230289_8230125_8230178.data.local.dao.BirdDao
import com.example.cmu_8230289_8230125_8230178.data.local.entity.BirdEntity
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicLong

interface ICollectionRepository {
    val scope: CoroutineScope
    fun getLocalCollection(): Flow<List<BirdSpecies>>
    fun listenToUserCollection(
        onUpdate: (List<BirdSpecies>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration?
    suspend fun toggleFavorite(birdId: String, newFavoriteState: Boolean)
}

class CollectionRepository(
    private val birdDao: BirdDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ICollectionRepository {

    override val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val syncRevision = AtomicLong(0L)

    override fun getLocalCollection(): Flow<List<BirdSpecies>> {
        return birdDao.getAllBirds().map { entities ->
            entities.map { entity ->
                BirdSpecies(
                    id = entity.id,
                    name = entity.name,
                    scientificName = entity.scientificName,
                    type = entity.type,
                    region = entity.region,
                    description = entity.description,
                    imageUrl = entity.imageUrl,
                    isDiscovered = entity.isDiscovered,
                    isFavorite = entity.isFavorite,
                    sightingsCount = entity.sightingsCount,
                    isCustom = entity.isCustom
                )
            }
        }
    }

    override fun listenToUserCollection(
        onUpdate: (List<BirdSpecies>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration? {
        val userId = auth.currentUser?.uid

        var globalSpecies: List<BirdSpecies> = emptyList()
        var userProgressMap: Map<String, DocumentSnapshot> = emptyMap()
        var customSpecies: List<BirdSpecies> = emptyList()

        var hasSpeciesSnapshot = false
        var hasProgressSnapshot = userId.isNullOrBlank()
        var hasCustomSpeciesSnapshot = userId.isNullOrBlank()

        fun combineAndEmit() {
            if (!hasSpeciesSnapshot ||
                !hasProgressSnapshot ||
                !hasCustomSpeciesSnapshot
            ) return

            val updatedGlobalList = globalSpecies.map { bird ->
                val progress = userProgressMap[bird.id]

                if (progress == null) {
                    bird.copy(
                        isDiscovered = false,
                        isFavorite = false,
                        sightingsCount = 0
                    )
                } else {
                    val sightings =
                        (progress.get("sightingsCount") as? Number)?.toInt() ?: 0

                    bird.copy(
                        isDiscovered = progress.getBoolean("isDiscovered") == true,
                        isFavorite = progress.getBoolean("isFavorite") == true,
                        sightingsCount = sightings
                    )
                }
            }

            val fullCollection = (updatedGlobalList + customSpecies)
                .distinctBy { it.id }

            val revision = syncRevision.incrementAndGet()

            scope.launch {
                syncMutex.withLock {
                    if (revision != syncRevision.get()) return@withLock

                    try {
                        val remoteIds = fullCollection.map { it.id }.toSet()
                        val localBirds = birdDao.getAllBirds().first()

                        localBirds
                            .filter { it.isSynced && it.id !in remoteIds }
                            .forEach { birdDao.deleteBird(it) }

                        fullCollection.forEach { bird ->
                            birdDao.insertBird(
                                BirdEntity(
                                    id = bird.id,
                                    name = bird.name,
                                    scientificName = bird.scientificName,
                                    type = bird.type,
                                    region = bird.region,
                                    description = bird.description,
                                    imageUrl = bird.imageUrl.orEmpty(),
                                    isDiscovered = bird.isDiscovered,
                                    isFavorite = bird.isFavorite,
                                    sightingsCount = bird.sightingsCount,
                                    isCustom = bird.isCustom,
                                    isSynced = true
                                )
                            )
                        }
                    } catch (e: Exception) {
                        Log.e(
                            "CollectionRepo",
                            "Erro ao sincronizar a coleção local: ${e.message}",
                            e
                        )
                    }
                }
            }

            onUpdate(fullCollection)
        }

        val speciesListener = firestore.collection("species")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    Log.e(
                        "CollectionRepo",
                        "Erro no listener de espécies: ${error.message}",
                        error
                    )
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                globalSpecies = snapshot?.documents?.mapNotNull { document ->
                    val bird = document.toObject(BirdSpecies::class.java)
                        ?: return@mapNotNull null

                    bird.copy(
                        id = document.id,
                        imageUrl = document.getString("imageUrl")
                            ?: document.getString("imageURL")
                            ?: bird.imageUrl
                    )
                } ?: emptyList()

                hasSpeciesSnapshot = true
                combineAndEmit()
            }

        if (userId.isNullOrBlank()) {
            return speciesListener
        }

        val userRef = firestore.collection("users").document(userId)

        val progressListener = userRef.collection("user_progress")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    Log.e(
                        "CollectionRepo",
                        "Erro no listener de progresso: ${error.message}",
                        error
                    )
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                userProgressMap =
                    snapshot?.documents?.associateBy { it.id } ?: emptyMap()

                hasProgressSnapshot = true
                combineAndEmit()
            }

        val customSpeciesListener = userRef.collection("custom_species")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    Log.e(
                        "CollectionRepo",
                        "Erro no listener de espécies personalizadas: ${error.message}",
                        error
                    )
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                customSpecies = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(BirdSpecies::class.java)?.copy(
                        id = document.id,
                        isDiscovered = true,
                        isCustom = true
                    )
                } ?: emptyList()

                hasCustomSpeciesSnapshot = true
                combineAndEmit()
            }

        return object : ListenerRegistration {
            override fun remove() {
                speciesListener.remove()
                progressListener.remove()
                customSpeciesListener.remove()
            }
        }
    }

    override suspend fun toggleFavorite(
        birdId: String,
        newFavoriteState: Boolean
    ) {
        try {
            val localBird = birdDao.getBirdById(birdId)

            if (localBird != null) {
                birdDao.insertBird(
                    localBird.copy(isFavorite = newFavoriteState)
                )
            }
        } catch (e: Exception) {
            Log.e(
                "CollectionRepo",
                "Erro ao atualizar favorito no Room: ${e.message}",
                e
            )
        }

        try {
            val userId = auth.currentUser?.uid ?: return
            val userRef = firestore.collection("users").document(userId)

            val customDocRef =
                userRef.collection("custom_species").document(birdId)

            val customSnapshot = customDocRef.get(Source.SERVER).await()

            if (customSnapshot.exists()) {
                customDocRef.set(
                    mapOf("isFavorite" to newFavoriteState),
                    SetOptions.merge()
                ).await()
            } else {
                userRef.collection("user_progress").document(birdId).set(
                    mapOf("isFavorite" to newFavoriteState),
                    SetOptions.merge()
                ).await()
            }
        } catch (e: Exception) {
            Log.w(
                "CollectionRepo",
                "Favorito atualizado localmente; sincronização pendente: ${e.message}",
                e
            )
        }
    }
}