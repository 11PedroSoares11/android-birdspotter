package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import com.example.cmu_8230289_8230125_8230178.data.repository.SocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: SocialRepository

    private val pertoDeLisboa = Observation(id = "perto", speciesName = "Pardal", latitude = 38.7419, longitude = -9.1426)
    private val limiteExcedido = Observation(id = "limite", speciesName = "Melro", latitude = 38.7469, longitude = -9.1426)
    private val porto = Observation(id = "porto", speciesName = "Gaivota", latitude = 41.1579, longitude = -8.6291)
    private val semCoordenadas = Observation(id = "zero", speciesName = "Corvo", latitude = 0.0, longitude = 0.0)

    private val all = listOf(pertoDeLisboa, limiteExcedido, porto, semCoordenadas)

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun createViewModel(
        uid: String = "me",
        sightings: List<Observation> = all,
        favoriteNames: Set<String> = emptySet()
    ): FeedViewModel {
        whenever(repository.getCurrentUserId()).thenReturn(uid)
        runBlocking {
            whenever(repository.getAllSightings()).thenReturn(sightings)
            whenever(repository.getFavoriteSpeciesNames(any())).thenReturn(favoriteNames)
        }
        return FeedViewModel(repository)
    }

    @Test
    fun init_LoadsAllSightingsWithAllFilter() = runTest {
        val viewModel = createViewModel()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.currentFilter).isEqualTo(FeedFilter.ALL)
        assertThat(state.observations).isEqualTo(all)
        assertThat(state.isLoading).isFalse()
        assertThat(state.errorMessage).isNull()
    }

    @Test
    fun init_ShowsLoadingUntilRepositoryResponds() = runTest {
        val viewModel = createViewModel()
        assertThat(viewModel.uiState.value.observations).isEmpty()

        advanceUntilIdle()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun loadFeed_RepositoryFails_ShowsError() = runTest {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        whenever(repository.getAllSightings()).thenThrow(IllegalStateException("Sem ligação"))

        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sem ligação")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.observations).isEmpty()
    }

    @Test
    fun refreshFeed_AfterFailure_ClearsErrorAndShowsData() = runTest {
        whenever(repository.getCurrentUserId()).thenReturn("me")
        whenever(repository.getAllSightings())
            .thenThrow(IllegalStateException("Sem ligação"))
            .thenReturn(all)

        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(FeedEvent.RefreshFeed)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isNull()
        assertThat(viewModel.uiState.value.observations).isEqualTo(all)
    }

    @Test
    fun regionFilter_KeepsOnlySightingsWithinOneKilometer_AndSightingsWithoutCoordinates() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.REGION))
        advanceUntilIdle()

        val ids = viewModel.uiState.value.observations.map { it.id }
        assertThat(ids).containsExactly("perto", "zero")
        assertThat(ids).doesNotContain("limite")
        assertThat(ids).doesNotContain("porto")
    }

    @Test
    fun regionFilter_PartialZeroCoordinate_IsTreatedAsNoLocation() = runTest {
        val partial = Observation(id = "parcial", latitude = 41.0, longitude = 0.0)
        val viewModel = createViewModel(sightings = listOf(partial))
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.REGION))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.observations).containsExactly(partial)
    }

    @Test
    fun favoritesFilter_KeepsSightingsOfFavoriteSpeciesIgnoringCaseAndSpaces() = runTest {
        val sightings = listOf(
            Observation(id = "1", speciesName = "  Pardal "),
            Observation(id = "2", speciesName = "GAIVOTA"),
            Observation(id = "3", speciesName = "Melro")
        )
        val viewModel = createViewModel(sightings = sightings, favoriteNames = setOf("pardal", "gaivota"))
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.FAVORITES))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.observations.map { it.id }).containsExactly("1", "2")
    }

    @Test
    fun favoritesFilter_NoFavoriteSpecies_ReturnsEmptyList() = runTest {
        val viewModel = createViewModel(favoriteNames = emptySet())
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.FAVORITES))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.observations).isEmpty()
    }

    @Test
    fun favoritesFilter_NoSignedInUser_ReturnsEmptyAndDoesNotQueryFavorites() = runTest {
        val viewModel = createViewModel(uid = "")
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.FAVORITES))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.observations).isEmpty()
        verify(repository, never()).getFavoriteSpeciesNames(any())
    }

    @Test
    fun setFilter_SameFilter_DoesNotReloadFeed() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.ALL))
        advanceUntilIdle()

        verify(repository, times(1)).getAllSightings()
    }

    @Test
    fun setFilter_DifferentFilter_AppliesFilterFromCacheAndStoresFilter() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.REGION))
        advanceUntilIdle()

        verify(repository, times(1)).getAllSightings()
        assertThat(viewModel.uiState.value.currentFilter).isEqualTo(FeedFilter.REGION)
    }

    @Test
    fun refreshFeed_ReloadsKeepingCurrentFilter() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.REGION))
        advanceUntilIdle()

        viewModel.onEvent(FeedEvent.RefreshFeed)
        advanceUntilIdle()

        verify(repository, times(2)).getAllSightings()
        assertThat(viewModel.uiState.value.currentFilter).isEqualTo(FeedFilter.REGION)
    }
}