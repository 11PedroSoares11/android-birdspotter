package com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword

import com.example.cmu_8230289_8230125_8230178.data.repository.AuthRepository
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
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: ForgotPasswordViewModel

    @Before
    fun setUp() {
        repository = mock()
        viewModel = ForgotPasswordViewModel(repository)
    }

    @Test
    fun initialState_IsEmpty() {
        assertThat(viewModel.uiState.value).isEqualTo(ForgotPasswordUiState())
    }

    @Test
    fun emailChanged_UpdatesEmail() {
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("ana@mail.com"))
        assertThat(viewModel.uiState.value.email).isEqualTo("ana@mail.com")
    }

    @Test
    fun sendClicked_BlankEmail_ShowsMessageAndDoesNotCallRepository() {
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("   "))
        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)

        val state = viewModel.uiState.value
        assertThat(state.message).isEqualTo("Por favor, introduz o teu email.")
        assertThat(state.isSuccess).isFalse()
        assertThat(state.isLoading).isFalse()
        verifyNoInteractions(repository)
    }

    @Test
    fun sendClicked_ValidEmail_ShowsLoadingThenSuccessMessage() = runTest {
        whenever(repository.sendPasswordResetEmail(any())).thenReturn(Unit)
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("ana@mail.com"))

        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)
        assertThat(viewModel.uiState.value.isLoading).isTrue()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.isSuccess).isTrue()
        assertThat(state.message).isEqualTo("Email de recuperação enviado com sucesso!")
    }

    @Test
    fun sendClicked_EmailIsTrimmedBeforeCallingRepository() = runTest {
        whenever(repository.sendPasswordResetEmail(any())).thenReturn(Unit)
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("  ana@mail.com "))

        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)
        advanceUntilIdle()

        verify(repository).sendPasswordResetEmail("ana@mail.com")
    }

    @Test
    fun sendClicked_RepositoryThrows_ShowsErrorMessage() = runTest {
        whenever(repository.sendPasswordResetEmail(any())).thenThrow(IllegalStateException("Utilizador não existe"))
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("x@mail.com"))

        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.message).isEqualTo("Utilizador não existe")
        assertThat(state.isSuccess).isFalse()
        assertThat(state.isLoading).isFalse()
    }

    @Test
    fun sendClicked_ExceptionWithoutMessage_ShowsDefaultMessage() = runTest {
        whenever(repository.sendPasswordResetEmail(any())).thenThrow(IllegalStateException())
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("x@mail.com"))

        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.message).isEqualTo("Erro ao enviar email de recuperação.")
    }

    @Test
    fun emailChangedAfterSuccess_ClearsMessage_ButKeepsSuccessFlag() = runTest {
        whenever(repository.sendPasswordResetEmail(any())).thenReturn(Unit)
        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("ana@mail.com"))
        viewModel.onEvent(ForgotPasswordEvent.SendPasswordResetClicked)
        advanceUntilIdle()

        viewModel.onEvent(ForgotPasswordEvent.EmailChanged("outro@mail.com"))

        // Comportamento atual: só a mensagem é limpa; isSuccess mantém-se true.
        assertThat(viewModel.uiState.value.message).isNull()
        assertThat(viewModel.uiState.value.isSuccess).isTrue()
    }
}