package com.example.cmu_8230289_8230125_8230178.data.repository

import android.util.Log
import com.example.cmu_8230289_8230125_8230178.data.local.dao.UserDao
import com.example.cmu_8230289_8230125_8230178.data.local.entity.UserEntity
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.ProfileSighting
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.parseProfileSighting
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface IUserRepository {
    val scope: CoroutineScope

    fun getLocalUserProfileFlow(uid: String): Flow<User?>

    fun getUserProfile(
        onSuccess: (User) -> Unit,
        onFailure: (Exception) -> Unit
    )

    fun createFallbackUser(currentUser: FirebaseUser): User

    fun checkAndUpdateStreak(user: User)

    fun updateStreakInFirestoreAndRoom(uid: String, newStreak: Int, lastDateStr: String)

    fun updateProfile(
        newName: String,
        newPhotoUrl: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    suspend fun syncPendingProfileChanges()

    fun updatePassword(
        newPass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    fun updateLanguage(
        newLanguage: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    )

    fun deleteAccount(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    @Suppress("UNUSED")
    fun getMySightings(
        onSuccess: (List<ProfileSighting>) -> Unit,
        onFailure: (Exception) -> Unit
    )
}

class UserRepository(
    private val userDao: UserDao,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : IUserRepository {
    override val scope = CoroutineScope(Dispatchers.IO)

    override fun getLocalUserProfileFlow(uid: String): Flow<User?> {
        return userDao.getUserById(uid).map { entity ->
            entity?.let {
                User(
                    uid = it.uid,
                    name = it.name,
                    email = it.email,
                    photoUrl = it.photoUrl,
                    bio = it.bio,
                    totalDiscovered = it.totalDiscovered,
                    totalObservations = it.totalObservations,
                    streakDays = it.streakDays,
                    lastActivityDate = it.lastActivityDate,
                    languageChoice = it.languageChoice
                )
            }
        }
    }

    override fun getUserProfile(
        onSuccess: (User) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            onFailure(Exception("Sessão não encontrada."))
            return
        }

        scope.launch {
            syncPendingProfileChanges()
            val localEntity = try {
                userDao.getUserEntityById(currentUser.uid)
            } catch (e: Exception) {
                null
            }

            if (localEntity != null) {
                val localUser = User(
                    uid = localEntity.uid,
                    name = localEntity.name,
                    email = localEntity.email,
                    photoUrl = localEntity.photoUrl,
                    bio = localEntity.bio,
                    totalDiscovered = localEntity.totalDiscovered,
                    totalObservations = localEntity.totalObservations,
                    streakDays = localEntity.streakDays,
                    lastActivityDate = localEntity.lastActivityDate,
                    languageChoice = localEntity.languageChoice
                )
                withContext(Dispatchers.Main) {
                    onSuccess(localUser)
                }
            }
            firestore.collection("users").document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val remoteUser = document.toObject(User::class.java)?.copy(uid = document.id)
                        if (remoteUser != null) {
                            checkAndUpdateStreak(remoteUser)
                            scope.launch {
                                val currentLocal = userDao.getUserEntityById(currentUser.uid)
                                if (currentLocal == null || currentLocal.isSynced) {
                                    userDao.insertUser(
                                        UserEntity(
                                            uid = remoteUser.uid,
                                            name = remoteUser.name,
                                            email = remoteUser.email,
                                            photoUrl = remoteUser.photoUrl,
                                            bio = remoteUser.bio,
                                            totalDiscovered = remoteUser.totalDiscovered,
                                            totalObservations = remoteUser.totalObservations,
                                            streakDays = remoteUser.streakDays,
                                            lastActivityDate = remoteUser.lastActivityDate,
                                            languageChoice = remoteUser.languageChoice,
                                            isSynced = true
                                        )
                                    )
                                    withContext(Dispatchers.Main) {
                                        onSuccess(remoteUser)
                                    }
                                }
                            }
                        } else if (localEntity == null) {
                            onSuccess(createFallbackUser(currentUser))
                        }
                    } else if (localEntity == null) {
                        onSuccess(createFallbackUser(currentUser))
                    }
                }
                .addOnFailureListener { exception ->
                    if (localEntity == null) {
                        onFailure(exception)
                    }
                }
        }
    }

    override fun createFallbackUser(currentUser: com.google.firebase.auth.FirebaseUser): User {
        return User(
            uid = currentUser.uid,
            name = currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "",
            email = currentUser.email ?: "",
            photoUrl = currentUser.photoUrl?.toString()
        )
    }

    override fun checkAndUpdateStreak(user: User) {
        val currentUid = auth.currentUser?.uid ?: return
        if (user.uid.isEmpty() || user.uid != currentUid) return

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayDate = Date()
        val todayStr = dateFormat.format(todayDate)
        val lastDateStr = user.lastActivityDate

        if (lastDateStr.isEmpty()) {
            updateStreakInFirestoreAndRoom(currentUid, newStreak = 1, lastDateStr = todayStr)
            return
        }

        try {
            val lastDate = dateFormat.parse(lastDateStr) ?: return

            val calToday = Calendar.getInstance().apply {
                time = todayDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val calLast = Calendar.getInstance().apply {
                time = lastDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffInMillis = calToday.timeInMillis - calLast.timeInMillis
            val daysBetween = TimeUnit.MILLISECONDS.toDays(diffInMillis)

            when {
                daysBetween == 0L -> { }
                daysBetween == 1L -> {
                    updateStreakInFirestoreAndRoom(currentUid, newStreak = user.streakDays + 1, lastDateStr = todayStr)
                }
                daysBetween > 1L -> {
                    updateStreakInFirestoreAndRoom(currentUid, newStreak = 1, lastDateStr = todayStr)
                }
            }
        } catch (e: Exception) {
            Log.e("UserRepository", "Erro ao processar streak: ${e.message}")
        }
    }

    override fun updateStreakInFirestoreAndRoom(uid: String, newStreak: Int, lastDateStr: String) {
        scope.launch {
            try {
                val currentLocal = userDao.getUserEntityById(uid)
                if (currentLocal != null) {
                    userDao.insertUser(
                        currentLocal.copy(
                            streakDays = newStreak,
                            lastActivityDate = lastDateStr
                        )
                    )
                }
            } catch (e: Exception) {
                Log.w("UserRepository", "Erro ao atualizar streak no Room: ${e.message}")
            }

            val updates = mapOf(
                "streakDays" to newStreak,
                "lastActivityDate" to lastDateStr
            )

            firestore.collection("users").document(uid)
                .set(updates, SetOptions.merge())
                .addOnFailureListener { e ->
                    Log.e("UserRepository", "Erro ao atualizar streak no Firestore: ${e.message}")
                }
        }
    }

    override fun updateProfile(
        newName: String,
        newPhotoUrl: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            onError("Sessão inválida.")
            return
        }

        scope.launch {
            val existing = try {
                userDao.getUserEntityById(currentUser.uid)
            } catch (e: Exception) {
                null
            }

            val updatedEntity = existing?.copy(
                name = newName.trim(),
                photoUrl = newPhotoUrl ?: existing.photoUrl,
                isSynced = false
            ) ?: UserEntity(
                uid = currentUser.uid,
                name = newName.trim(),
                email = currentUser.email ?: "",
                photoUrl = newPhotoUrl,
                isSynced = false
            )

            try {
                userDao.insertUser(updatedEntity)
            } catch (e: Exception) {
                Log.e("UserRepository", "Erro ao atualizar utilizador no Room: ${e.message}")
            }

            withContext(Dispatchers.Main) {
                onSuccess()
            }

            try {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(newName.trim())
                    .build()

                currentUser.updateProfile(profileUpdates).await()

                val updates = mapOf(
                    "name" to newName.trim(),
                    "photoUrl" to (newPhotoUrl ?: "")
                )
                firestore.collection("users").document(currentUser.uid)
                    .set(updates, SetOptions.merge())
                    .await()

                userDao.insertUser(updatedEntity.copy(isSynced = true))
            } catch (e: Exception) {
                Log.w("UserRepository", "Aviso: Perfil atualizado no Room. Sincronização pendente: ${e.message}")
            }
        }
    }

    override suspend fun syncPendingProfileChanges() {
        try {
            val unsyncedList = userDao.getUnsyncedUsers()
            val currentUser = auth.currentUser ?: return

            for (userEntity in unsyncedList) {
                if (userEntity.uid == currentUser.uid) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(userEntity.name)
                        .build()

                    currentUser.updateProfile(profileUpdates).await()

                    val updates = mapOf(
                        "name" to userEntity.name,
                        "photoUrl" to (userEntity.photoUrl ?: "")
                    )
                    firestore.collection("users").document(currentUser.uid)
                        .set(updates, SetOptions.merge())
                        .await()

                    userDao.insertUser(userEntity.copy(isSynced = true))
                }
            }
        } catch (e: Exception) {
            Log.w("UserRepository", "Falha na sincronização de perfil pendente: ${e.message}")
        }
    }

    override fun updatePassword(
        newPass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            onError("Sessão inválida.")
            return
        }

        currentUser.updatePassword(newPass)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { e ->
                onError("Erro ao atualizar palavra-passe: ${e.localizedMessage}")
            }
    }

    override fun updateLanguage(
        newLanguage: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        scope.launch {
            try {
                val currentLocal = userDao.getUserEntityById(uid)
                if (currentLocal != null) {
                    userDao.insertUser(currentLocal.copy(languageChoice = newLanguage))
                }
                firestore.collection("users").document(uid)
                    .set(mapOf("languageChoice" to newLanguage), SetOptions.merge())
                    .await()
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.w("UserRepository", "Erro ao atualizar idioma: ${e.message}")
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Erro ao atualizar idioma.")
                }
            }
        }
    }

    override fun deleteAccount(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            onError("Sessão inválida.")
            return
        }

        val uid = currentUser.uid

        scope.launch {
            try {
                firestore.collection("users").document(uid).delete().await()
                try {
                    userDao.deleteUserById(uid)
                } catch (e: Exception) {
                    Log.w("UserRepository", "Aviso ao apagar utilizador local: ${e.message}")
                }
                currentUser.delete().await()

                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                Log.e("UserRepository", "Erro ao eliminar conta: ${e.message}")
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Erro ao eliminar a conta.")
                }
            }
        }
    }

    @Suppress("UNUSED")
    override fun getMySightings(
        onSuccess: (List<ProfileSighting>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            onFailure(
                Exception("Inicia sessão para consultar o teu mapa.")
            )
            return
        }

        firestore.collection("sightings")
            .whereEqualTo("userId", currentUser.uid)
            .get()
            .addOnSuccessListener { result ->

                val sightings = result.documents.map {
                    parseProfileSighting(it)
                }

                onSuccess(sightings)
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }
}