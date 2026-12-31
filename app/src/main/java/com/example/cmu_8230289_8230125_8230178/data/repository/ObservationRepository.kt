package com.example.cmu_8230289_8230125_8230178.data.repository

import android.net.Uri
import android.util.Log

import com.example.cmu_8230289_8230125_8230178.data.local.dao.BirdDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.ObservationDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.UserDao

import com.example.cmu_8230289_8230125_8230178.data.local.entity.BirdEntity
import com.example.cmu_8230289_8230125_8230178.data.local.entity.ObservationEntity

import com.example.cmu_8230289_8230125_8230178.domain.model.Observation

import com.example.cmu_8230289_8230125_8230178.presentation.observation.BirdSpeciesInfo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.storage.FirebaseStorage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Date
import java.util.Locale

interface IObservationRepository {
    fun getLocalObservations(): Flow<List<Observation>>

    fun fetchAndCacheRecentObservations(
        limit: Long = 200,
        onSuccess: (List<Observation>) -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    )

    fun getRecentObservations(
        limit: Long = 20,
        onSuccess: (List<Observation>) -> Unit,
        onFailure: (Exception) -> Unit
    )

    fun registerSighting(
        speciesName: String,
        scientificName: String,
        birdType: String,
        comments: String,
        latitude: Double,
        longitude: Double,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    fun registerSighting(
        speciesName: String,
        scientificName: String,
        birdType: String,
        location: String,
        comments: String,
        latitude: Double,
        longitude: Double,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    suspend fun syncSingleSightingToFirebase(
        localEntity: ObservationEntity,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        currentUserUid: String,
        observerName: String
    )

    suspend fun syncUnsyncedObservations()
}

class ObservationRepository(
    private val observationDao: ObservationDao,
    private val birdDao: BirdDao? = null,
    private val userDao: UserDao? = null,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : IObservationRepository {

    override fun getLocalObservations(): Flow<List<Observation>> {
        val everyMinute = flow {
            while (true) {
                emit(Unit)
                delay(60_000)
            }
        }

        return combine(observationDao.getAllObservations(), everyMinute) { entities, _ ->

            val since = System.currentTimeMillis() - 24L * 60 * 60 * 1000

            entities.filter { it.timestamp >= since }.map { entity ->

                Observation(
                    id = entity.id,
                    userId = entity.userId,
                    observerName = entity.observerName,
                    speciesName = entity.speciesName,
                    birdType = entity.birdType,
                    location = entity.location,
                    comments = entity.comments,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    imageUrl = entity.imageUrl ?: "",
                    createdAt = com.google.firebase.Timestamp(java.util.Date(entity.timestamp))
                )
            }
        }
    }

    override fun fetchAndCacheRecentObservations(
        limit: Long,
        onSuccess: (List<Observation>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {

        val since = com.google.firebase.Timestamp(
            java.util.Date(System.currentTimeMillis() - 24L * 60 * 60 * 1000)
        )

        firestore.collection("sightings")
            .whereGreaterThanOrEqualTo("createdAt", since)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .addOnSuccessListener { result ->
                val observations = result.documents.mapNotNull { document ->
                    val remoteObservation =
                        document.toObject(Observation::class.java)
                            ?: return@mapNotNull null

                    val storedLocation = document.getString("location")
                    val storedComments =
                        document.getString("comments").orEmpty()
                    val isLegacyDocument = storedLocation == null

                    remoteObservation.copy(
                        id = document.id,
                        location = storedLocation ?: storedComments,
                        comments = if (isLegacyDocument) {
                            ""
                        } else {
                            storedComments
                        }
                    )
                }

                scope.launch {
                    observations.forEach { observation ->
                        val entity = ObservationEntity(
                            id = observation.id,
                            userId = observation.userId,
                            observerName = observation.observerName,
                            speciesName = observation.speciesName,
                            scientificName = "",
                            birdType = observation.birdType,
                            location = observation.location,
                            comments = observation.comments,
                            latitude = observation.latitude,
                            longitude = observation.longitude,
                            imageUrl = observation.imageUrl,
                            timestamp = observation.createdAt.toDate().time,
                            isSynced = true
                        )

                        observationDao.insertObservation(entity)
                    }
                }

                onSuccess(observations)
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    override fun getRecentObservations(
        limit: Long,
        onSuccess: (List<Observation>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        fetchAndCacheRecentObservations(
            limit,
            onSuccess,
            onFailure
        )
    }

    override fun registerSighting(
        speciesName: String,
        scientificName: String,
        birdType: String,
        comments: String,
        latitude: Double,
        longitude: Double,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        registerSighting(
            speciesName = speciesName,
            scientificName = scientificName,
            birdType = birdType,
            location = "",
            comments = comments,
            latitude = latitude,
            longitude = longitude,
            imageUri = imageUri,
            matchedSpecies = matchedSpecies,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    override fun registerSighting(
        speciesName: String,
        scientificName: String,
        birdType: String,
        location: String,
        comments: String,
        latitude: Double,
        longitude: Double,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            onError("Sessão não válida.")
            return
        }

        val sightingId =
            firestore.collection("sightings").document().id

        val observerName =
            currentUser.displayName
                ?: currentUser.email?.substringBefore("@")
                ?: "Utilizador"

        val timestamp = System.currentTimeMillis()

        val localEntity = ObservationEntity(
            id = sightingId,
            userId = currentUser.uid,
            observerName = observerName,
            speciesName = speciesName.trim(),
            scientificName = scientificName.trim()
                .ifBlank { speciesName.trim() },
            birdType = birdType.trim(),
            location = location.trim(),
            comments = comments.trim(),
            latitude = latitude,
            longitude = longitude,
            imageUrl = imageUri?.toString() ?: "",
            timestamp = timestamp,
            isSynced = false
        )

        scope.launch {
            try {
                observationDao.insertObservation(localEntity)

                var isNewDiscoveryLocal = false

                if (birdDao != null) {
                    val existing =
                        matchedSpecies?.id?.let {
                            birdDao.getBirdById(it)
                        } ?: birdDao.getBirdByName(speciesName.trim())

                    if (existing != null) {
                        if (!existing.isDiscovered) {
                            isNewDiscoveryLocal = true
                        }

                        val updatedBird = existing.copy(
                            isDiscovered = true,
                            sightingsCount = existing.sightingsCount + 1
                        )

                        birdDao.insertBird(updatedBird)
                    } else {
                        isNewDiscoveryLocal = true

                        val customBird = BirdEntity(
                            id = customSpeciesDocumentId(speciesName),
                            name = speciesName.trim(),
                            scientificName = scientificName.trim()
                                .ifBlank { speciesName.trim() },
                            type = birdType.trim(),
                            region = location.trim(),
                            description = comments.trim(),
                            imageUrl = imageUri?.toString() ?: "",
                            isDiscovered = true,
                            isFavorite = false,
                            sightingsCount = 1,
                            isCustom = true,
                            isSynced = false
                        )

                        birdDao.insertBird(customBird)
                    }
                } else {
                    isNewDiscoveryLocal = true
                }

                if (userDao != null) {
                    val currentUserEntity =
                        userDao.getUserEntityById(currentUser.uid)

                    if (currentUserEntity != null) {
                        val updatedUser = currentUserEntity.copy(
                            totalObservations =
                                currentUserEntity.totalObservations + 1,

                            totalDiscovered =
                                if (isNewDiscoveryLocal) {
                                    currentUserEntity.totalDiscovered + 1
                                } else {
                                    currentUserEntity.totalDiscovered
                                }
                        )

                        userDao.insertUser(updatedUser)
                    }
                }

                launch(Dispatchers.Main) {
                    onSuccess()
                }

                try {
                    syncSingleSightingToFirebase(
                        localEntity = localEntity,
                        imageUri = imageUri,
                        matchedSpecies = matchedSpecies,
                        currentUserUid = currentUser.uid,
                        observerName = observerName
                    )
                } catch (e: Exception) {
                    Log.w(
                        "ObservationRepository",
                        "Erro na sincronização Firebase em background: ${e.localizedMessage}"
                    )
                }
            } catch (e: Exception) {
                Log.e(
                    "ObservationRepository",
                    "Erro ao guardar no Room: ${e.localizedMessage}"
                )

                launch(Dispatchers.Main) {
                    onError(
                        "Erro ao guardar no dispositivo: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    override suspend fun syncSingleSightingToFirebase(
        localEntity: ObservationEntity,
        imageUri: Uri?,
        matchedSpecies: BirdSpeciesInfo?,
        currentUserUid: String,
        observerName: String
    ) {
        try {
            var remoteImageUrl = localEntity.imageUrl.orEmpty()
            var imageUploadPending = false

            if (
                imageUri != null &&
                imageUri.scheme != "http" &&
                imageUri.scheme != "https"
            ) {
                try {
                    val storageRef = storage.reference.child(
                        "sighting_images/${currentUserUid}_${localEntity.id}.jpg"
                    )

                    storageRef.putFile(imageUri).await()
                    remoteImageUrl = storageRef.downloadUrl.await().toString()
                } catch (e: Exception) {
                    imageUploadPending = true
                    remoteImageUrl = ""
                    Log.w(
                        "ObservationRepository",
                        "Upload de imagem indisponível; a sincronizar avistamento sem foto remota: ${e.localizedMessage}"
                    )
                }
            }

            val observationMap = hashMapOf(
                "id" to localEntity.id,
                "userId" to localEntity.userId,
                "observerName" to observerName,
                "speciesName" to localEntity.speciesName,
                "scientificName" to localEntity.scientificName,
                "birdType" to localEntity.birdType,
                "location" to localEntity.location,
                "comments" to localEntity.comments,
                "latitude" to localEntity.latitude,
                "longitude" to localEntity.longitude,
                "imageUrl" to remoteImageUrl,
                "createdAt" to com.google.firebase.Timestamp(Date(localEntity.timestamp))
            )

            val sightingRef = firestore.collection("sightings")
                .document(localEntity.id)

            sightingRef.set(observationMap, SetOptions.merge()).await()

            val userRef = firestore.collection("users")
                .document(currentUserUid)

            val targetBirdId = resolveGlobalSpeciesId(
                localEntity = localEntity,
                matchedSpecies = matchedSpecies
            )

            val customSpeciesRef = if (targetBirdId == null) {
                resolveCustomSpeciesReference(userRef, localEntity.speciesName)
            } else {
                null
            }

            firestore.runTransaction { transaction ->
                val sightingSnapshot = transaction.get(sightingRef)

                if (sightingSnapshot.getBoolean("statsProcessed") == true) {
                    return@runTransaction false
                }

                val wasAlreadyDiscovered: Boolean
                val currentSightings: Long

                if (targetBirdId != null) {
                    val progressRef = userRef.collection("user_progress")
                        .document(targetBirdId)

                    val progressSnapshot = transaction.get(progressRef)

                    wasAlreadyDiscovered =
                        progressSnapshot.getBoolean("isDiscovered") == true

                    currentSightings =
                        progressSnapshot.getLong("sightingsCount") ?: 0L

                    transaction.set(
                        progressRef,
                        mapOf(
                            "isDiscovered" to true,
                            "sightingsCount" to currentSightings + 1
                        ),
                        SetOptions.merge()
                    )
                } else {
                    val customRef = requireNotNull(customSpeciesRef)
                    val customSnapshot = transaction.get(customRef)

                    wasAlreadyDiscovered = customSnapshot.exists()
                    currentSightings =
                        customSnapshot.getLong("sightingsCount") ?: 0L

                    transaction.set(
                        customRef,
                        mapOf(
                            "name" to localEntity.speciesName.trim(),
                            "scientificName" to localEntity.scientificName.trim()
                                .ifBlank { localEntity.speciesName.trim() },
                            "type" to localEntity.birdType.trim(),
                            "region" to localEntity.location.trim(),
                            "description" to localEntity.comments.trim(),
                            "imageUrl" to remoteImageUrl,
                            "isDiscovered" to true,
                            "isFavorite" to (
                                    customSnapshot.getBoolean("isFavorite") ?: false
                                    ),
                            "sightingsCount" to currentSightings + 1,
                            "isCustom" to true
                        ),
                        SetOptions.merge()
                    )
                }

                val userUpdates = mutableMapOf<String, Any>(
                    "totalObservations" to FieldValue.increment(1)
                )

                if (!wasAlreadyDiscovered) {
                    userUpdates["totalDiscovered"] = FieldValue.increment(1)
                }

                transaction.set(userRef, userUpdates, SetOptions.merge())

                transaction.update(sightingRef, "statsProcessed", true)

                !wasAlreadyDiscovered
            }.await()

            updateLocalBirdAfterSync(
                localEntity = localEntity,
                targetBirdId = targetBirdId,
                customSpeciesRef = customSpeciesRef
            )

            updateLocalUserStatistics(currentUserUid)

            observationDao.insertObservation(
                localEntity.copy(
                    imageUrl = if (imageUploadPending) localEntity.imageUrl else remoteImageUrl,
                    isSynced = !imageUploadPending
                )
            )

        } catch (e: Exception) {
            Log.w(
                "ObservationRepository",
                "Avistamento guardado localmente. Sincronização pendente: ${e.localizedMessage}",
                e
            )
        }
    }

    private suspend fun resolveGlobalSpeciesId(
        localEntity: ObservationEntity,
        matchedSpecies: BirdSpeciesInfo?
    ): String? {
        matchedSpecies?.id
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }

        val speciesCollection = firestore.collection("species")
        val normalizedName = normalizeSpeciesName(localEntity.speciesName)
        val normalizedScientificName =
            normalizeSpeciesName(localEntity.scientificName)

        val snapshot = speciesCollection.get(Source.SERVER).await()

        return snapshot.documents.firstOrNull { document ->
            val documentName =
                normalizeSpeciesName(document.getString("name").orEmpty())
            val documentScientificName =
                normalizeSpeciesName(document.getString("scientificName").orEmpty())

            documentName == normalizedName ||
                    documentScientificName == normalizedName ||
                    (
                            normalizedScientificName.isNotBlank() &&
                                    (
                                            documentName == normalizedScientificName ||
                                                    documentScientificName == normalizedScientificName
                                            )
                            )
        }?.id
    }

    private suspend fun resolveCustomSpeciesReference(
        userRef: DocumentReference,
        speciesName: String
    ): DocumentReference {
        val customCollection = userRef.collection("custom_species")
        val normalizedName = normalizeSpeciesName(speciesName)
        val snapshot = customCollection.get(Source.SERVER).await()

        val existingDocument = snapshot.documents.firstOrNull { document ->
            normalizeSpeciesName(document.getString("name").orEmpty()) == normalizedName
        }

        return existingDocument?.reference
            ?: customCollection.document(customSpeciesDocumentId(speciesName))
    }

    private suspend fun updateLocalBirdAfterSync(
        localEntity: ObservationEntity,
        targetBirdId: String?,
        customSpeciesRef: DocumentReference?
    ) {
        val dao = birdDao ?: return

        if (targetBirdId != null) {
            val progressSnapshot = firestore.collection("users")
                .document(localEntity.userId)
                .collection("user_progress")
                .document(targetBirdId)
                .get(Source.SERVER)
                .await()

            val localBird = dao.getBirdById(targetBirdId)
                ?: dao.getBirdByName(localEntity.speciesName)

            if (localBird != null) {
                if (localBird.id != targetBirdId) {
                    dao.deleteBird(localBird)
                }

                dao.insertBird(
                    localBird.copy(
                        id = targetBirdId,
                        isDiscovered = true,
                        sightingsCount = (
                                progressSnapshot.getLong("sightingsCount") ?: 0L
                                ).toInt(),
                        isFavorite = progressSnapshot.getBoolean("isFavorite") == true,
                        isSynced = true
                    )
                )
            }

            return
        }

        val customRef = customSpeciesRef ?: return
        val customSnapshot = customRef.get(Source.SERVER).await()
        val localBird = dao.getBirdByName(localEntity.speciesName)

        if (localBird != null && localBird.id != customRef.id) {
            dao.deleteBird(localBird)
        }

        val updatedBird = if (localBird != null) {
            localBird.copy(
                id = customRef.id,
                name = customSnapshot.getString("name")
                    ?: localEntity.speciesName,
                scientificName = customSnapshot.getString("scientificName")
                    ?: localEntity.scientificName,
                type = customSnapshot.getString("type")
                    ?: localEntity.birdType,
                region = customSnapshot.getString("region")
                    ?: localEntity.location,
                description = customSnapshot.getString("description")
                    ?: localEntity.comments,
                imageUrl = customSnapshot.getString("imageUrl")
                    ?: localEntity.imageUrl.orEmpty(),
                isDiscovered = true,
                isFavorite = customSnapshot.getBoolean("isFavorite") == true,
                sightingsCount = (
                        customSnapshot.getLong("sightingsCount") ?: 0L
                        ).toInt(),
                isCustom = true,
                isSynced = true
            )
        } else {
            BirdEntity(
                id = customRef.id,
                name = customSnapshot.getString("name")
                    ?: localEntity.speciesName,
                scientificName = customSnapshot.getString("scientificName")
                    ?: localEntity.scientificName,
                type = customSnapshot.getString("type")
                    ?: localEntity.birdType,
                region = customSnapshot.getString("region")
                    ?: localEntity.location,
                description = customSnapshot.getString("description")
                    ?: localEntity.comments,
                imageUrl = customSnapshot.getString("imageUrl")
                    ?: localEntity.imageUrl.orEmpty(),
                isDiscovered = true,
                isFavorite = customSnapshot.getBoolean("isFavorite") == true,
                sightingsCount = (
                        customSnapshot.getLong("sightingsCount") ?: 0L
                        ).toInt(),
                isCustom = true,
                isSynced = true
            )
        }

        dao.insertBird(updatedBird)
    }

    private suspend fun updateLocalUserStatistics(userId: String) {
        val dao = userDao ?: return
        val userSnapshot = firestore.collection("users")
            .document(userId)
            .get(Source.SERVER)
            .await()

        val localUser = dao.getUserEntityById(userId) ?: return

        dao.insertUser(
            localUser.copy(
                totalDiscovered = (
                        userSnapshot.getLong("totalDiscovered") ?: 0L
                        ).toInt(),
                totalObservations = (
                        userSnapshot.getLong("totalObservations") ?: 0L
                        ).toInt()
            )
        )
    }

    private fun normalizeSpeciesName(value: String): String {
        return value.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
    }

    private fun customSpeciesDocumentId(speciesName: String): String {
        val normalizedName = normalizeSpeciesName(speciesName)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizedName.toByteArray(Charsets.UTF_8))

        return "custom_" + digest.joinToString("") {
            "%02x".format(it)
        }
    }

    override suspend fun syncUnsyncedObservations() {
        try {
            val unsynced =
                observationDao.getUnsyncedObservations()

            val currentUser = auth.currentUser ?: return

            for (entity in unsynced) {
                val imageUri =
                    if (entity.imageUrl.isNullOrBlank()) {
                        null
                    } else {
                        Uri.parse(entity.imageUrl)
                    }

                syncSingleSightingToFirebase(
                    localEntity = entity,
                    imageUri = imageUri,
                    matchedSpecies = null,
                    currentUserUid = currentUser.uid,
                    observerName = entity.observerName
                )
            }
        } catch (e: Exception) {
            Log.e(
                "ObservationRepository",
                "Erro na sincronização: ${e.localizedMessage}"
            )
        }
    }
}