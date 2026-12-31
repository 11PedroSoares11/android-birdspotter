package com.example.cmu_8230289_8230125_8230178.data.repository

import android.util.Log
import com.google.firebase.FirebaseApp
import com.example.cmu_8230289_8230125_8230178.domain.model.Groups
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

data class SocialRealtimeData(
    val allUsers: List<User> = emptyList(),
    val friendIds: Set<String> = emptySet(),
    val pendingRequestIds: Set<String> = emptySet(),
    val sentRequestIds: Set<String> = emptySet(),
    val pendingGroupInvites: List<Groups> = emptyList(),
    val groups: List<Groups> = emptyList()
)

interface ISocialRepository {

    fun getCurrentUserId(): String

    suspend fun getAllOtherUsers(currentUid: String): List<User>
    suspend fun getFriendIds(currentUid: String): List<String>
    suspend fun getPendingRequestIds(currentUid: String): List<String>
    suspend fun checkSentRequest(targetUid: String, currentUid: String): Boolean

    suspend fun sendFriendRequest(targetUid: String, currentUid: String)
    suspend fun cancelSentRequest(targetUid: String, currentUid: String)
    suspend fun acceptRequest(targetUid: String, currentUid: String)
    suspend fun rejectRequest(targetUid: String, currentUid: String)
    suspend fun removeFriend(targetUid: String, currentUid: String)
    suspend fun addFriendDirectly(targetUid: String, currentUid: String)

    suspend fun getAllSightings(): List<Observation>
    suspend fun getFavoriteSpeciesNames(currentUserId: String): Set<String>
    suspend fun getRankings(orderField: String): List<User>

    suspend fun getGroups(): List<Groups>
    suspend fun createGroup(group: Groups)
    suspend fun getPendingGroupInvites(currentUid: String): List<Groups>
    suspend fun createGroupWithInvites(group: Groups, invitedUserUids: List<String>)
    suspend fun acceptGroupInvite(group: Groups, currentUid: String)
    suspend fun rejectGroupInvite(groupId: String, currentUid: String)
    suspend fun joinGroupDirectly(groupId: String, currentUid: String)

    fun listenToSocialData(
        currentUid: String,
        onUpdate: (SocialRealtimeData) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration?

    fun listenToAllSightings(
        onUpdate: (List<Observation>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration?

    fun listenToFavoriteSpeciesNames(
        currentUserId: String,
        onUpdate: (Set<String>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration?

    fun listenToRankings(
        orderField: String,
        onUpdate: (List<User>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration?
}

class SocialRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ISocialRepository {

    override fun getCurrentUserId(): String =
        auth.currentUser?.uid ?: ""

    override suspend fun getAllOtherUsers(currentUid: String): List<User> {
        val snapshot = firestore.collection("users").get(Source.SERVER).await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(User::class.java)?.copy(uid = document.id)
        }.filter {
            it.uid != currentUid
        }
    }

    override suspend fun getFriendIds(currentUid: String): List<String> {
        val snapshot = firestore.collection("users")
            .document(currentUid)
            .collection("friends")
            .get(Source.SERVER)
            .await()

        return snapshot.documents.map { it.id }
    }

    override suspend fun getPendingRequestIds(currentUid: String): List<String> {
        val snapshot = firestore.collection("users")
            .document(currentUid)
            .collection("friend_requests")
            .get(Source.SERVER)
            .await()

        return snapshot.documents.map { it.id }
    }

    override suspend fun checkSentRequest(
        targetUid: String,
        currentUid: String
    ): Boolean {
        return firestore.collection("users")
            .document(targetUid)
            .collection("friend_requests")
            .document(currentUid)
            .get(Source.SERVER)
            .await()
            .exists()
    }

    override suspend fun sendFriendRequest(
        targetUid: String,
        currentUid: String
    ) {
        firestore.collection("users")
            .document(targetUid)
            .collection("friend_requests")
            .document(currentUid)
            .set(
                mapOf(
                    "timestamp" to Timestamp.now(),
                    "senderUid" to currentUid
                )
            )
            .await()
    }

    override suspend fun cancelSentRequest(
        targetUid: String,
        currentUid: String
    ) {
        firestore.collection("users")
            .document(targetUid)
            .collection("friend_requests")
            .document(currentUid)
            .delete()
            .await()
    }

    override suspend fun acceptRequest(
        targetUid: String,
        currentUid: String
    ) {
        val now = Timestamp.now()
        val batch = firestore.batch()

        val currentUserRef =
            firestore.collection("users").document(currentUid)

        val targetUserRef =
            firestore.collection("users").document(targetUid)

        batch.set(
            currentUserRef.collection("friends").document(targetUid),
            mapOf("since" to now)
        )

        batch.set(
            targetUserRef.collection("friends").document(currentUid),
            mapOf("since" to now)
        )

        batch.delete(
            currentUserRef.collection("friend_requests").document(targetUid)
        )

        batch.commit().await()
    }

    override suspend fun rejectRequest(
        targetUid: String,
        currentUid: String
    ) {
        firestore.collection("users")
            .document(currentUid)
            .collection("friend_requests")
            .document(targetUid)
            .delete()
            .await()
    }

    override suspend fun removeFriend(
        targetUid: String,
        currentUid: String
    ) {
        val batch = firestore.batch()

        batch.delete(
            firestore.collection("users")
                .document(currentUid)
                .collection("friends")
                .document(targetUid)
        )

        batch.delete(
            firestore.collection("users")
                .document(targetUid)
                .collection("friends")
                .document(currentUid)
        )

        batch.commit().await()
    }

    override suspend fun addFriendDirectly(
        targetUid: String,
        currentUid: String
    ) {
        val now = Timestamp.now()
        val batch = firestore.batch()

        val currentUserRef =
            firestore.collection("users").document(currentUid)

        val targetUserRef =
            firestore.collection("users").document(targetUid)

        batch.set(
            currentUserRef.collection("friends").document(targetUid),
            mapOf("since" to now)
        )

        batch.set(
            targetUserRef.collection("friends").document(currentUid),
            mapOf("since" to now)
        )

        batch.delete(
            currentUserRef.collection("friend_requests").document(targetUid)
        )

        batch.delete(
            targetUserRef.collection("friend_requests").document(currentUid)
        )

        batch.commit().await()
    }

    override suspend fun getAllSightings(): List<Observation> {
        val snapshot = firestore.collection("sightings")
            .get(Source.SERVER)
            .await()

        return snapshot.documents
            .mapNotNull { it.toObservation() }
            .sortedByDescending { it.createdAt.toDate().time }
    }

    override suspend fun getFavoriteSpeciesNames(
        currentUserId: String
    ): Set<String> {
        val userRef = firestore.collection("users")
            .document(currentUserId)

        val progressSnapshot = userRef.collection("user_progress")
            .whereEqualTo("isFavorite", true)
            .get(Source.SERVER)
            .await()

        val customSnapshot = userRef.collection("custom_species")
            .whereEqualTo("isFavorite", true)
            .get(Source.SERVER)
            .await()

        val favoriteIds = progressSnapshot.documents.map { it.id }
        val favoriteNames = mutableSetOf<String>()

        customSnapshot.documents
            .mapNotNull { it.getString("name") }
            .forEach {
                favoriteNames.add(it.trim().lowercase())
            }

        favoriteIds.chunked(10).forEach { chunk ->
            if (chunk.isNotEmpty()) {
                val speciesSnapshot = firestore.collection("species")
                    .whereIn(FieldPath.documentId(), chunk)
                    .get(Source.SERVER)
                    .await()

                speciesSnapshot.documents
                    .mapNotNull { it.getString("name") }
                    .forEach {
                        favoriteNames.add(it.trim().lowercase())
                    }
            }
        }

        return favoriteNames
    }

    override suspend fun getRankings(orderField: String): List<User> {
        val snapshot = firestore.collection("users")
            .get(Source.SERVER)
            .await()

        return sortRankingUsers(snapshot.documents, orderField)
    }

    override suspend fun getGroups(): List<Groups> {
        val currentUid = getCurrentUserId()
        if (currentUid.isBlank()) return emptyList()

        val currentUserSnapshot = firestore.collection("users")
            .document(currentUid)
            .get(Source.SERVER)
            .await()

        val currentUserName = currentUserSnapshot.getString("name")
            ?: currentUserSnapshot.getString("email")?.substringBefore("@")
            ?: ""

        val snapshot = firestore.collection("groups")
            .get(Source.SERVER)
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(Groups::class.java)?.copy(id = document.id)
        }.filter { group ->
            group.creatorId == currentUid ||
                    currentUid in group.memberIds ||
                    currentUid in group.members ||
                    (
                            currentUserName.isNotBlank() &&
                                    currentUserName in group.members
                            )
        }
    }

    override suspend fun createGroup(group: Groups) {
        val document = if (group.id.isNotBlank()) {
            firestore.collection("groups").document(group.id)
        } else {
            firestore.collection("groups").document()
        }

        document.set(group.copy(id = document.id)).await()
    }

    override suspend fun getPendingGroupInvites(
        currentUid: String
    ): List<Groups> {
        val snapshot = firestore.collection("users")
            .document(currentUid)
            .collection("group_invites")
            .get(Source.SERVER)
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(Groups::class.java)?.copy(id = document.id)
        }
    }

    override suspend fun createGroupWithInvites(
        group: Groups,
        invitedUserUids: List<String>
    ) {
        val groupRef = firestore.collection("groups").document()

        val memberIds = (group.memberIds + group.creatorId)
            .filter { it.isNotBlank() }
            .distinct()

        val groupWithId = group.copy(
            id = groupRef.id,
            memberIds = memberIds
        )

        groupRef.set(groupWithId).await()

        invitedUserUids.distinct()
            .filter {
                it.isNotBlank() && it != group.creatorId
            }
            .forEach { invitedUid ->
                firestore.collection("users")
                    .document(invitedUid)
                    .collection("group_invites")
                    .document(groupRef.id)
                    .set(groupWithId)
                    .await()
            }
    }

    override suspend fun acceptGroupInvite(
        group: Groups,
        currentUid: String
    ) {
        val groupRef = firestore.collection("groups")
            .document(group.id)

        val groupSnapshot = groupRef.get(Source.SERVER).await()
        if (!groupSnapshot.exists()) return

        val existingMembers =
            groupSnapshot.get("members") as? List<String> ?: emptyList()

        val existingMemberIds =
            groupSnapshot.get("memberIds") as? List<String> ?: emptyList()

        val currentUserSnapshot = firestore.collection("users")
            .document(currentUid)
            .get(Source.SERVER)
            .await()

        val currentUserName = currentUserSnapshot.getString("name")
            ?: currentUserSnapshot.getString("email")?.substringBefore("@")
            ?: "Membro"

        val batch = firestore.batch()

        batch.update(
            groupRef,
            mapOf(
                "members" to (existingMembers + currentUserName).distinct(),
                "memberIds" to (existingMemberIds + currentUid).distinct()
            )
        )

        batch.delete(
            firestore.collection("users")
                .document(currentUid)
                .collection("group_invites")
                .document(group.id)
        )

        batch.commit().await()
    }

    override suspend fun rejectGroupInvite(
        groupId: String,
        currentUid: String
    ) {
        firestore.collection("users")
            .document(currentUid)
            .collection("group_invites")
            .document(groupId)
            .delete()
            .await()
    }

    override suspend fun joinGroupDirectly(
        groupId: String,
        currentUid: String
    ) {
        val groupRef = firestore.collection("groups")
            .document(groupId)

        val groupSnapshot = groupRef.get(Source.SERVER).await()
        if (!groupSnapshot.exists()) return

        val existingMembers =
            groupSnapshot.get("members") as? List<String> ?: emptyList()

        val existingMemberIds =
            groupSnapshot.get("memberIds") as? List<String> ?: emptyList()

        val currentUserSnapshot = firestore.collection("users")
            .document(currentUid)
            .get(Source.SERVER)
            .await()

        val currentUserName = currentUserSnapshot.getString("name")
            ?: currentUserSnapshot.getString("email")?.substringBefore("@")
            ?: "Membro"

        groupRef.update(
            mapOf(
                "members" to (existingMembers + currentUserName).distinct(),
                "memberIds" to (existingMemberIds + currentUid).distinct()
            )
        ).await()
    }

    override fun listenToSocialData(
        currentUid: String,
        onUpdate: (SocialRealtimeData) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration? {
        if (currentUid.isBlank()) return null

        val registrations = CopyOnWriteArrayList<ListenerRegistration>()
        val outgoingListeners =
            ConcurrentHashMap<String, ListenerRegistration>()

        val outgoingRequestIds =
            ConcurrentHashMap.newKeySet<String>()

        val lock = Any()

        var allUsers: List<User> = emptyList()
        var friendIds: Set<String> = emptySet()
        var pendingRequestIds: Set<String> = emptySet()
        var pendingGroupInvites: List<Groups> = emptyList()
        var allGroups: List<Groups> = emptyList()
        var groups: List<Groups> = emptyList()
        var currentUserName = ""

        fun refreshVisibleGroups() {
            groups = allGroups.filter { group ->
                group.creatorId == currentUid ||
                        currentUid in group.memberIds ||
                        currentUid in group.members ||
                        (
                                currentUserName.isNotBlank() &&
                                        currentUserName in group.members
                                )
            }
        }

        fun emit() {
            val data = synchronized(lock) {
                SocialRealtimeData(
                    allUsers = allUsers,
                    friendIds = friendIds,
                    pendingRequestIds = pendingRequestIds,
                    sentRequestIds = outgoingRequestIds.toSet(),
                    pendingGroupInvites = pendingGroupInvites,
                    groups = groups
                )
            }

            onUpdate(data)
        }

        fun updateOutgoingListeners(userIds: Set<String>) {
            val targetsToRemove = outgoingListeners.keys
                .filter { it !in userIds }

            targetsToRemove.forEach { targetUid ->
                outgoingListeners.remove(targetUid)?.remove()
                outgoingRequestIds.remove(targetUid)
            }

            userIds.forEach { targetUid ->
                if (
                    targetUid == currentUid ||
                    outgoingListeners.containsKey(targetUid)
                ) {
                    return@forEach
                }

                val registration = firestore.collection("users")
                    .document(targetUid)
                    .collection("friend_requests")
                    .document(currentUid)
                    .addSnapshotListener(MetadataChanges.INCLUDE) { document, error ->
                        if (error != null) {
                            onError(error)
                            return@addSnapshotListener
                        }

                        if (document?.metadata?.isFromCache == true) {
                            return@addSnapshotListener
                        }

                        if (document?.exists() == true) {
                            outgoingRequestIds.add(targetUid)
                        } else {
                            outgoingRequestIds.remove(targetUid)
                        }

                        emit()
                    }

                val previous = outgoingListeners.putIfAbsent(
                    targetUid,
                    registration
                )

                if (previous != null) {
                    registration.remove()
                }
            }
        }

        registrations += firestore.collection("users")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                val users = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(User::class.java)?.copy(uid = document.id)
                }.orEmpty().filter {
                    it.uid != currentUid
                }

                synchronized(lock) {
                    allUsers = users
                }

                updateOutgoingListeners(users.map { it.uid }.toSet())
                emit()
            }

        registrations += firestore.collection("users")
            .document(currentUid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { document, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (document?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                currentUserName = document?.getString("name")
                    ?: document?.getString("email")?.substringBefore("@")
                            ?: ""

                synchronized(lock) {
                    refreshVisibleGroups()
                }

                emit()
            }

        registrations += firestore.collection("users")
            .document(currentUid)
            .collection("friends")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                synchronized(lock) {
                    friendIds = snapshot?.documents
                        ?.map { it.id }
                        ?.toSet() ?: emptySet()
                }

                emit()
            }

        registrations += firestore.collection("users")
            .document(currentUid)
            .collection("friend_requests")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                synchronized(lock) {
                    pendingRequestIds = snapshot?.documents
                        ?.map { it.id }
                        ?.toSet() ?: emptySet()
                }

                emit()
            }

        registrations += firestore.collection("users")
            .document(currentUid)
            .collection("group_invites")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                synchronized(lock) {
                    pendingGroupInvites = snapshot?.documents
                        ?.mapNotNull { document ->
                            document.toObject(Groups::class.java)
                                ?.copy(id = document.id)
                        }
                        .orEmpty()
                }

                emit()
            }

        registrations += firestore.collection("groups")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                val groupsFromFirestore =
                    snapshot?.documents?.mapNotNull { document ->
                        document.toObject(Groups::class.java)
                            ?.copy(id = document.id)
                    }.orEmpty()

                synchronized(lock) {
                    allGroups = groupsFromFirestore
                    refreshVisibleGroups()
                }

                emit()
            }

        return object : ListenerRegistration {
            override fun remove() {
                registrations.forEach { it.remove() }
                outgoingListeners.values.forEach { it.remove() }
                outgoingListeners.clear()
                outgoingRequestIds.clear()
            }
        }
    }

    override fun listenToAllSightings(
        onUpdate: (List<Observation>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return firestore.collection("sightings")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                val sightings = snapshot?.documents
                    ?.mapNotNull { it.toObservation() }
                    .orEmpty()
                    .sortedByDescending {
                        it.createdAt.toDate().time
                    }

                onUpdate(sightings)
            }
    }

    override fun listenToFavoriteSpeciesNames(
        currentUserId: String,
        onUpdate: (Set<String>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration? {
        if (currentUserId.isBlank()) return null

        val userRef = firestore.collection("users")
            .document(currentUserId)

        val registrations = CopyOnWriteArrayList<ListenerRegistration>()

        var speciesNames: Map<String, String> = emptyMap()
        var favoriteIds: Set<String> = emptySet()
        var customFavoriteNames: Set<String> = emptySet()

        fun emit() {
            val names = favoriteIds.mapNotNull {
                speciesNames[it]
            }.map {
                it.trim().lowercase()
            }.toSet() + customFavoriteNames

            onUpdate(names)
        }

        registrations += firestore.collection("species")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                speciesNames = snapshot?.documents?.mapNotNull { document ->
                    document.getString("name")?.let {
                        document.id to it
                    }
                }?.toMap().orEmpty()

                emit()
            }

        registrations += userRef.collection("user_progress")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                favoriteIds = snapshot?.documents
                    ?.filter {
                        it.getBoolean("isFavorite") == true
                    }
                    ?.map { it.id }
                    ?.toSet()
                    .orEmpty()

                emit()
            }

        registrations += userRef.collection("custom_species")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot?.metadata?.isFromCache == true) {
                    return@addSnapshotListener
                }

                customFavoriteNames = snapshot?.documents
                    ?.filter {
                        it.getBoolean("isFavorite") == true
                    }
                    ?.mapNotNull {
                        it.getString("name")
                    }
                    ?.map {
                        it.trim().lowercase()
                    }
                    ?.toSet()
                    .orEmpty()

                emit()
            }

        return object : ListenerRegistration {
            override fun remove() {
                registrations.forEach { it.remove() }
            }
        }
    }

    override fun listenToRankings(
        orderField: String,
        onUpdate: (List<User>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        val usersQuery = firestore.collection("users")
        val listenerHasReceivedServerSnapshot = AtomicBoolean(false)

        val listener = usersQuery.addSnapshotListener(
            MetadataChanges.INCLUDE
        ) { snapshot, error ->
            if (error != null) {
                Log.e(
                    "SocialRepository",
                    "Erro no listener dos rankings: ${error.message}",
                    error
                )
                onError(error)
                return@addSnapshotListener
            }

            if (snapshot == null || snapshot.metadata.isFromCache) {
                return@addSnapshotListener
            }

            listenerHasReceivedServerSnapshot.set(true)
            val users = sortRankingUsers(snapshot.documents, orderField)

            Log.d(
                "SocialRepository",
                "Rankings recebidos do servidor. Projeto=${FirebaseApp.getInstance().options.projectId}, UID=${auth.currentUser?.uid}, utilizadores=${users.size}"
            )

            onUpdate(users)
        }

        usersQuery.get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                if (listenerHasReceivedServerSnapshot.get()) {
                    return@addOnSuccessListener
                }

                val users = sortRankingUsers(snapshot.documents, orderField)

                Log.d(
                    "SocialRepository",
                    "Rankings carregados diretamente do servidor. Projeto=${FirebaseApp.getInstance().options.projectId}, UID=${auth.currentUser?.uid}, utilizadores=${users.size}"
                )

                onUpdate(users)
            }
            .addOnFailureListener { error ->
                Log.e(
                    "SocialRepository",
                    "Não foi possível obter os rankings do servidor: ${error.message}",
                    error
                )
                onError(error)
            }

        return listener
    }

    private fun sortRankingUsers(
        documents: List<DocumentSnapshot>,
        orderField: String
    ): List<User> {
        val users = documents.mapNotNull { document ->
            document.toObject(User::class.java)?.copy(uid = document.id)
        }

        return when (orderField) {
            "totalObservations" -> users.sortedWith(
                compareByDescending<User> { it.totalObservations }
                    .thenBy { it.name.lowercase() }
                    .thenBy { it.uid }
            )

            else -> users.sortedWith(
                compareByDescending<User> { it.totalDiscovered }
                    .thenBy { it.name.lowercase() }
                    .thenBy { it.uid }
            )
        }
    }

    private fun DocumentSnapshot.toObservation(): Observation? {
        val observation = toObject(Observation::class.java) ?: return null

        val latitude = readCoordinate("latitude", "lat")
            ?: observation.latitude

        val longitude = readCoordinate("longitude", "lng", "lon")
            ?: observation.longitude

        return observation.copy(
            id = id,
            latitude = latitude,
            longitude = longitude,
            createdAt = readCreatedAt()
        )
    }

    private fun DocumentSnapshot.readCreatedAt(): Timestamp {
        val value = get("createdAt") ?: get("timestamp")

        return when (value) {
            is Timestamp -> value
            is Number -> Timestamp(Date(value.toLong()))
            else -> Timestamp.now()
        }
    }

    private fun DocumentSnapshot.readCoordinate(
        vararg fieldNames: String
    ): Double? {
        fieldNames.forEach { fieldName ->
            val value = get(fieldName)

            val coordinate = when (value) {
                is Number -> value.toDouble()
                is String -> value.trim()
                    .replace(',', '.')
                    .toDoubleOrNull()
                else -> null
            }

            if (coordinate != null && coordinate.isFinite()) {
                return coordinate
            }
        }

        return null
    }
}