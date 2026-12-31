package com.example.cmu_8230289_8230125_8230178.presentation.auth

import com.example.cmu_8230289_8230125_8230178.util.str
import com.example.cmu_8230289_8230125_8230178.R
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.IAuthRepository
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.LoginScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.LoginViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword.ForgotPasswordScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.login.forgotPassword.ForgotPasswordViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.auth.register.RegisterScreen
import com.example.cmu_8230289_8230125_8230178.presentation.auth.register.RegisterViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.auth.welcomeScreen.WelcomeScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import com.google.firebase.auth.AuthResult
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class AuthNavigationFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private enum class Destination { WELCOME, LOGIN, REGISTER, FORGOT, HOME }

    private lateinit var repository: IAuthRepository

    @Before
    fun setUp() {
        repository = mock()
        runBlocking {
            whenever(repository.login(any(), any())).thenReturn(mock<AuthResult>())
            whenever(repository.register(any(), any(), any())).thenReturn(mock<AuthResult>())
        }
        val loginVm = composeTestRule.onUiThread { LoginViewModel(repository) }
        val registerVm = composeTestRule.onUiThread { RegisterViewModel(repository) }
        val forgotVm = composeTestRule.onUiThread { ForgotPasswordViewModel(repository) }

        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                AuthFlowHost(loginVm, registerVm, forgotVm)
            }
        }
    }

    @Composable
    private fun AuthFlowHost(
        loginVm: LoginViewModel,
        registerVm: RegisterViewModel,
        forgotVm: ForgotPasswordViewModel
    ) {
        var current by remember { mutableStateOf(Destination.WELCOME) }
        when (current) {
            Destination.WELCOME -> WelcomeScreen(
                onNavigateToLogin = { current = Destination.LOGIN },
                onNavigateToRegister = { current = Destination.REGISTER }
            )
            Destination.LOGIN -> LoginScreen(
                onLoginSuccess = { current = Destination.HOME },
                onNavigateToRegister = { current = Destination.REGISTER },
                onNavigateToForgotPassword = { current = Destination.FORGOT },
                viewModel = loginVm
            )
            Destination.REGISTER -> RegisterScreen(
                onRegisterSuccess = { current = Destination.LOGIN },
                onBackToLogin = { current = Destination.LOGIN },
                viewModel = registerVm
            )
            Destination.FORGOT -> ForgotPasswordScreen(
                onBackToLogin = { current = Destination.LOGIN },
                viewModel = forgotVm
            )
            Destination.HOME -> Text("HOME_REACHED")
        }
    }

    @Test
    fun startsOnWelcomeScreen() {
        composeTestRule.onNodeWithText(str(R.string.welcome_subtitle)).assertIsDisplayed()
    }

    @Test
    fun welcome_ToLogin() {
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()
        composeTestRule.onNodeWithText(str(R.string.login_title)).assertIsDisplayed()
    }

    @Test
    fun welcome_ToRegister_AndBackToLogin() {
        composeTestRule.onNodeWithText(str(R.string.welcome_register)).performClick()
        composeTestRule.onNodeWithText("Criar Conta").assertIsDisplayed()

        composeTestRule.onNodeWithText("Já tens conta? Fazer login").performClick()
        composeTestRule.onNodeWithText(str(R.string.login_title)).assertIsDisplayed()
    }

    @Test
    fun login_ToForgotPassword_AndBack() {
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.onNodeWithText(str(R.string.login_forgot_password)).performClick()
        composeTestRule.onNodeWithText("Recuperar Palavra-passe").assertIsDisplayed()

        composeTestRule.onNodeWithText("Voltar ao Login").performClick()
        composeTestRule.onNodeWithText(str(R.string.login_title)).assertIsDisplayed()
    }

    @Test
    fun login_ToRegister() {
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.onNodeWithText(str(R.string.login_no_account)).performClick()

        composeTestRule.onNodeWithText("Criar Conta").assertIsDisplayed()
    }

    @Test
    fun successfulRegistration_ReturnsToLogin() {
        composeTestRule.onNodeWithText(str(R.string.welcome_register)).performClick()

        composeTestRule.textField("Nome completo").performTextInput("Ana Silva")
        composeTestRule.textField("Email").performTextInput("ana@mail.com")
        composeTestRule.textField("Palavra-passe").performTextInput("segredo")
        composeTestRule.onNodeWithText("Registar").performClick()

        composeTestRule.waitUntilTextExists(str(R.string.login_title))
    }

    @Test
    fun fullFlow_WelcomeLoginToHome() {
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.textField(str(R.string.login_email)).performTextInput("ana@mail.com")
        composeTestRule.textField(str(R.string.login_password)).performTextInput("segredo")
        composeTestRule.onNodeWithText(str(R.string.welcome_login)).performClick()

        composeTestRule.waitUntilTextExists("HOME_REACHED")
        composeTestRule.onNodeWithText("HOME_REACHED").assertIsDisplayed()
    }
}
