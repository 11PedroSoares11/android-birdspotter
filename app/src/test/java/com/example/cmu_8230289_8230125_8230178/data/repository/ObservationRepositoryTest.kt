package com.example.cmu_8230289_8230125_8230178.data.repository

import com.example.cmu_8230289_8230125_8230178.data.local.dao.BirdDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.ObservationDao
import com.example.cmu_8230289_8230125_8230178.data.local.dao.UserDao
import com.example.cmu_8230289_8230125_8230178.data.local.entity.ObservationEntity
import com.example.cmu_8230289_8230125_8230178.util.FirebaseStaticMockRule
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ObservationRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val firebase = FirebaseStaticMockRule()

    private lateinit var observationDao: ObservationDao
    private lateinit var birdDao: BirdDao
    private lateinit var userDao: UserDao
    private lateinit var repository: ObservationRepository

    @Before
    fun setUp() {
        observationDao = mock()
        birdDao = mock()
        userDao = mock()
        repository = ObservationRepository(
            observationDao = observationDao,
            birdDao = birdDao,
            userDao = userDao,
            auth = firebase.auth,
            firestore = firebase.firestore,
            storage = mock(),
            scope = kotlinx.coroutines.CoroutineScope(mainDispatcherRule.testDispatcher)
        )
    }

    @Test
    fun getLocalObservations_MapsEntitiesToDomainModels() = runTest {
        val entity = ObservationEntity(
            id = "o1",
            userId = "u1",
            observerName = "Ana",
            speciesName = "Pardal",
            scientificName = "Passer domesticus",
            birdType = "Passeriforme",
            comments = "Muito bonito",
            latitude = 41.0,
            longitude = -8.0,
            imageUrl = "http://foto.jpg"
        )
        whenever(observationDao.getAllObservations()).thenReturn(flowOf(listOf(entity)))

        val list = repository.getLocalObservations().first()

        assertThat(list).hasSize(1)
        assertThat(list[0].id).isEqualTo("o1")
        assertThat(list[0].speciesName).isEqualTo("Pardal")
        assertThat(list[0].observerName).isEqualTo("Ana")
        assertThat(list[0].imageUrl).isEqualTo("http://foto.jpg")
    }

    @Test
    fun registerSighting_NotSignedIn_TriggersOnError() {
        firebase.signOut()
        var errorMsg: String? = null

        repository.registerSighting(
            speciesName = "Pardal",
            scientificName = "Passer domesticus",
            birdType = "Passeriforme",
            comments = "Nota",
            latitude = 41.0,
            longitude = -8.0,
            imageUri = null,
            matchedSpecies = null,
            onSuccess = {},
            onError = { errorMsg = it }
        )

        assertThat(errorMsg).isEqualTo("Sessão não válida.")
    }

    @Test
    fun registerSighting_SignedIn_SavesToLocalDao() = runTest {
        firebase.signIn("u1")
        val sightingsCollection: com.google.firebase.firestore.CollectionReference = mock()
        val sightingDoc: com.google.firebase.firestore.DocumentReference = mock()
        whenever(firebase.firestore.collection("sightings")).thenReturn(sightingsCollection)
        whenever(sightingsCollection.document()).thenReturn(sightingDoc)
        whenever(sightingDoc.id).thenReturn("s1")

        var successCalled = false

        repository.registerSighting(
            speciesName = "Águia-real",
            scientificName = "Aquila chrysaetos",
            birdType = "Rapina",
            comments = "Avistada no monte",
            latitude = 41.5,
            longitude = -8.2,
            imageUri = null,
            matchedSpecies = null,
            onSuccess = { successCalled = true },
            onError = {}
        )

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        verify(observationDao).insertObservation(any())
        assertThat(successCalled).isTrue()
    }
}