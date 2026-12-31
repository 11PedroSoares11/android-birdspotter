package com.example.cmu_8230289_8230125_8230178.presentation.collection

import com.example.cmu_8230289_8230125_8230178.data.repository.CollectionRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.BirdSpecies
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.example.cmu_8230289_8230125_8230178.util.callOnCleared
import com.google.common.truth.Truth.assertThat
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: CollectionRepository
    private val registration: ListenerRegistration = mock()

    private var onUpdate: ((List<BirdSpecies>) -> Unit)? = null
    private var onError: ((Exception) -> Unit)? = null

    private val aguia = BirdSpecies(id = "1", name = "Águia-real", isDiscovered = true)
    private val pardal = BirdSpecies(id = "2", name = "Pardal")
    private val melro = BirdSpecies(id = "3", name = "Melro", isFavorite = true)

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun createViewModel(local: Flow<List<BirdSpecies>> = flowOf(emptyList())): CollectionViewModel {
        whenever(repository.getLocalCollection()).thenReturn(local)
        whenever(repository.listenToUserCollection(any(), any())).doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            onUpdate = invocation.getArgument<Any>(0) as (List<BirdSpecies>) -> Unit
            @Suppress("UNCHECKED_CAST")
            onError = invocation.getArgument<Any>(1) as (Exception) -> Unit
            registration
        }
        return CollectionViewModel(repository)
    }

    @Test
    fun init_StartsInLoadingState() {
        val viewModel = createViewModel()
        assertThat(viewModel.uiState.value.isLoading).isTrue()
        assertThat(viewModel.uiState.value.birdsList).isEmpty()
    }

    @Test
    fun init_LocalCollectionWithData_ShowsBirdsAndStopsLoading() = runTest {
        val viewModel = createViewModel(local = flowOf(listOf(aguia, pardal)))

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.birdsList).containsExactly(aguia, pardal).inOrder()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun init_EmptyLocalCollection_IsIgnoredAndKeepsLoading() = runTest {
        val viewModel = createViewModel(local = flowOf(emptyList()))

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.birdsList).isEmpty()
        assertThat(viewModel.uiState.value.isLoading).isTrue()
    }

    @Test
    fun remoteUpdate_ReplacesListAndStopsLoading() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        onUpdate!!.invoke(listOf(aguia, pardal, melro))

        assertThat(viewModel.uiState.value.birdsList).hasSize(3)
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun remoteError_StopsLoading() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        onError!!.invoke(RuntimeException("sem rede"))

        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun searchQueryChanged_UpdatesQuery() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.SearchQueryChanged("pard"))
        assertThat(viewModel.uiState.value.searchQuery).isEqualTo("pard")
    }

    @Test
    fun filterTabSelected_SelectsTab() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.FilterTabSelected("Encontradas"))
        assertThat(viewModel.uiState.value.selectedFilterTab).isEqualTo("Encontradas")
    }

    @Test
    fun filterTabSelected_SameTabAgain_ResetsToTodas() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.FilterTabSelected("Favoritos"))
        viewModel.onEvent(CollectionEvent.FilterTabSelected("Favoritos"))
        assertThat(viewModel.uiState.value.selectedFilterTab).isEqualTo("Todas")
    }

    @Test
    fun filterTabSelected_DifferentTab_SwitchesDirectly() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.FilterTabSelected("Favoritos"))
        viewModel.onEvent(CollectionEvent.FilterTabSelected("Encontradas"))
        assertThat(viewModel.uiState.value.selectedFilterTab).isEqualTo("Encontradas")
    }

    @Test
    fun filtersUpdated_SetsRegionAndType_AndNullClearsThem() {
        val viewModel = createViewModel()

        viewModel.onEvent(CollectionEvent.FiltersUpdated("Norte", "Rapina"))
        assertThat(viewModel.uiState.value.selectedRegion).isEqualTo("Norte")
        assertThat(viewModel.uiState.value.selectedType).isEqualTo("Rapina")

        viewModel.onEvent(CollectionEvent.FiltersUpdated(null, null))
        assertThat(viewModel.uiState.value.selectedRegion).isNull()
        assertThat(viewModel.uiState.value.selectedType).isNull()
    }

    @Test
    fun setFilterSheetVisible_TogglesSheet() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.SetFilterSheetVisible(true))
        assertThat(viewModel.uiState.value.showRegionTypeFilterSheet).isTrue()
        viewModel.onEvent(CollectionEvent.SetFilterSheetVisible(false))
        assertThat(viewModel.uiState.value.showRegionTypeFilterSheet).isFalse()
    }

    @Test
    fun birdSelected_SetsAndClearsSelection() {
        val viewModel = createViewModel()
        viewModel.onEvent(CollectionEvent.BirdSelected(aguia))
        assertThat(viewModel.uiState.value.selectedBird).isEqualTo(aguia)
        viewModel.onEvent(CollectionEvent.BirdSelected(null))
        assertThat(viewModel.uiState.value.selectedBird).isNull()
    }

    @Test
    fun remoteUpdate_KeepsSelectedBirdInSyncWithNewData() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(CollectionEvent.BirdSelected(aguia))

        onUpdate!!.invoke(listOf(aguia.copy(sightingsCount = 9, isFavorite = true), pardal))

        val selected = viewModel.uiState.value.selectedBird
        assertThat(selected?.sightingsCount).isEqualTo(9)
        assertThat(selected?.isFavorite).isTrue()
    }

    @Test
    fun remoteUpdate_SelectedBirdMissingFromNewList_ClearsSelection() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(CollectionEvent.BirdSelected(aguia))

        onUpdate!!.invoke(listOf(pardal))

        assertThat(viewModel.uiState.value.selectedBird).isNull()
    }

    @Test
    fun toggleFavorite_UpdatesListImmediatelyAndPersistsInRepository() = runTest {
        val viewModel = createViewModel(local = flowOf(listOf(aguia, pardal)))
        advanceUntilIdle()

        viewModel.onEvent(CollectionEvent.ToggleFavorite("2", currentFavoriteState = false))
        advanceUntilIdle()

        val list = viewModel.uiState.value.birdsList
        assertThat(list.first { it.id == "2" }.isFavorite).isTrue()
        assertThat(list.first { it.id == "1" }.isFavorite).isFalse()
        verify(repository).toggleFavorite("2", true)
    }

    @Test
    fun toggleFavorite_FromFavorite_RemovesFavorite() = runTest {
        val viewModel = createViewModel(local = flowOf(listOf(melro)))
        advanceUntilIdle()

        viewModel.onEvent(CollectionEvent.ToggleFavorite("3", currentFavoriteState = true))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.birdsList.first().isFavorite).isFalse()
        verify(repository).toggleFavorite("3", false)
    }

    @Test
    fun toggleFavorite_AlsoUpdatesSelectedBird() = runTest {
        val viewModel = createViewModel(local = flowOf(listOf(aguia, pardal)))
        advanceUntilIdle()
        viewModel.onEvent(CollectionEvent.BirdSelected(pardal))

        viewModel.onEvent(CollectionEvent.ToggleFavorite("2", false))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.selectedBird?.isFavorite).isTrue()
    }

    @Test
    fun toggleFavorite_OtherBirdSelected_DoesNotChangeSelection() = runTest {
        val viewModel = createViewModel(local = flowOf(listOf(aguia, pardal)))
        advanceUntilIdle()
        viewModel.onEvent(CollectionEvent.BirdSelected(aguia))

        viewModel.onEvent(CollectionEvent.ToggleFavorite("2", false))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.selectedBird?.isFavorite).isFalse()
    }

    @Test
    fun onCleared_RemovesFirestoreListener() {
        val viewModel = createViewModel()
        verify(registration, never()).remove()

        viewModel.callOnCleared()

        verify(registration).remove()
    }
}