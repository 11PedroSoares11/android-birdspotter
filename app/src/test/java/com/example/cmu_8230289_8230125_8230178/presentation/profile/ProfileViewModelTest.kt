package com.example.cmu_8230289_8230125_8230178.presentation.profile

import com.example.cmu_8230289_8230125_8230178.data.repository.UserRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.ProfileSighting
import com.example.cmu_8230289_8230125_8230178.util.FirebaseStaticMockRule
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
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val firebase = FirebaseStaticMockRule()

    private lateinit var repository: UserRepository

    @Before
    fun setUp() {
        repository = mock()
    }

    /**
     * Assinaturas do UserRepository usadas aqui (índice dos callbacks):
     *  getUserProfile(onSuccess[0], onFailure[1])
     *  getMySightings(onSuccess[0], onFailure[1])
     *  updateProfile(newName, newPhotoUrl, onSuccess[2], onError[3])
     *  updatePassword(newPass, onSuccess[1], onError[2])
     */
    private fun createViewModel(
        signedInUid: String? = null,
        localProfile: Flow<User?> = flowOf(null),
        profile: User? = null,
        profileFailure: Exception? = null,
        sightings: List<ProfileSighting>? = null,
        sightingsFailure: Exception? = null
    ): ProfileViewModel {
        if (signedInUid != null) firebase.signIn(signedInUid) else firebase.signOut()

        whenever(repository.getLocalUserProfileFlow(any())).thenReturn(localProfile)

        doAnswer { invocation ->
            when {
                profile != null -> invocation.invokeCallback(0, profile)
                profileFailure != null -> invocation.invokeCallback(1, profileFailure)
            }
            null
        }.whenever(repository).getUserProfile(any(), any())

        doAnswer { invocation ->
            when {
                sightings != null -> invocation.invokeCallback(0, sightings)
                sightingsFailure != null -> invocation.invokeCallback(1, sightingsFailure)
            }
            null
        }.whenever(repository).getMySightings(any(), any())

        return ProfileViewModel(repository)
    }

    @Test
    fun init_StartsLoadingUntilProfileArrives() {
        val viewModel = createViewModel()
        assertThat(viewModel.uiState.value.isLoading).isTrue()
    }

    @Test
    fun init_ProfileLoaded_ShowsProfileAndStopsLoading() {
        val user = User(uid = "u1", name = "Ana", email = "ana@mail.com")
        val viewModel = createViewModel(profile = user)

        assertThat(viewModel.uiState.value.userProfile).isEqualTo(user)
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun init_ProfileFailure_ShowsExceptionMessage() {
        val viewModel = createViewModel(profileFailure = RuntimeException("Sessão não encontrada."))

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sessão não encontrada.")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun init_ProfileFailureWithoutMessage_ShowsDefaultMessage() {
        val viewModel = createViewModel(profileFailure = RuntimeException())
        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Erro ao carregar perfil.")
    }

    @Test
    fun init_SightingsLoaded_AreExposed() {
        val sightings = listOf(ProfileSighting("s1", "Pardal", 41.0, -8.0, null))
        val viewModel = createViewModel(sightings = sightings)

        assertThat(viewModel.uiState.value.userSightings).isEqualTo(sightings)
    }

    @Test
    fun init_SightingsFailureWithoutMessage_ShowsDefaultMessage() {
        val viewModel = createViewModel(sightingsFailure = RuntimeException())
        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Erro ao carregar avistamentos do mapa.")
    }

    @Test
    fun loadProfileEvent_RequestsProfileAgain() {
        val viewModel = createViewModel()
        viewModel.onEvent(ProfileEvent.LoadProfile)
        verify(repository, org.mockito.kotlin.times(2)).getUserProfile(any(), any())
    }

    @Test
    fun clearError_RemovesErrorMessage() {
        val viewModel = createViewModel(profileFailure = RuntimeException("erro"))
        assertThat(viewModel.uiState.value.errorMessage).isNotNull()

        viewModel.onEvent(ProfileEvent.ClearError)

        assertThat(viewModel.uiState.value.errorMessage).isNull()
    }

    @Test
    fun localProfileFlow_SignedInUser_UpdatesProfile() = runTest {
        val local = User(uid = "u1", name = "Ana (cache)")
        val viewModel = createViewModel(signedInUid = "u1", localProfile = flowOf(local))

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.userProfile.name).isEqualTo("Ana (cache)")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun localProfileFlow_NullEmission_IsIgnored() = runTest {
        val viewModel = createViewModel(signedInUid = "u1", localProfile = flowOf(null))

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.userProfile).isEqualTo(User())
    }

    @Test
    fun localProfileFlow_NoSignedInUser_IsNeverObserved() = runTest {
        createViewModel(signedInUid = null)

        advanceUntilIdle()

        verify(repository, never()).getLocalUserProfileFlow(any())
    }

    @Test
    fun updateProfile_BlankName_IsIgnored() {
        val viewModel = createViewModel()
        var called = false

        viewModel.onEvent(ProfileEvent.UpdateProfile("   ", null) { called = true })

        verify(repository, never()).updateProfile(any(), anyOrNull(), any(), any())
        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(called).isFalse()
    }

    @Test
    fun updateProfile_ValidName_SetsSavingWhileWaiting() {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.UpdateProfile("Ana Nova", "http://foto") {})

        assertThat(viewModel.uiState.value.isSaving).isTrue()
        verify(repository).updateProfile(eq("Ana Nova"), eq("http://foto"), any(), any())
    }

    @Test
    fun updateProfile_Success_UpdatesLocalStateWithTrimmedNameAndInvokesCallback() {
        val viewModel = createViewModel(profile = User(uid = "u1", name = "Ana", email = "ana@mail.com"))
        doAnswer { it.invokeCallback(2); null }
            .whenever(repository).updateProfile(any(), anyOrNull(), any(), any())
        var called = false

        viewModel.onEvent(ProfileEvent.UpdateProfile("  Ana Nova  ", "http://foto") { called = true })

        val state = viewModel.uiState.value
        assertThat(state.isSaving).isFalse()
        assertThat(state.userProfile.name).isEqualTo("Ana Nova")
        assertThat(state.userProfile.photoUrl).isEqualTo("http://foto")
        assertThat(state.userProfile.email).isEqualTo("ana@mail.com")
        assertThat(called).isTrue()
    }

    @Test
    fun updateProfile_NullPhoto_ClearsPhotoUrl() {
        val viewModel = createViewModel(profile = User(uid = "u1", name = "Ana", photoUrl = "http://antiga"))
        doAnswer { it.invokeCallback(2); null }
            .whenever(repository).updateProfile(any(), isNull(), any(), any())

        viewModel.onEvent(ProfileEvent.UpdateProfile("Ana", null) {})

        assertThat(viewModel.uiState.value.userProfile.photoUrl).isNull()
    }

    @Test
    fun updateProfile_Error_ShowsMessageAndSkipsCallback() {
        val viewModel = createViewModel()
        doAnswer { it.invokeCallback(3, "Sessão inválida."); null }
            .whenever(repository).updateProfile(any(), anyOrNull(), any(), any())
        var called = false

        viewModel.onEvent(ProfileEvent.UpdateProfile("Ana", null) { called = true })

        assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Sessão inválida.")
        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(called).isFalse()
    }

    @Test
    fun updatePassword_ShorterThanSixCharacters_IsIgnored() {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.UpdatePassword("12345") {})

        verify(repository, never()).updatePassword(any(), any(), any())
        assertThat(viewModel.uiState.value.isSaving).isFalse()
    }

    @Test
    fun updatePassword_ExactlySixCharacters_IsAccepted() {
        val viewModel = createViewModel()

        viewModel.onEvent(ProfileEvent.UpdatePassword("123456") {})

        verify(repository).updatePassword(eq("123456"), any(), any())
        assertThat(viewModel.uiState.value.isSaving).isTrue()
    }

    @Test
    fun updatePassword_Success_StopsSavingAndInvokesCallback() {
        val viewModel = createViewModel()
        doAnswer { it.invokeCallback(1); null }.whenever(repository).updatePassword(any(), any(), any())
        var called = false

        viewModel.onEvent(ProfileEvent.UpdatePassword("segredo123") { called = true })

        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(called).isTrue()
    }

    @Test
    fun updatePassword_Error_ShowsMessage() {
        val viewModel = createViewModel()
        doAnswer { it.invokeCallback(2, "Erro ao atualizar palavra-passe: requer novo login"); null }
            .whenever(repository).updatePassword(any(), any(), any())
        var called = false

        viewModel.onEvent(ProfileEvent.UpdatePassword("segredo123") { called = true })

        assertThat(viewModel.uiState.value.errorMessage).contains("requer novo login")
        assertThat(viewModel.uiState.value.isSaving).isFalse()
        assertThat(called).isFalse()
    }
}