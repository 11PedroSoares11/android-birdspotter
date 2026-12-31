package com.example.cmu_8230289_8230125_8230178.presentation.auth

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword.ForgotPasswordScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword.ForgotPasswordViewModel
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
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

class ForgotPasswordScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IAuthRepository
    private val backCalls = AtomicInteger()

    @Before
    fun setUp() {
        repository = mock()
        val viewModel = composeTestRule.onUiThread { ForgotPasswordViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                ForgotPasswordScreen(
                    onBackToLogin = { backCalls.incrementAndGet() },
                    viewModel = viewModel
                )
            }
        }
    }

    @Test
    fun forgotPasswordScreen_ShowsTitleInstructionsAndActions() {
        composeTestRule.onNodeWithText("Recuperar Palavra-passe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Introduz o teu email para receberes um link de recuperação.").assertIsDisplayed()
        composeTestRule.textField("Email").assertIsDisplayed()
        composeTestRule.onNodeWithText("Enviar Email").assertIsDisplayed().assertHasClickAction()
        composeTestRule.onNodeWithText("Voltar ao Login").assertHasClickAction()
    }

    @Test
    fun clickEnviar_BlankEmail_ShowsMessageWithoutCallingRepository() {
        composeTestRule.onNodeWithText("Enviar Email").performClick()

        composeTestRule.onNodeWithText("Por favor, introduz o teu email.").assertIsDisplayed()
        verifyNoInteractions(repository)
    }

    @Test
    fun clickEnviar_ValidEmail_ShowsSuccessMessage() {
        runBlocking { whenever(repository.sendPasswordResetEmail(any())).thenReturn(Unit) }

        composeTestRule.textField("Email").performTextInput("ana@mail.com")
        composeTestRule.onNodeWithText("Enviar Email").performClick()
        composeTestRule.waitUntilTextExists("Email de recuperação enviado com sucesso!")

        verifyBlocking(repository) { sendPasswordResetEmail("ana@mail.com") }
    }

    @Test
    fun clickEnviar_RepositoryError_ShowsErrorMessage() {
        runBlocking {
            whenever(repository.sendPasswordResetEmail(any())).thenThrow(IllegalStateException("Utilizador não existe"))
        }

        composeTestRule.textField("Email").performTextInput("x@mail.com")
        composeTestRule.onNodeWithText("Enviar Email").performClick()
        composeTestRule.waitUntilTextExists("Utilizador não existe")

        composeTestRule.onNodeWithText("Utilizador não existe").assertIsDisplayed()
    }

    @Test
    fun clickVoltarAoLogin_InvokesCallback() {
        composeTestRule.waitUntil(5_000) {
            runCatching {
                composeTestRule.onNodeWithText("Voltar ao Login").assertExists()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithText("Voltar ao Login").performClick()
        assertEquals(1, backCalls.get())
    }
}