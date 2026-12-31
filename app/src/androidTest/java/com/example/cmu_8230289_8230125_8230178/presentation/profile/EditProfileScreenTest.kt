package com.example.cmu_8230289_8230125_8230178.presentation.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.cmu_8230289_8230125_8230178.data.repository.IUserRepository
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.EditProfileScreen
import com.example.cmu_8230289_8230125_8230178.ui.theme.CMU_8230289_8230125_8230178Theme
import com.example.cmu_8230289_8230125_8230178.util.invokeCallback
import com.example.cmu_8230289_8230125_8230178.util.onUiThread
import com.example.cmu_8230289_8230125_8230178.util.textField
import com.example.cmu_8230289_8230125_8230178.util.waitUntilTextExists
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class EditProfileScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var repository: IUserRepository
    private var backClicks = 0

    private val profile = User(uid = "u1", name = "Ana", email = "ana@mail.com")

    @Before
    fun setUp() {
        repository = mock()
        backClicks = 0
        whenever(repository.getLocalUserProfileFlow(any())).thenReturn(flowOf(null))
        doAnswer { it.invokeCallback(0, profile); null }.whenever(repository).getUserProfile(any(), any())

        val viewModel = composeTestRule.onUiThread { ProfileViewModel(repository) }
        composeTestRule.setContent {
            CMU_8230289_8230125_8230178Theme {
                EditProfileScreen(onBackClick = { backClicks++ }, viewModel = viewModel)
            }
        }
    }

    private fun stubUpdateProfileSuccess() {
        doAnswer { it.invokeCallback(2); null }.whenever(repository).updateProfile(any(), anyOrNull(), any(), any())
    }

    private fun stubUpdatePasswordSuccess() {
        doAnswer { it.invokeCallback(1); null }.whenever(repository).updatePassword(any(), any(), any())
    }

    @Test
    fun editProfile_ShowsPrefilledFieldsAndSections() {
        composeTestRule.onNodeWithText("Editar Perfil").assertIsDisplayed()
        composeTestRule.textField("Nome").assertTextContains("Ana")
        composeTestRule.onNodeWithText("ana@mail.com").assertExists()
        composeTestRule.onNodeWithText("Segurança (Alterar Palavra-passe)").assertExists()
        composeTestRule.onNodeWithText("Guardar Alterações").assertExists()
    }

    @Test
    fun clearingName_DisablesSaveButton() {
        composeTestRule.textField("Nome").performTextClearance()

        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun withName_SaveButtonIsEnabled() {
        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().assertIsEnabled()
    }

    @Test
    fun differentPasswords_ShowMismatchMessageAndDoNotSave() {
        composeTestRule.textField("Nova Palavra-passe (Opcional)").performScrollTo().performTextInput("segredo123")
        composeTestRule.textField("Confirmar Nova Palavra-passe").performScrollTo().performTextInput("outra12345")

        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().performClick()

        composeTestRule.onNodeWithText("As palavras-passe não coincidem.").assertExists()
        verify(repository, never()).updateProfile(any(), anyOrNull(), any(), any())
    }

    @Test
    fun shortPassword_ShowsLengthMessageAndDoesNotSave() {
        composeTestRule.textField("Nova Palavra-passe (Opcional)").performScrollTo().performTextInput("123")
        composeTestRule.textField("Confirmar Nova Palavra-passe").performScrollTo().performTextInput("123")

        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().performClick()

        composeTestRule.onNodeWithText("A palavra-passe deve ter pelo menos 6 caracteres.").assertExists()
        verify(repository, never()).updateProfile(any(), anyOrNull(), any(), any())
    }

    @Test
    fun saveOnlyProfile_CallsRepositoryAndShowsSuccessMessage() {
        stubUpdateProfileSuccess()

        composeTestRule.textField("Nome").performTextClearance()
        composeTestRule.textField("Nome").performTextInput("Ana Nova")
        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().performClick()

        composeTestRule.waitUntilTextExists("Perfil atualizado com sucesso!")
        verify(repository, timeout(3_000)).updateProfile(eq("Ana Nova"), isNull(), any(), any())
        verify(repository, never()).updatePassword(any(), any(), any())
    }

    @Test
    fun saveProfileAndPassword_UpdatesBothAndShowsCombinedMessage() {
        stubUpdateProfileSuccess()
        stubUpdatePasswordSuccess()

        composeTestRule.textField("Nova Palavra-passe (Opcional)").performScrollTo().performTextInput("segredo123")
        composeTestRule.textField("Confirmar Nova Palavra-passe").performScrollTo().performTextInput("segredo123")
        composeTestRule.onNodeWithText("Guardar Alterações").performScrollTo().performClick()

        composeTestRule.waitUntilTextExists("Perfil e palavra-passe atualizados com sucesso!")
        verify(repository, timeout(3_000)).updatePassword(eq("segredo123"), any(), any())
    }

    @Test
    fun clickBack_InvokesCallback() {
        composeTestRule.onNodeWithText("← Voltar ao perfil").performClick()
        assertEquals(1, backClicks)
    }
}