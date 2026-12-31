package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

interface IAuthRepository {
    val currentUserId: String?

    suspend fun login(email: String, pass: String): AuthResult

    suspend fun register(name: String, email: String, pass: String): AuthResult

    suspend fun sendPasswordResetEmail(email: String)
    fun logout()
}

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : IAuthRepository {

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override suspend fun login(email: String, pass: String): AuthResult {
        return auth.signInWithEmailAndPassword(email, pass).await()
    }

    override suspend fun register(name: String, email: String, pass: String): AuthResult {
        val result = auth.createUserWithEmailAndPassword(email, pass).await()
        val userId = result.user?.uid ?: throw Exception("ID de utilizador inválido.")
        val newUser = User(
            uid = userId,
            name = name.trim(),
            email = email.trim(),
            photoUrl = null,
            bio = "",
            totalDiscovered = 0,
            totalObservations = 0,
            streakDays = 0,
            lastActivityDate = ""
        )

        firestore.collection("users").document(userId).set(newUser).await()
        return result
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    override fun logout() {
        auth.signOut()
    }
}