package com.example.cmu_8230289_8230125_8230178.presentation.auth

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import com.example.cmu_8230289_8230125_8230178.presentation.auth.register.RegisterScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.register.RegisterViewModel
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.google.firebase.auth.AuthResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.util.concurrent.atomic.AtomicInteger

class RegisterScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IAuthRepository
    private val successCalls = AtomicInteger()
    private val backCalls = AtomicInteger()

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen() {
        val viewModel = composeTestRule.onUiThread { RegisterViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                RegisterScreen(
                    onRegisterSuccess = { successCalls.incrementAndGet() },
                    onBackToLogin = { backCalls.incrementAndGet() },
                    viewModel = viewModel
                )
            }
        }
    }

    private fun fillForm(name: String = "Ana Silva", email: String = "ana@mail.com", password: String = "segredo") {
        if (name.isNotEmpty()) composeTestRule.textField("Nome completo").performTextInput(name)
        if (email.isNotEmpty()) composeTestRule.textField("Email").performTextInput(email)
        if (password.isNotEmpty()) composeTestRule.textField("Palavra-passe").performTextInput(password)
    }

    @Test
    fun registerScreen_ShowsTitleFieldsAndActions() {
        launchScreen()

        composeTestRule.onNodeWithText("Criar Conta").assertIsDisplayed()
        composeTestRule.textField("Nome completo").assertIsDisplayed()
        composeTestRule.textField("Email").assertIsDisplayed()
        composeTestRule.textField("Palavra-passe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Registar").assertIsDisplayed().assertHasClickAction()
        composeTestRule.onNodeWithText("Já tens conta? Fazer login").assertHasClickAction()
    }

    @Test
    fun clickRegistar_EmptyForm_ShowsValidationError() {
        launchScreen()

        composeTestRule.onNodeWithText("Registar").performClick()

        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertIsDisplayed()
        verifyNoInteractions(repository)
    }

    @Test
    fun clickRegistar_MissingName_ShowsValidationError() {
        launchScreen()
        fillForm(name = "")

        composeTestRule.onNodeWithText("Registar").performClick()

        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertIsDisplayed()
        verifyNoInteractions(repository)
    }

    @Test
    fun typingAfterError_HidesTheError() {
        launchScreen()
        composeTestRule.onNodeWithText("Registar").performClick()

        composeTestRule.textField("Nome completo").performTextInput("A")

        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertDoesNotExist()
    }

    @Test
    fun validForm_CallsRepositoryAndNotifiesSuccess() {
        runBlocking { whenever(repository.register(any(), any(), any())).thenReturn(mock<AuthResult>()) }
        launchScreen()

        fillForm()
        composeTestRule.onNodeWithText("Registar").performClick()
        composeTestRule.waitUntil(5_000) { successCalls.get() > 0 }

        verifyBlocking(repository) { register("Ana Silva", "ana@mail.com", "segredo") }
    }

    @Test
    fun repositoryError_IsShownAndDoesNotNavigate() {
        runBlocking {
            whenever(repository.register(any(), any(), any())).thenThrow(IllegalStateException("Email já registado"))
        }
        launchScreen()

        fillForm()
        composeTestRule.onNodeWithText("Registar").performClick()
        composeTestRule.waitUntilTextExists("Email já registado")

        composeTestRule.onNodeWithText("Email já registado").assertIsDisplayed()
        assertEquals(0, successCalls.get())
    }

    @Test
    fun clickAlreadyHaveAccount_InvokesBackCallback() {
        launchScreen()
        composeTestRule.onNodeWithText("Já tens conta? Fazer login").performClick()
        assertEquals(1, backCalls.get())
    }
}