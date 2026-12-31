package com.example.cmu_8230289_8230125_8230178.presentation.social.rankings

import com.example.cmu_8230289_8230125_8230178.data.repository.SocialRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class RankingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: SocialRepository

    private val bySpecies = listOf(User(uid = "1", name = "Ana", totalDiscovered = 20), User(uid = "2", name = "Rui", totalDiscovered = 5))
    private val byObservations = listOf(User(uid = "2", name = "Rui", totalObservations = 90), User(uid = "1", name = "Ana", totalObservations = 10))

    @Before
    fun setUp() = runTest {
        repository = mock()
        whenever(repository.getRankings("totalDiscovered")).thenReturn(bySpecies)
        whenever(repository.getRankings("totalObservations")).thenReturn(byObservations)
    }

    @Test
    fun init_LoadsRankingBySpeciesByDefault() = runTest {
        val viewModel = RankingsViewModel(repository)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.selectedCategory).isEqualTo(RankingCategory.SPECIES)
        assertThat(state.rankingUsers).isEqualTo(bySpecies)
        assertThat(state.isLoading).isFalse()
        verify(repository).getRankings("totalDiscovered")
    }

    @Test
    fun setCategory_TotalBirds_OrdersByTotalObservations() = runTest {
        val viewModel = RankingsViewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(RankingsEvent.SetCategory(RankingCategory.TOTAL_BIRDS))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.selectedCategory).isEqualTo(RankingCategory.TOTAL_BIRDS)
        assertThat(viewModel.uiState.value.rankingUsers).isEqualTo(byObservations)
        verify(repository).getRankings("totalObservations")
    }

    @Test
    fun setCategory_SameCategory_DoesNotReload() = runTest {
        val viewModel = RankingsViewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(RankingsEvent.SetCategory(RankingCategory.SPECIES))
        advanceUntilIdle()

        verify(repository, times(1)).getRankings(any())
    }

    @Test
    fun loadRankings_Event_ReloadsCurrentCategory() = runTest {
        val viewModel = RankingsViewModel(repository)
        advanceUntilIdle()

        viewModel.onEvent(RankingsEvent.LoadRankings)
        advanceUntilIdle()

        verify(repository, times(2)).getRankings("totalDiscovered")
    }

    @Test
    fun loadRankings_RepositoryFails_ShowsError() = runTest {
        whenever(repository.getRankings(any())).thenThrow(IllegalStateException("Sem ligação"))

        val viewModel = RankingsViewModel(repository)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sem ligação")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.rankingUsers).isEmpty()
    }

    @Test
    fun loadRankings_AfterFailure_ClearsErrorOnSuccess() = runTest {
        whenever(repository.getRankings(any()))
            .thenThrow(IllegalStateException("Sem ligação"))
            .thenReturn(bySpecies)

        val viewModel = RankingsViewModel(repository)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(RankingsEvent.LoadRankings)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorMessage).isNull()
        assertThat(viewModel.uiState.value.rankingUsers).isEqualTo(bySpecies)
    }
}