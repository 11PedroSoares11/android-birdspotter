package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.util.FirebaseStaticMockRule
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.example.cmu_8230289_8230125_8230178.util.completedTask
import com.google.common.truth.Truth.assertThat
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class SocialRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val firebase = FirebaseStaticMockRule()

    private lateinit var repository: SocialRepository

    @Before
    fun setUp() {
        repository = SocialRepository(
            auth = firebase.auth,
            firestore = firebase.firestore
        )
    }

    @Test
    fun getCurrentUserId_WhenNotSignedIn_ReturnsEmptyString() {
        firebase.signOut()
        assertThat(repository.getCurrentUserId()).isEmpty()
    }

    @Test
    fun getCurrentUserId_WhenSignedIn_ReturnsUid() {
        firebase.signIn("u1")
        assertThat(repository.getCurrentUserId()).isEqualTo("u1")
    }

    @Test
    fun getRankings_LoadsAllUsersFromServerAndSortsByField() = runTest {
        val usersCollection: CollectionReference = mock()
        val snapshot: QuerySnapshot = mock()
        val doc1: DocumentSnapshot = mock()
        val doc2: DocumentSnapshot = mock()
        val task = completedTask(snapshot)

        whenever(firebase.firestore.collection("users")).thenReturn(usersCollection)
        whenever(usersCollection.get(Source.SERVER)).thenReturn(task)

        whenever(snapshot.documents).thenReturn(listOf(doc1, doc2))
        whenever(doc1.id).thenReturn("1")
        whenever(doc1.toObject(User::class.java)).thenReturn(
            User(name = "Ana", totalDiscovered = 20)
        )
        whenever(doc2.id).thenReturn("2")
        whenever(doc2.toObject(User::class.java)).thenReturn(
            User(name = "Rui", totalDiscovered = 10)
        )

        val rankings = repository.getRankings("totalDiscovered")

        assertThat(rankings).hasSize(2)
        assertThat(rankings[0].name).isEqualTo("Ana")
        assertThat(rankings[1].name).isEqualTo("Rui")
    }

    @Test
    fun cancelSentRequest_DeletesDocumentInTargetUserFriendRequests() = runTest {
        val usersCollection: CollectionReference = mock()
        val userDoc: DocumentReference = mock()
        val reqCollection: CollectionReference = mock()
        val reqDoc: DocumentReference = mock()
        val task = completedTask<Void?>(null)

        whenever(firebase.firestore.collection("users")).thenReturn(usersCollection)
        whenever(usersCollection.document("targetUser")).thenReturn(userDoc)
        whenever(userDoc.collection("friend_requests")).thenReturn(reqCollection)
        whenever(reqCollection.document("currentUser")).thenReturn(reqDoc)
        whenever(reqDoc.delete()).thenReturn(task)

        repository.cancelSentRequest("targetUser", "currentUser")

        verify(reqDoc).delete()
    }
}