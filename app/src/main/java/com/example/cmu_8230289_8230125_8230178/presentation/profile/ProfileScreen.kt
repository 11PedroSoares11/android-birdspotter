package com.example.cmu_8230289_8230125_8230178.presentation.profile

import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.SelectLanguage
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures.SelectTheme
import com.example.cmu_8230289_8230125_8230178.ui.adaptive.isTabletDevice
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onEditProfileClick: () -> Unit,
    onMySightingsMapClick: () -> Unit,
    onStatisticsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPrefs = remember { UserPreferences(context) }
    val isDarkTheme by userPrefs.isDarkThemeFlow.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        viewModel.onEvent(ProfileEvent.LoadProfile)
    }

    ProfileContent(
        uiState = uiState,
        isDarkTheme = isDarkTheme,
        onEditProfileClick = onEditProfileClick,
        onMySightingsMapClick = onMySightingsMapClick,
        onStatisticsClick = onStatisticsClick,
        onLogoutClick = onLogoutClick,
        onChangeLanguage = { langCode ->
            val appLocales = LocaleListCompat.forLanguageTags(langCode)
            AppCompatDelegate.setApplicationLocales(appLocales)

            scope.launch {
                userPrefs.saveLanguage(langCode)
            }

            viewModel.onEvent(ProfileEvent.ChangeLanguage(langCode))
        },
        onChangeTheme = { dark ->
            scope.launch {
                userPrefs.saveDarkTheme(dark)
            }
        },
        onDeleteAccountClick = {
            viewModel.onEvent(
                ProfileEvent.DeleteAccount(
                    onSuccess = onLogoutClick
                )
            )
        }
    )
}

@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    isDarkTheme: Boolean = false,
    onEditProfileClick: () -> Unit,
    onMySightingsMapClick: () -> Unit,
    onStatisticsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onChangeLanguage: (String) -> Unit = {},
    onChangeTheme: (Boolean) -> Unit = {},
    onDeleteAccountClick: () -> Unit = {}
) {
    val userProfile = uiState.userProfile
    val isTablet = isTabletDevice()

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var showLanguageDialog by remember {
        mutableStateOf(false)
    }

    var showThemeDialog by remember {
        mutableStateOf(false)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val useTwoColumns = isTablet && maxWidth >= 700.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1100.dp)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isTablet) 32.dp else 20.dp,
                        vertical = if (isTablet) 28.dp else 20.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                ProfileHeader(
                    uiState = uiState,
                    isTablet = isTablet
                )

                if (useTwoColumns) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            ProfileSectionCard(
                                title = "A minha conta",
                                subtitle = "Gere a tua informação e atividade."
                            ) {
                                ProfileActionRow(
                                    title = stringResource(R.string.profile_edit),
                                    description = "Atualiza os teus dados pessoais.",
                                    icon = Icons.Default.Edit,
                                    onClick = onEditProfileClick
                                )

                                ProfileActionRow(
                                    title = stringResource(R.string.profile_map),
                                    description = "Consulta os teus locais de avistamento.",
                                    icon = Icons.Default.Map,
                                    onClick = onMySightingsMapClick
                                )

                                ProfileActionRow(
                                    title = stringResource(R.string.profile_stats),
                                    description = "Acompanha a tua atividade na aplicação.",
                                    icon = Icons.Default.BarChart,
                                    onClick = onStatisticsClick
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            ProfileSectionCard(
                                title = "Preferências",
                                subtitle = "Personaliza a tua experiência."
                            ) {
                                ProfileActionRow(
                                    title = stringResource(R.string.profile_language),
                                    description = "Altera o idioma da aplicação.",
                                    icon = Icons.Default.Language,
                                    onClick = {
                                        showLanguageDialog = true
                                    }
                                )

                                ProfileActionRow(
                                    title = stringResource(R.string.profile_theme),
                                    description = "Escolhe o aspeto da aplicação.",
                                    icon = Icons.Default.DarkMode,
                                    onClick = {
                                        showThemeDialog = true
                                    }
                                )
                            }

                            ProfileSectionCard(
                                title = "Sessão e segurança",
                                subtitle = "Gere o acesso à tua conta."
                            ) {
                                ProfileActionRow(
                                    title = stringResource(R.string.profile_logout),
                                    description = "Termina a tua sessão atual.",
                                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                                    onClick = onLogoutClick
                                )

                                ProfileActionRow(
                                    title = stringResource(R.string.profile_delete_account),
                                    description = "Remove permanentemente a tua conta.",
                                    icon = Icons.Default.DeleteForever,
                                    onClick = {
                                        showDeleteDialog = true
                                    },
                                    isDanger = true
                                )
                            }
                        }
                    }
                } else {
                    ProfileSectionCard(
                        title = "A minha conta",
                        subtitle = "Gere a tua informação e atividade."
                    ) {
                        ProfileActionRow(
                            title = stringResource(R.string.profile_edit),
                            description = "Atualiza os teus dados pessoais.",
                            icon = Icons.Default.Edit,
                            onClick = onEditProfileClick
                        )

                        ProfileActionRow(
                            title = stringResource(R.string.profile_map),
                            description = "Consulta os teus locais de avistamento.",
                            icon = Icons.Default.Map,
                            onClick = onMySightingsMapClick
                        )

                        ProfileActionRow(
                            title = stringResource(R.string.profile_stats),
                            description = "Acompanha a tua atividade na aplicação.",
                            icon = Icons.Default.BarChart,
                            onClick = onStatisticsClick
                        )
                    }

                    ProfileSectionCard(
                        title = "Preferências",
                        subtitle = "Personaliza a tua experiência."
                    ) {
                        ProfileActionRow(
                            title = stringResource(R.string.profile_language),
                            description = "Altera o idioma da aplicação.",
                            icon = Icons.Default.Language,
                            onClick = {
                                showLanguageDialog = true
                            }
                        )

                        ProfileActionRow(
                            title = stringResource(R.string.profile_theme),
                            description = "Escolhe o aspeto da aplicação.",
                            icon = Icons.Default.DarkMode,
                            onClick = {
                                showThemeDialog = true
                            }
                        )
                    }

                    ProfileSectionCard(
                        title = "Sessão e segurança",
                        subtitle = "Gere o acesso à tua conta."
                    ) {
                        ProfileActionRow(
                            title = stringResource(R.string.profile_logout),
                            description = "Termina a tua sessão atual.",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            onClick = onLogoutClick
                        )

                        ProfileActionRow(
                            title = stringResource(R.string.profile_delete_account),
                            description = "Remove permanentemente a tua conta.",
                            icon = Icons.Default.DeleteForever,
                            onClick = {
                                showDeleteDialog = true
                            },
                            isDanger = true
                        )
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        SelectLanguage(
            currentLanguageCode = userProfile.languageChoice,
            onDismiss = {
                showLanguageDialog = false
            },
            onLanguageSelected = { language ->
                showLanguageDialog = false
                onChangeLanguage(language)
            }
        )
    }

    if (showThemeDialog) {
        SelectTheme(
            isDarkTheme = isDarkTheme,
            onDismiss = {
                showThemeDialog = false
            },
            onThemeSelected = { dark ->
                showThemeDialog = false
                onChangeTheme(dark)
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
            },
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.dialog_delete_desc))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccountClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProfileHeader(
    uiState: ProfileUiState,
    isTablet: Boolean
) {
    val userProfile = uiState.userProfile

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isTablet) 28.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isTablet) 82.dp else 68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isTablet) 44.dp else 36.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "O teu perfil",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = userProfile.name.ifBlank { "Utilizador" },
                        style = if (isTablet) {
                            MaterialTheme.typography.headlineSmall.copy(fontSize = 27.sp)
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = userProfile.email.ifBlank { "Conta BirdSpotter" },
                        style = if (isTablet) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )

            content()
        }
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isDanger: Boolean = false
) {
    val iconBackground = if (isDanger) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    val iconTint = if (isDanger) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    val titleColor = if (isDanger) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Preview(showBackground = true, name = "Perfil - Modo Claro")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Perfil - Modo Escuro"
)
@Composable
fun ProfileScreenPreview() {
    MaterialTheme {
        ProfileContent(
            uiState = ProfileUiState(
                userProfile = User(
                    name = "João Lima",
                    email = "joaofonteslima@gmail.com"
                ),
                isLoading = false
            ),
            onEditProfileClick = {},
            onMySightingsMapClick = {},
            onStatisticsClick = {},
            onLogoutClick = {}
        )
    }
}