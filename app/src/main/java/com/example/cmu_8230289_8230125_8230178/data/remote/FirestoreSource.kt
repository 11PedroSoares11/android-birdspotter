package com.example.cmu_8230289_8230125_8230178.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreSource(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun uploadObservation(observationId: String, observationData: Map<String, Any>): Result<Boolean> {
        return try {
            db.collection("observations")
                .document(observationId)
                .set(observationData)
                .await()
            Result.success(true)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

}