package com.example.cmu_8230289_8230125_8230178.presentation.auth.register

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
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: RegisterViewModel

    @Before
    fun setUp() {
        repository = mock()
        viewModel = RegisterViewModel(repository)
    }

    private fun fillForm(name: String = "Ana Silva", email: String = "ana@mail.com", password: String = "segredo") {
        viewModel.onEvent(RegisterEvent.NameChanged(name))
        viewModel.onEvent(RegisterEvent.EmailChanged(email))
        viewModel.onEvent(RegisterEvent.PasswordChanged(password))
    }

    @Test
    fun initialState_IsEmpty() {
        assertThat(viewModel.uiState.value).isEqualTo(RegisterUiState())
    }

    @Test
    fun fieldEvents_UpdateTheirOwnField() {
        viewModel.onEvent(RegisterEvent.NameChanged("Ana"))
        viewModel.onEvent(RegisterEvent.EmailChanged("a@b.pt"))
        viewModel.onEvent(RegisterEvent.PasswordChanged("123456"))

        val state = viewModel.uiState.value
        assertThat(state.name).isEqualTo("Ana")
        assertThat(state.email).isEqualTo("a@b.pt")
        assertThat(state.password).isEqualTo("123456")
    }

    @Test
    fun registerClicked_AllFieldsEmpty_ShowsError() {
        viewModel.onEvent(RegisterEvent.RegisterClicked)

        assertThat(viewModel.uiState.value.registerError).isEqualTo("Por favor, preenche todos os campos.")
        verifyNoInteractions(repository)
    }

    @Test
    fun registerClicked_MissingName_ShowsError() {
        fillForm(name = "")
        viewModel.onEvent(RegisterEvent.RegisterClicked)
        assertThat(viewModel.uiState.value.registerError).isNotNull()
        verifyNoInteractions(repository)
    }

    @Test
    fun registerClicked_MissingEmail_ShowsError() {
        fillForm(email = "  ")
        viewModel.onEvent(RegisterEvent.RegisterClicked)
        assertThat(viewModel.uiState.value.registerError).isNotNull()
        verifyNoInteractions(repository)
    }

    @Test
    fun registerClicked_MissingPassword_ShowsError() {
        fillForm(password = "")
        viewModel.onEvent(RegisterEvent.RegisterClicked)
        assertThat(viewModel.uiState.value.registerError).isNotNull()
        verifyNoInteractions(repository)
    }

    @Test
    fun typingAfterError_ClearsError() {
        viewModel.onEvent(RegisterEvent.RegisterClicked)
        assertThat(viewModel.uiState.value.registerError).isNotNull()

        viewModel.onEvent(RegisterEvent.NameChanged("A"))
        assertThat(viewModel.uiState.value.registerError).isNull()
    }

    @Test
    fun registerClicked_ValidData_ShowsLoadingThenSuccess() = runTest {
        whenever(repository.register(any(), any(), any())).thenReturn(mock<AuthResult>())
        fillForm()

        viewModel.onEvent(RegisterEvent.RegisterClicked)
        assertThat(viewModel.uiState.value.isLoading).isTrue()

        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.isRegisterSuccess).isTrue()
        assertThat(viewModel.uiState.value.registerError).isNull()
    }

    @Test
    fun registerClicked_TrimsEmailOnly() = runTest {
        whenever(repository.register(any(), any(), any())).thenReturn(mock<AuthResult>())
        fillForm(name = "  Ana  ", email = "  ana@mail.com ", password = "segredo")

        viewModel.onEvent(RegisterEvent.RegisterClicked)
        advanceUntilIdle()

        verify(repository).register("  Ana  ", "ana@mail.com", "segredo")
    }

    @Test
    fun registerClicked_RepositoryThrows_ShowsExceptionMessage() = runTest {
        whenever(repository.register(any(), any(), any())).thenThrow(IllegalStateException("Email já registado"))
        fillForm()

        viewModel.onEvent(RegisterEvent.RegisterClicked)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.registerError).isEqualTo("Email já registado")
        assertThat(viewModel.uiState.value.isRegisterSuccess).isFalse()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun registerClicked_ExceptionWithoutMessage_ShowsDefaultError() = runTest {
        whenever(repository.register(any(), any(), any())).thenThrow(IllegalStateException())
        fillForm()

        viewModel.onEvent(RegisterEvent.RegisterClicked)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.registerError).isEqualTo("Erro desconhecido no registo.")
    }

    @Test
    fun onRegisterNavigationHandled_ResetsSuccessFlag() = runTest {
        whenever(repository.register(any(), any(), any())).thenReturn(mock<AuthResult>())
        fillForm()
        viewModel.onEvent(RegisterEvent.RegisterClicked)
        advanceUntilIdle()

        viewModel.onRegisterNavigationHandled()

        assertThat(viewModel.uiState.value.isRegisterSuccess).isFalse()
    }
}