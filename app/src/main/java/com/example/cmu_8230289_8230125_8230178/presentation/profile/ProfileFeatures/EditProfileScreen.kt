package com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileEvent
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileViewModel

@Composable
fun EditProfileScreen(
    onBackClick: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var name by remember { mutableStateOf(uiState.userProfile.name) }
    var photoUrl by remember { mutableStateOf(uiState.userProfile.photoUrl ?: "") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.userProfile) {
        name = uiState.userProfile.name
        photoUrl = uiState.userProfile.photoUrl ?: ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("← Voltar ao perfil")
        }

        Text(
            text = "Editar Perfil",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; statusMessage = null },
                label = { Text("Nome") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            )

            OutlinedTextField(
                value = uiState.userProfile.email,
                onValueChange = {},
                label = { Text("Email") },
                singleLine = true,
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = photoUrl,
                onValueChange = { photoUrl = it; statusMessage = null },
                label = { Text("URL da Fotografia de Perfil (Opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Segurança (Alterar Palavra-passe)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it; statusMessage = null },
                label = { Text("Nova Palavra-passe (Opcional)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; statusMessage = null },
                label = { Text("Confirmar Nova Palavra-passe") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    statusMessage = null
                    isError = false

                    if (newPassword.isNotBlank()) {
                        if (newPassword != confirmPassword) {
                            isError = true
                            statusMessage = "As palavras-passe não coincidem."
                            return@Button
                        }
                        if (newPassword.length < 6) {
                            isError = true
                            statusMessage = "A palavra-passe deve ter pelo menos 6 caracteres."
                            return@Button
                        }
                    }

                    viewModel.onEvent(
                        ProfileEvent.UpdateProfile(
                            newName = name,
                            newPhotoUrl = photoUrl.ifBlank { null },
                            onSuccess = {
                                if (newPassword.isNotBlank()) {
                                    viewModel.onEvent(
                                        ProfileEvent.UpdatePassword(
                                            newPass = newPassword,
                                            onSuccess = {
                                                statusMessage = "Perfil e palavra-passe atualizados com sucesso!"
                                                newPassword = ""
                                                confirmPassword = ""
                                            }
                                        )
                                    )
                                } else {
                                    statusMessage = "Perfil atualizado com sucesso!"
                                }
                            }
                        )
                    )
                },
                enabled = !uiState.isSaving && name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Guardar Alterações")
                }
            }

            statusMessage?.let { message ->
                Text(
                    text = message,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}