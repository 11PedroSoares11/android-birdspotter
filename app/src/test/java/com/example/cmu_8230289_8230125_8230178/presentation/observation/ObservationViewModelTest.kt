package com.example.cmu_8230289_8230125_8230178.presentation.observation

import com.example.cmu_8230289_8230125_8230178.data.repository.ObservationRepository
import com.example.cmu_8230289_8230125_8230178.data.repository.SpeciesRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.example.cmu_8230289_8230125_8230178.util.invokeCallback
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ObservationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var observationRepository: ObservationRepository
    private lateinit var speciesRepository: SpeciesRepository

    private val aguia = BirdSpeciesInfo(id = "1", name = "Águia-real", scientificName = "Aquila chrysaetos", type = "Rapina")
    private val pardal = BirdSpeciesInfo(id = "2", name = "Pardal", scientificName = "Passer domesticus", type = "Passeriforme")

    @Before
    fun setUp() {
        observationRepository = mock()
        speciesRepository = mock()
    }

    private val onSuccessIndex = 8
    private val onErrorIndex = 9

    private fun createViewModel(
        local: Flow<List<Observation>> = flowOf(emptyList()),
        knownSpecies: List<BirdSpeciesInfo>? = null,
        speciesFailure: Exception? = null
    ): ObservationViewModel {
        whenever(observationRepository.getLocalObservations()).thenReturn(local)

        doAnswer { invocation ->
            when {
                knownSpecies != null -> invocation.invokeCallback(0, knownSpecies)
                speciesFailure != null -> invocation.invokeCallback(1, speciesFailure)
            }
            null
        }.whenever(speciesRepository).getKnownSpecies(any(), any())

        return ObservationViewModel(observationRepository, speciesRepository)
    }

    private fun stubRegisterSightingAnswer(block: (org.mockito.invocation.InvocationOnMock) -> Unit) {
        doAnswer { invocation ->
            block(invocation)
            null
        }.whenever(observationRepository).registerSighting(
            any(), any(), any(), any(), any(), any(), anyOrNull(), anyOrNull(), any(), any()
        )
    }

    private fun registerEvent(
        name: String = "Pardal",
        scientific: String = "Passer domesticus",
        type: String = "Passeriforme",
        comments: String = "Muito ativo",
        onSuccess: () -> Unit = {}
    ) = ObservationEvent.RegisterSighting(
        speciesName = name,
        scientificName = scientific,
        birdType = type,
        comments = comments,
        latitude = 41.0,
        longitude = -8.0,
        imageUri = null,
        onSuccess = onSuccess
    )

    @Test
    fun init_ShowsLocalObservations() = runTest {
        val observations = listOf(Observation(id = "o1", speciesName = "Pardal"), Observation(id = "o2", speciesName = "Melro"))
        val viewModel = createViewModel(local = flowOf(observations))

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.observations).isEqualTo(observations)
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun init_SyncsPendingObservations() = runTest {
        createViewModel()

        advanceUntilIdle()

        verify(observationRepository).syncUnsyncedObservations()
    }

    @Test
    fun init_FetchesRecentObservationsFromRemote() {
        createViewModel()
        verify(observationRepository).fetchAndCacheRecentObservations(any(), any(), any())
    }

    @Test
    fun init_KnownSpeciesLoaded_AreExposedInState() {
        val viewModel = createViewModel(knownSpecies = listOf(aguia, pardal))
        assertThat(viewModel.uiState.value.knownSpeciesList).containsExactly(aguia, pardal).inOrder()
    }

    @Test
    fun init_KnownSpeciesFailure_LeavesEmptyList() {
        val viewModel = createViewModel(speciesFailure = RuntimeException("offline"))
        assertThat(viewModel.uiState.value.knownSpeciesList).isEmpty()
    }

    @Test
    fun setRegisterDialogVisible_OpensAndClosesDialog() {
        val viewModel = createViewModel()

        viewModel.onEvent(ObservationEvent.SetRegisterDialogVisible(true))
        assertThat(viewModel.uiState.value.showRegisterDialog).isTrue()

        viewModel.onEvent(ObservationEvent.SetRegisterDialogVisible(false))
        assertThat(viewModel.uiState.value.showRegisterDialog).isFalse()
    }

    @Test
    fun setRegisterDialogVisible_ClearsPreviousError() {
        val viewModel = createViewModel()
        viewModel.onEvent(registerEvent(name = ""))
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(ObservationEvent.SetRegisterDialogVisible(true))

        assertThat(viewModel.uiState.value.errorMessage).isNull()
    }

    @Test
    fun clearError_RemovesErrorMessage() {
        val viewModel = createViewModel()
        viewModel.onEvent(registerEvent(name = ""))

        viewModel.onEvent(ObservationEvent.ClearError)

        assertThat(viewModel.uiState.value.errorMessage).isNull()
    }

    @Test
    fun registerSighting_BlankName_ShowsErrorAndDoesNotCallRepository() {
        val viewModel = createViewModel()

        viewModel.onEvent(registerEvent(name = "   "))

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("O nome da espécie é obrigatório.")
        assertThat(viewModel.uiState.value.isSaving).isFalse()
        verify(observationRepository, never()).registerSighting(
            any(), any(), any(), any(), any(), any(), anyOrNull(), anyOrNull(), any(), any()
        )
    }

    @Test
    fun registerSighting_ValidData_SetsSavingAndCallsRepositoryWithAllFields() {
        val viewModel = createViewModel()

        viewModel.onEvent(registerEvent())

        assertThat(viewModel.uiState.value.isSaving).isTrue()
        assertThat(viewModel.uiState.value.errorMessage).isNull()
        verify(observationRepository).registerSighting(
            eq("Pardal"), eq("Passer domesticus"), eq("Passeriforme"), eq("Muito ativo"),
            eq(41.0), eq(-8.0), isNull(), isNull(), any(), any()
        )
    }

    @Test
    fun registerSighting_Success_ClosesDialogStopsSavingAndInvokesCallback() {
        val viewModel = createViewModel()
        stubRegisterSightingAnswer { it.invokeCallback(onSuccessIndex) }
        viewModel.onEvent(ObservationEvent.SetRegisterDialogVisible(true))
        var callbackCalled = false

        viewModel.onEvent(registerEvent(onSuccess = { callbackCalled = true }))

        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(viewModel.uiState.value.showRegisterDialog).isFalse()
        assertThat(callbackCalled).isTrue()
    }

    @Test
    fun registerSighting_Error_ShowsMessageKeepsDialogAndSkipsCallback() {
        val viewModel = createViewModel()
        stubRegisterSightingAnswer { it.invokeCallback(onErrorIndex, "Erro ao guardar no dispositivo") }
        viewModel.onEvent(ObservationEvent.SetRegisterDialogVisible(true))
        var callbackCalled = false

        viewModel.onEvent(registerEvent(onSuccess = { callbackCalled = true }))

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Erro ao guardar no dispositivo")
        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(viewModel.uiState.value.showRegisterDialog).isTrue()
        assertThat(callbackCalled).isFalse()
    }

    @Test
    fun registerSighting_NameMatchesKnownSpeciesIgnoringAccentsCaseAndSpaces_PassesMatch() {
        val viewModel = createViewModel(knownSpecies = listOf(aguia, pardal))
        val captor = argumentCaptor<BirdSpeciesInfo>()

        viewModel.onEvent(registerEvent(name = "  aguia-REAL "))

        verify(observationRepository).registerSighting(
            any(), any(), any(), any(), any(), any(), anyOrNull(), captor.capture(), any(), any()
        )
        assertThat(captor.firstValue.id).isEqualTo("1")
    }

    @Test
    fun registerSighting_NameMatchesScientificName_PassesMatch() {
        val viewModel = createViewModel(knownSpecies = listOf(aguia, pardal))
        val captor = argumentCaptor<BirdSpeciesInfo>()

        viewModel.onEvent(registerEvent(name = "PASSER DOMESTICUS"))

        verify(observationRepository).registerSighting(
            any(), any(), any(), any(), any(), any(), anyOrNull(), captor.capture(), any(), any()
        )
        assertThat(captor.firstValue.id).isEqualTo("2")
    }

    @Test
    fun registerSighting_UnknownSpecies_PassesNullMatch() {
        val viewModel = createViewModel(knownSpecies = listOf(aguia, pardal))

        viewModel.onEvent(registerEvent(name = "Ave Misteriosa"))

        verify(observationRepository).registerSighting(
            any(), any(), any(), any(), any(), any(), anyOrNull(), isNull(), any(), any()
        )
    }
}