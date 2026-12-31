package com.example.cmu_8230289_8230125_8230178.util

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.mockito.MockedStatic
import org.mockito.Mockito
import org.mockito.kotlin.mock

class FirebaseStaticMockRule : TestWatcher() {

    val auth: FirebaseAuth = mock()
    val firestore: FirebaseFirestore = mock()

    private var authStatic: MockedStatic<FirebaseAuth>? = null
    private var firestoreStatic: MockedStatic<FirebaseFirestore>? = null

    override fun starting(description: Description) {
        authStatic = Mockito.mockStatic(FirebaseAuth::class.java).apply {
            `when`<FirebaseAuth> { FirebaseAuth.getInstance() }.thenReturn(auth)
        }
        firestoreStatic = Mockito.mockStatic(FirebaseFirestore::class.java).apply {
            `when`<FirebaseFirestore> { FirebaseFirestore.getInstance() }.thenReturn(firestore)
        }
    }

    override fun finished(description: Description) {
        authStatic?.close()
        firestoreStatic?.close()
    }

    fun signIn(uid: String = "u1"): FirebaseUser {
        val user: FirebaseUser = mock()
        Mockito.`when`(user.uid).thenReturn(uid)
        Mockito.`when`(auth.currentUser).thenReturn(user)
        return user
    }

    fun signOut() {
        Mockito.`when`(auth.currentUser).thenReturn(null)
    }
}