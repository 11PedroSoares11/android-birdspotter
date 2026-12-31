package com.example.cmu_8230289_8230125_8230178.presentation.auth

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.LoginScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.LoginViewModel
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.google.firebase.auth.AuthResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyBlocking
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.util.concurrent.atomic.AtomicInteger

class LoginScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IAuthRepository
    private val successCalls = AtomicInteger()
    private val registerCalls = AtomicInteger()
    private val forgotCalls = AtomicInteger()

    @Before
    fun setUp() {
        repository = mock()
    }

    private fun launchScreen() {
        val viewModel = composeTestRule.onUiThread { LoginViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                LoginScreen(
                    onLoginSuccess = { successCalls.incrementAndGet() },
                    onNavigateToRegister = { registerCalls.incrementAndGet() },
                    onNavigateToForgotPassword = { forgotCalls.incrementAndGet() },
                    viewModel = viewModel
                )
            }
        }
    }

    private fun fillCredentials(email: String = "ana@mail.com", password: String = "segredo") {
        composeTestRule.textField(str(R.string.login_email)).performTextInput(email)
        composeTestRule.textField(str(R.string.login_password)).performTextInput(password)
    }

    @Test
    fun loginScreen_ShowsTitleFieldsAndActions() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.login_title)).assertIsDisplayed()
        composeTestRule.textField(str(R.string.login_email)).assertIsDisplayed()
        composeTestRule.textField(str(R.string.login_password)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).assertIsDisplayed().assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.login_forgot_password)).assertHasClickAction()
        composeTestRule.onNodeWithText(str(R.string.login_no_account)).assertHasClickAction()
    }

    @Test
    fun clickEntrar_EmptyFields_ShowsValidationErrorWithoutCallingRepository() {
        launchScreen()

        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertIsDisplayed()
        verifyNoInteractions(repository)
    }

    @Test
    fun typingAfterValidationError_HidesTheError() {
        launchScreen()
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()
        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertIsDisplayed()

        composeTestRule.textField(str(R.string.login_email)).performTextInput("a")

        composeTestRule.onNodeWithText("Por favor, preenche todos os campos.").assertDoesNotExist()
    }

    @Test
    fun validCredentials_CallRepositoryAndNotifySuccess() {
        runBlocking { whenever(repository.login(any(), any())).thenReturn(mock<AuthResult>()) }
        launchScreen()

        fillCredentials()
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()
        composeTestRule.waitUntil(5_000) { successCalls.get() > 0 }

        verifyBlocking(repository) { login("ana@mail.com", "segredo") }
        assertEquals(1, successCalls.get())
    }

    @Test
    fun wrongCredentials_ShowRepositoryErrorMessageAndDoNotNavigate() {
        runBlocking {
            whenever(repository.login(any(), any())).thenThrow(IllegalStateException("Credenciais inválidas"))
        }
        launchScreen()

        fillCredentials(password = "errada")
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.waitUntilTextExists("Credenciais inválidas")
        composeTestRule.onNodeWithText("Credenciais inválidas").assertIsDisplayed()
        assertEquals(0, successCalls.get())
    }

    @Test
    fun whileLoggingIn_EntrarLabelIsReplacedByProgressIndicator() {
        val gate = CompletableDeferred<Unit>()
        runBlocking {
            whenever(repository.login(any(), any())).doSuspendableAnswer {
                gate.await()
                mock<AuthResult>()
            }
        }
        launchScreen()

        fillCredentials()
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.onNodeWithText(str(R.string.welcome_login)).assertDoesNotExist()

        gate.complete(Unit)
        composeTestRule.waitUntil(5_000) { successCalls.get() > 0 }
    }

    @Test
    fun clickForgotPassword_InvokesNavigationCallback() {
        launchScreen()
        composeTestRule.onNodeWithText(str(R.string.login_forgot_password)).performClick()
        assertEquals(1, forgotCalls.get())
    }

    @Test
    fun clickCreateAccount_InvokesNavigationCallback() {
        launchScreen()
        composeTestRule.onNodeWithText(str(R.string.login_no_account)).performClick()
        assertEquals(1, registerCalls.get())
    }
}
