package com.example.cmu_8230289_8230125_8230178.presentation.auth.login

import com.example.cmu_8230289_8230125_8230178.data.repository.AuthRepository
import com.example.cmu_8230289_8230125_8230178.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.AuthResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        repository = mock()
        viewModel = LoginViewModel(repository)
    }

    private fun fillForm(email: String, password: String) {
        viewModel.onEvent(LoginEvent.EmailChanged(email))
        viewModel.onEvent(LoginEvent.PasswordChanged(password))
    }

    @Test
    fun initialState_IsEmpty() {
        assertThat(viewModel.uiState.value).isEqualTo(LoginUiState())
    }

    @Test
    fun emailChanged_UpdatesEmail() {
        viewModel.onEvent(LoginEvent.EmailChanged("ana@mail.com"))
        assertThat(viewModel.uiState.value.email).isEqualTo("ana@mail.com")
    }

    @Test
    fun passwordChanged_UpdatesPassword() {
        viewModel.onEvent(LoginEvent.PasswordChanged("segredo"))
        assertThat(viewModel.uiState.value.password).isEqualTo("segredo")
    }

    @Test
    fun loginClicked_EmptyFields_ShowsErrorAndDoesNotCallRepository() {
        viewModel.onEvent(LoginEvent.LoginClicked)

        assertThat(viewModel.uiState.value.loginError).isEqualTo("Por favor, preenche todos os campos.")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        verifyNoInteractions(repository)
    }

    @Test
    fun loginClicked_BlankPasswordOnly_ShowsError() {
        fillForm("ana@mail.com", "")
        viewModel.onEvent(LoginEvent.LoginClicked)
        assertThat(viewModel.uiState.value.loginError).isNotNull()
        verifyNoInteractions(repository)
    }

    @Test
    fun loginClicked_WhitespaceOnlyEmail_IsTreatedAsBlank() {
        fillForm("   ", "segredo")
        viewModel.onEvent(LoginEvent.LoginClicked)
        assertThat(viewModel.uiState.value.loginError).isNotNull()
        verifyNoInteractions(repository)
    }

    @Test
    fun typingAfterError_ClearsError() {
        viewModel.onEvent(LoginEvent.LoginClicked)
        assertThat(viewModel.uiState.value.loginError).isNotNull()

        viewModel.onEvent(LoginEvent.EmailChanged("a"))
        assertThat(viewModel.uiState.value.loginError).isNull()

        viewModel.onEvent(LoginEvent.LoginClicked)
        viewModel.onEvent(LoginEvent.PasswordChanged("b"))
        assertThat(viewModel.uiState.value.loginError).isNull()
    }

    @Test
    fun loginClicked_ValidCredentials_ShowsLoadingThenSuccess() = runTest {
        whenever(repository.login(any(), any())).thenReturn(mock<AuthResult>())
        fillForm("ana@mail.com", "segredo")

        viewModel.onEvent(LoginEvent.LoginClicked)
        assertThat(viewModel.uiState.value.isLoading).isTrue()
        assertThat(viewModel.uiState.value.isLoginSuccess).isFalse()

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.isLoginSuccess).isTrue()
        assertThat(viewModel.uiState.value.loginError).isNull()
    }

    @Test
    fun loginClicked_EmailWithSpaces_IsTrimmedButPasswordIsNot() = runTest {
        whenever(repository.login(any(), any())).thenReturn(mock<AuthResult>())
        fillForm("  ana@mail.com  ", " segredo ")

        viewModel.onEvent(LoginEvent.LoginClicked)
        advanceUntilIdle()

        verify(repository).login("ana@mail.com", " segredo ")
    }

    @Test
    fun loginClicked_RepositoryThrows_ShowsExceptionMessage() = runTest {
        whenever(repository.login(any(), any())).thenThrow(IllegalStateException("Credenciais inválidas"))
        fillForm("ana@mail.com", "errada")

        viewModel.onEvent(LoginEvent.LoginClicked)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.loginError).isEqualTo("Credenciais inválidas")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.isLoginSuccess).isFalse()
    }

    @Test
    fun loginClicked_ExceptionWithoutMessage_ShowsDefaultError() = runTest {
        whenever(repository.login(any(), any())).thenThrow(IllegalStateException())
        fillForm("ana@mail.com", "errada")

        viewModel.onEvent(LoginEvent.LoginClicked)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.loginError).isEqualTo("Erro ao fazer login.")
    }

    @Test
    fun loginClicked_AfterFailure_RetryClearsPreviousError() = runTest {
        whenever(repository.login(any(), any()))
            .thenThrow(IllegalStateException("falhou"))
            .thenReturn(mock<AuthResult>())
        fillForm("ana@mail.com", "segredo")

        viewModel.onEvent(LoginEvent.LoginClicked)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.loginError).isEqualTo("falhou")

        viewModel.onEvent(LoginEvent.LoginClicked)
        assertThat(viewModel.uiState.value.loginError).isNull()
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.isLoginSuccess).isTrue()
    }

    @Test
    fun onLoginNavigationHandled_ResetsSuccessFlag() = runTest {
        whenever(repository.login(any(), any())).thenReturn(mock<AuthResult>())
        fillForm("ana@mail.com", "segredo")
        viewModel.onEvent(LoginEvent.LoginClicked)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.isLoginSuccess).isTrue()

        viewModel.onLoginNavigationHandled()

        assertThat(viewModel.uiState.value.isLoginSuccess).isFalse()
    }

    @Test
    fun loginClicked_InvalidForm_NeverReachesRepositoryEvenAfterRetries() = runTest {
        repeat(3) { viewModel.onEvent(LoginEvent.LoginClicked) }
        advanceUntilIdle()
        verify(repository, never()).login(any(), any())
    }
}