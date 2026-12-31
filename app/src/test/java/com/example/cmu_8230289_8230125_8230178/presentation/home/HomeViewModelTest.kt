package com.example.cmu_8230289_8230125_8230178.presentation.home

import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaDayForecast
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaWeatherForecast
import com.example.cmu_8230289_8230125_8230178.data.repository.IpmaWeatherRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.UserRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.util.FirebaseStaticMockRule
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.example.cmu_8230289_8230125_8230178.util.completedTask
import com.google.android.gms.tasks.Task
import com.google.common.truth.Truth.assertThat
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val firebase = FirebaseStaticMockRule()

    private val uid = "u1"
    private val usersCollection: CollectionReference = mock()
    private val userDocument: DocumentReference = mock()
    private val userRepository: UserRepository = mock()
    private val weatherRepository: IpmaWeatherRepository = mock()
    private val listenerCaptor = argumentCaptor<EventListener<DocumentSnapshot>>()

    private var originalTimeZone: TimeZone? = null

    private val porto = IpmaLocation("Porto", 1131200)
    private val lisboa = IpmaLocation("Lisboa", 1110600)
    private val sampleForecast = IpmaWeatherForecast(
        locationName = "Porto",
        dataUpdate = "2026-12-11T12:00:00",
        days = listOf(
            IpmaDayForecast(
                forecastDate = "2026-12-11",
                minTemperature = 10.0,
                maxTemperature = 18.0,
                precipitationProbability = 15.0,
                windDirection = "NO",
                weatherTypeId = 1,
                weatherDescription = "Céu limpo",
                windSpeedDescription = "Fraco"
            )
        )
    )

    @Before
    fun fixTimeZone() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        runBlocking {
            whenever(weatherRepository.getLocations()).thenReturn(emptyList())
        }
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(originalTimeZone)
    }

    private fun dateString(daysFromToday: Int): String {
        val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysFromToday) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
    }

    private fun signedInViewModel(customRepo: UserRepository = userRepository): HomeViewModel {
        firebase.signIn(uid)
        whenever(firebase.firestore.collection("users")).thenReturn(usersCollection)
        whenever(usersCollection.document(uid)).thenReturn(userDocument)
        val anyMap: Map<String, Any> = any()
        whenever(userDocument.update(anyMap)).thenReturn(mock())
        stubHotAlertData(favoriteIds = emptyList(), favoriteNames = emptyList(), sightings = emptyList())
        return HomeViewModel(customRepo, weatherRepository)
    }

    private fun emitUser(user: User, exists: Boolean = true) {
        verify(userDocument).addSnapshotListener(listenerCaptor.capture())
        val snapshot: DocumentSnapshot = mock()
        whenever(snapshot.exists()).thenReturn(exists)
        whenever(snapshot.id).thenReturn(uid)
        whenever(snapshot.toObject(User::class.java)).thenReturn(user)
        listenerCaptor.lastValue.onEvent(snapshot, null)
    }

    private fun document(id: String = "", strings: Map<String, String> = emptyMap()): DocumentSnapshot {
        val doc: DocumentSnapshot = mock()
        whenever(doc.id).thenReturn(id)
        strings.forEach { (field, value) -> whenever(doc.getString(field)).thenReturn(value) }
        return doc
    }

    private fun querySnapshot(docs: List<DocumentSnapshot>): QuerySnapshot {
        val snapshot: QuerySnapshot = mock()
        whenever(snapshot.documents).thenReturn(docs)
        return snapshot
    }

    private fun stubHotAlertData(
        favoriteIds: List<String>,
        favoriteNames: List<String>,
        sightings: List<Triple<String, String, String>>
    ) {
        val progressTask = completedTask(querySnapshot(favoriteIds.map { document(id = it) }))
        val speciesTask = completedTask(
            querySnapshot(favoriteNames.map { document(strings = mapOf("name" to it)) })
        )
        val sightingsTask = completedTask(
            querySnapshot(
                sightings.map { (userId, species, observer) ->
                    document(strings = mapOf("userId" to userId, "speciesName" to species, "observerName" to observer))
                }
            )
        )

        val progressCollection: CollectionReference = mock()
        val progressQuery: Query = mock()
        whenever(userDocument.collection("user_progress")).thenReturn(progressCollection)
        whenever(progressCollection.whereEqualTo("isFavorite", true)).thenReturn(progressQuery)
        whenever(progressQuery.get()).thenReturn(progressTask)

        val speciesCollection: CollectionReference = mock()
        val speciesQuery: Query = mock()
        whenever(firebase.firestore.collection("species")).thenReturn(speciesCollection)
        whenever(speciesCollection.whereIn(any<FieldPath>(), any<List<String>>())).thenReturn(speciesQuery)
        whenever(speciesQuery.get()).thenReturn(speciesTask)

        val sightingsCollection: CollectionReference = mock()
        val ordered: Query = mock()
        val limited: Query = mock()
        whenever(firebase.firestore.collection("sightings")).thenReturn(sightingsCollection)
        whenever(sightingsCollection.orderBy("createdAt", Query.Direction.DESCENDING)).thenReturn(ordered)
        whenever(ordered.limit(10)).thenReturn(limited)
        whenever(limited.get()).thenReturn(sightingsTask)
    }

    @Test
    fun init_NoSignedInUser_DoesNotTouchFirestore() = runTest {
        firebase.signOut()

        val viewModel = HomeViewModel(userRepository, weatherRepository)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value).isEqualTo(HomeUiState())
        verifyNoInteractions(firebase.firestore)
    }

    @Test
    fun init_SignedInUser_ListensToUserDocument() {
        signedInViewModel()
        verify(userDocument).addSnapshotListener(any<EventListener<DocumentSnapshot>>())
    }

    @Test
    fun snapshotError_ShowsErrorMessage() {
        val viewModel = signedInViewModel()
        verify(userDocument).addSnapshotListener(listenerCaptor.capture())

        val mockException: FirebaseFirestoreException = mock()
        whenever(mockException.localizedMessage).thenReturn("Sem permissão")

        listenerCaptor.lastValue.onEvent(null, mockException)

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sem permissão")
    }

    @Test
    fun clearError_RemovesErrorMessage() {
        val viewModel = signedInViewModel()
        verify(userDocument).addSnapshotListener(listenerCaptor.capture())

        val mockException: FirebaseFirestoreException = mock()
        whenever(mockException.localizedMessage).thenReturn("Falhou")

        listenerCaptor.lastValue.onEvent(null, mockException)
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(HomeEvent.ClearError)

        assertThat(viewModel.uiState.value.errorMessage).isNull()
    }

    @Test
    fun refreshData_StartsListeningAgain() {
        val viewModel = signedInViewModel()

        viewModel.onEvent(HomeEvent.RefreshData)

        verify(userDocument, times(2)).addSnapshotListener(any<EventListener<DocumentSnapshot>>())
    }

    @Test
    fun snapshotWithUser_UpdatesProfileUsingDocumentId() = runTest {
        val viewModel = signedInViewModel()

        emitUser(User(name = "Ana", totalDiscovered = 12, totalObservations = 30, streakDays = 4, lastActivityDate = dateString(0)))
        advanceUntilIdle()

        val profile = viewModel.uiState.value.userProfile
        assertThat(profile.uid).isEqualTo(uid)
        assertThat(profile.name).isEqualTo("Ana")
        assertThat(profile.totalDiscovered).isEqualTo(12)
        assertThat(profile.streakDays).isEqualTo(4)
    }

    @Test
    fun snapshotForMissingDocument_KeepsDefaultProfile() = runTest {
        val viewModel = signedInViewModel()

        emitUser(User(name = "Ana"), exists = false)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.userProfile).isEqualTo(User())
    }

    @Test
    fun streak_DelegatesToUserRepository() = runTest {
        val user = User(uid = uid, streakDays = 4, lastActivityDate = dateString(-1))
        signedInViewModel()

        emitUser(user)
        advanceUntilIdle()

        verify(userRepository).checkAndUpdateStreak(user)
    }

    @Test
    fun hotAlert_FavoriteSpeciesSeenByAnotherUser_ShowsAlertWithDetails() = runTest {
        val viewModel = signedInViewModel()
        stubHotAlertData(
            favoriteIds = listOf("sp1"),
            favoriteNames = listOf("Pardal"),
            sightings = listOf(Triple("outro", "Pardal", "João"))
        )

        emitUser(User(lastActivityDate = dateString(0)))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.showHotAlert).isTrue()
        assertThat(state.hotAlertMessage).contains("Pardal")
        assertThat(state.hotAlertMessage).contains("João")
    }

    @Test
    fun hotAlert_MatchIgnoresCaseAndSurroundingSpaces() = runTest {
        val viewModel = signedInViewModel()
        stubHotAlertData(
            favoriteIds = listOf("sp1"),
            favoriteNames = listOf("Pardal"),
            sightings = listOf(Triple("outro", "  PARDAL ", "Rita"))
        )

        emitUser(User(lastActivityDate = dateString(0)))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.showHotAlert).isTrue()
    }

    @Test
    fun hotAlert_OwnSightingsAreIgnored() = runTest {
        val viewModel = signedInViewModel()
        stubHotAlertData(
            favoriteIds = listOf("sp1"),
            favoriteNames = listOf("Pardal"),
            sightings = listOf(Triple(uid, "Pardal", "Eu"))
        )

        emitUser(User(lastActivityDate = dateString(0)))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.showHotAlert).isFalse()
        assertThat(viewModel.uiState.value.hotAlertMessage).isEmpty()
    }

    @Test
    fun hotAlert_SightingOfNonFavoriteSpecies_DoesNotShowAlert() = runTest {
        val viewModel = signedInViewModel()
        stubHotAlertData(
            favoriteIds = listOf("sp1"),
            favoriteNames = listOf("Pardal"),
            sightings = listOf(Triple("outro", "Melro", "Rita"))
        )

        emitUser(User(lastActivityDate = dateString(0)))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.showHotAlert).isFalse()
    }

    @Test
    fun hotAlert_NoFavorites_DoesNotShowAlertNorQuerySightings() = runTest {
        val viewModel = signedInViewModel()
        stubHotAlertData(favoriteIds = emptyList(), favoriteNames = emptyList(), sightings = emptyList())

        emitUser(User(lastActivityDate = dateString(0)))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.showHotAlert).isFalse()
        assertThat(viewModel.uiState.value.hotAlertMessage).isEmpty()
        verify(firebase.firestore, never()).collection("sightings")
    }

    // --- Testes IPMA Weather (2.º Milestone) ---

    @Test
    fun init_LoadsLocationsSelectsPortoByDefaultAndFetchesForecast() = runTest {
        firebase.signOut()
        whenever(weatherRepository.getLocations()).thenReturn(listOf(lisboa, porto))
        whenever(weatherRepository.getForecast(porto)).thenReturn(sampleForecast)

        val viewModel = HomeViewModel(userRepository, weatherRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.weatherLocations).containsExactly(lisboa, porto)
        assertThat(state.selectedWeatherLocation).isEqualTo(porto)
        assertThat(state.weatherForecast).isEqualTo(sampleForecast)
        assertThat(state.isWeatherLoading).isFalse()
        assertThat(state.weatherError).isNull()
    }

    @Test
    fun selectWeatherLocation_UpdatesLocationAndFetchesNewForecast() = runTest {
        firebase.signOut()
        val lisboaForecast = sampleForecast.copy(locationName = "Lisboa")
        whenever(weatherRepository.getLocations()).thenReturn(listOf(lisboa, porto))
        whenever(weatherRepository.getForecast(porto)).thenReturn(sampleForecast)
        whenever(weatherRepository.getForecast(lisboa)).thenReturn(lisboaForecast)

        val viewModel = HomeViewModel(userRepository, weatherRepository)
        advanceUntilIdle()

        viewModel.onEvent(HomeEvent.SelectWeatherLocation(lisboa))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.selectedWeatherLocation).isEqualTo(lisboa)
        assertThat(viewModel.uiState.value.weatherForecast).isEqualTo(lisboaForecast)
    }

    @Test
    fun refreshWeather_ReloadsForecastForSelectedLocation() = runTest {
        firebase.signOut()
        whenever(weatherRepository.getLocations()).thenReturn(listOf(porto))
        whenever(weatherRepository.getForecast(porto)).thenReturn(sampleForecast)

        val viewModel = HomeViewModel(userRepository, weatherRepository)
        advanceUntilIdle()

        viewModel.onEvent(HomeEvent.RefreshWeather)
        advanceUntilIdle()

        verify(weatherRepository, times(2)).getForecast(porto)
    }

    @Test
    fun loadWeatherLocations_WhenRepositoryThrows_SetsWeatherError() = runTest {
        firebase.signOut()
        whenever(weatherRepository.getLocations()).thenThrow(RuntimeException("Offline"))

        val viewModel = HomeViewModel(userRepository, weatherRepository)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.weatherError).isEqualTo("Não foi possível carregar as localidades.")
        assertThat(viewModel.uiState.value.isWeatherLoading).isFalse()

        viewModel.onEvent(HomeEvent.ClearError)
        assertThat(viewModel.uiState.value.weatherError).isNull()
    }
}