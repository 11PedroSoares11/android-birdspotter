
package com.example.cmu_8230289_8230125_8230178.presentation.observation

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.WorkManager.SyncObservationsWorker
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures.GpsLocationHelper
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures.CameraStabilityIndicator
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures.ObservationMap
import com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures.rememberAccelerometerMotion
import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

private fun String.normalizeStr(): String {
    val normalized = Normalizer.normalize(
        this,
        Normalizer.Form.NFD
    )

    return Pattern.compile(
        "\\p{InCombiningDiacriticalMarks}+"
    )
        .matcher(normalized)
        .replaceAll("")
        .lowercase()
}

@Composable
fun ObservationScreen(
    viewModel: ObservationViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var currentGpsLocation by remember {
        mutableStateOf<Location?>(null)
    }

    var isGettingGpsLocation by remember {
        mutableStateOf(false)
    }

    var gpsError by remember {
        mutableStateOf<String?>(null)
    }

    fun fetchGpsLocation() {
        if (isGettingGpsLocation) return

        isGettingGpsLocation = true
        gpsError = null

        GpsLocationHelper.getCurrentGpsLocation(
            context = context,
            onSuccess = { location ->
                currentGpsLocation = location
                isGettingGpsLocation = false
                gpsError = null
            },
            onError = { message ->
                isGettingGpsLocation = false
                gpsError = message
            }
        )
    }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val fineLocationGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

            if (fineLocationGranted) {
                fetchGpsLocation()
            } else {
                isGettingGpsLocation = false
                gpsError =
                    "É necessária a permissão de localização precisa para obter as coordenadas GPS."
            }
        }

    fun requestGpsLocation() {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocationGranted) {
            fetchGpsLocation()
        } else {
            gpsError = null
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(uiState.showRegisterDialog) {
        if (uiState.showRegisterDialog) {
            currentGpsLocation = null
            gpsError = null
            requestGpsLocation()
        }
    }

    ObservationContent(
        uiState = uiState,
        currentGpsLocation = currentGpsLocation,
        isGettingGpsLocation = isGettingGpsLocation,
        gpsError = gpsError,
        onSetRegisterDialogVisible = { visible ->
            viewModel.onEvent(
                ObservationEvent.SetRegisterDialogVisible(visible)
            )
            if (!visible) {
                currentGpsLocation = null
                gpsError = null
            }
        },
        onClearError = {
            viewModel.onEvent(
                ObservationEvent.ClearError
            )
        },
        onRequestGpsLocation = {
            requestGpsLocation()
        },
        onMotionDetected = {
            val permissionGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (permissionGranted && uiState.showRegisterDialog) {
                fetchGpsLocation()
            }
        },
        onRegisterSighting = {
                birdName,
                birdScientificName,
                birdType,
                location,
                comments,
                latitude,
                longitude,
                imageUri ->

            viewModel.onEvent(
                ObservationEvent.RegisterSighting(
                    speciesName = birdName,
                    scientificName = birdScientificName,
                    birdType = birdType,
                    location = location,
                    comments = comments,
                    latitude = latitude,
                    longitude = longitude,
                    imageUri = imageUri,
                    onSuccess = {
                        val online = runCatching {
                            val cm = context.getSystemService(ConnectivityManager::class.java)
                            val activeNetwork = cm?.activeNetwork ?: return@runCatching false
                            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
                            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        }.getOrDefault(false)

                        if (!online) {
                            SyncObservationsWorker.enqueueOneTime(context)
                        }
                    }
                )
            )
        }
    )
}

@Composable
fun ObservationContent(
    uiState: ObservationUiState,
    currentGpsLocation: Location?,
    isGettingGpsLocation: Boolean,
    gpsError: String?,
    onSetRegisterDialogVisible: (Boolean) -> Unit,
    onClearError: () -> Unit,
    onRequestGpsLocation: () -> Unit,
    onMotionDetected: () -> Unit,
    onRegisterSighting: (
        String,
        String,
        String,
        String,
        String,
        Double,
        Double,
        Uri?
    ) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.obs_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = stringResource(R.string.obs_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = stringResource(R.string.obs_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Text(
                    text = stringResource(R.string.obs_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                        alpha = 0.8f
                    )
                )

                Button(
                    onClick = {
                        onSetRegisterDialogVisible(true)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.obs_register_new),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.obs_map_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            if (LocalInspectionMode.current) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.obs_map_preview))
                }
            } else {
                ObservationMap(
                    observations = uiState.observations,
                    isLoading = uiState.isLoading,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (uiState.showRegisterDialog) {
        RegisterSightingDialog(
            isSaving = uiState.isSaving,
            errorMessage = uiState.errorMessage,
            knownSpeciesList = uiState.knownSpeciesList,
            currentGpsLocation = currentGpsLocation,
            isGettingGpsLocation = isGettingGpsLocation,
            gpsError = gpsError,
            onDismiss = {
                onSetRegisterDialogVisible(false)
            },
            onClearError = onClearError,
            onRequestGpsLocation = onRequestGpsLocation,
            onMotionDetected = onMotionDetected,
            onSaveWithLocation = onRegisterSighting
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterSightingDialog(
    isSaving: Boolean,
    errorMessage: String?,
    knownSpeciesList: List<BirdSpeciesInfo>,
    currentGpsLocation: Location?,
    isGettingGpsLocation: Boolean,
    gpsError: String?,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onRequestGpsLocation: () -> Unit,
    onMotionDetected: () -> Unit,
    onSave: ((String, String, String, String, Uri?) -> Unit)? = null,
    onSaveWithLocation: ((
        String,
        String,
        String,
        String,
        String,
        Double,
        Double,
        Uri?
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val userPrefs = remember { UserPreferences(context) }
    val currentLanguageChoice by userPrefs.languageFlow.collectAsState(initial = "pt")

    val localizedContext = remember(currentLanguageChoice, config) {
        val locale = Locale.forLanguageTag(currentLanguageChoice)
        Locale.setDefault(locale)
        val newConfig = Configuration(config)
        newConfig.setLocale(locale)
        context.createConfigurationContext(newConfig)
    }
    val res = localizedContext.resources

    var birdName by remember {
        mutableStateOf("")
    }

    var scientificName by remember {
        mutableStateOf("")
    }

    var birdType by remember {
        mutableStateOf("")
    }

    var comments by remember {
        mutableStateOf("")
    }

    var selectedImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var nameExpanded by remember {
        mutableStateOf(false)
    }

    var scientificExpanded by remember {
        mutableStateOf(false)
    }

    var typeExpanded by remember {
        mutableStateOf(false)
    }

    val accelerometerStatus = rememberAccelerometerMotion(
        onMotionDetected = onMotionDetected
    )

    var showSourceChoiceDialog by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImageUri = tempCameraUri
        }
    }

    fun launchCamera() {
        try {
            val file = File.createTempFile("sighting_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            android.util.Log.e("ObservationScreen", "Erro câmara: ${e.message}")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val filteredByName = remember(
        birdName,
        knownSpeciesList
    ) {
        if (birdName.isBlank()) {
            emptyList()
        } else {
            knownSpeciesList.filter {
                (
                        it.name.normalizeStr().contains(
                            birdName.normalizeStr()
                        ) ||
                                it.scientificName.normalizeStr().contains(
                                    birdName.normalizeStr()
                                )
                        ) &&
                        !it.name.equals(
                            birdName.trim(),
                            ignoreCase = true
                        )
            }
        }
    }

    val filteredByScientific = remember(
        scientificName,
        knownSpeciesList
    ) {
        if (scientificName.isBlank()) {
            emptyList()
        } else {
            knownSpeciesList.filter {
                (
                        it.scientificName.normalizeStr().contains(
                            scientificName.normalizeStr()
                        ) ||
                                it.name.normalizeStr().contains(
                                    scientificName.normalizeStr()
                                )
                        ) &&
                        !it.scientificName.equals(
                            scientificName.trim(),
                            ignoreCase = true
                        )
            }
        }
    }

    val availableTypes = remember(knownSpeciesList) {
        knownSpeciesList
            .map { it.type }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val filteredTypes = remember(
        birdType,
        availableTypes
    ) {
        if (birdType.isBlank()) {
            emptyList()
        } else {
            availableTypes.filter {
                it.normalizeStr().contains(
                    birdType.normalizeStr()
                ) &&
                        !it.equals(
                            birdType.trim(),
                            ignoreCase = true
                        )
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext
    ) {
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) onDismiss()
            },
            title = {
                Text(
                    text = res.getString(R.string.dialog_register_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = res.getString(R.string.dialog_register_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )

                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Foto selecionada",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            Button(
                                onClick = { showSourceChoiceDialog = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(
                                        alpha = 0.8f
                                    )
                                )
                            ) {
                                Text(
                                    res.getString(R.string.dialog_change_photo),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showSourceChoiceDialog = true },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = null
                                    )

                                    Spacer(
                                        modifier = Modifier.height(4.dp)
                                    )

                                    Text(res.getString(R.string.dialog_add_photo))
                                }
                            }
                        }
                    }

                    // Sensor de estabilidade da câmara.
                    // A leitura é iniciada enquanto este formulário está visível.
                    CameraStabilityIndicator()

                    ExposedDropdownMenuBox(
                        expanded = nameExpanded && filteredByName.isNotEmpty(),
                        onExpandedChange = {
                            nameExpanded = it
                        }
                    ) {
                        OutlinedTextField(
                            value = birdName,
                            onValueChange = {
                                birdName = it
                                nameExpanded = true
                                if (errorMessage != null) {
                                    onClearError()
                                }
                            },
                            label = {
                                Text(res.getString(R.string.field_name))
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryEditable,
                                    enabled = !isSaving
                                ),
                            enabled = !isSaving
                        )

                        ExposedDropdownMenu(
                            expanded = nameExpanded && filteredByName.isNotEmpty(),
                            onDismissRequest = {
                                nameExpanded = false
                            },
                            modifier = Modifier.exposedDropdownSize()
                        ) {
                            filteredByName.forEach { species ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = species.name,
                                                fontWeight = FontWeight.Bold
                                            )

                                            if (species.scientificName.isNotBlank()) {
                                                Text(
                                                    text = species.scientificName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        birdName = species.name
                                        scientificName = species.scientificName
                                        birdType = species.type
                                        nameExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = scientificExpanded && filteredByScientific.isNotEmpty(),
                        onExpandedChange = {
                            scientificExpanded = it
                        }
                    ) {
                        OutlinedTextField(
                            value = scientificName,
                            onValueChange = {
                                scientificName = it
                                scientificExpanded = true
                            },
                            label = {
                                Text(res.getString(R.string.field_scientific_name))
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryEditable,
                                    enabled = !isSaving
                                ),
                            enabled = !isSaving
                        )

                        ExposedDropdownMenu(
                            expanded = scientificExpanded && filteredByScientific.isNotEmpty(),
                            onDismissRequest = {
                                scientificExpanded = false
                            },
                            modifier = Modifier.exposedDropdownSize()
                        ) {
                            filteredByScientific.forEach { species ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = species.scientificName,
                                                fontWeight = FontWeight.Bold
                                            )

                                            if (species.name.isNotBlank()) {
                                                Text(
                                                    text = species.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        birdName = species.name
                                        scientificName = species.scientificName
                                        birdType = species.type
                                        scientificExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = typeExpanded && filteredTypes.isNotEmpty(),
                        onExpandedChange = {
                            typeExpanded = it
                        }
                    ) {
                        OutlinedTextField(
                            value = birdType,
                            onValueChange = {
                                birdType = it
                                typeExpanded = true
                            },
                            label = {
                                Text(res.getString(R.string.field_bird_type))
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryEditable,
                                    enabled = !isSaving
                                ),
                            enabled = !isSaving
                        )

                        ExposedDropdownMenu(
                            expanded = typeExpanded && filteredTypes.isNotEmpty(),
                            onDismissRequest = {
                                typeExpanded = false
                            },
                            modifier = Modifier.exposedDropdownSize()
                        ) {
                            filteredTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = type,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    onClick = {
                                        birdType = type
                                        typeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Localização GPS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            when {
                                isGettingGpsLocation -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )

                                        Text(
                                            text = "A obter localização GPS...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                currentGpsLocation != null -> {
                                    Text(
                                        text = String.format(
                                            Locale.forLanguageTag(currentLanguageChoice),
                                            "Latitude: %.6f\nLongitude: %.6f\nPrecisão: ± %.0f m",
                                            currentGpsLocation.latitude,
                                            currentGpsLocation.longitude,
                                            currentGpsLocation.accuracy
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                else -> {
                                    Text(
                                        text = "A localização ainda não foi obtida.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (gpsError != null) {
                                Text(
                                    text = gpsError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            OutlinedButton(
                                onClick = onRequestGpsLocation,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isSaving && !isGettingGpsLocation
                            ) {
                                Text("Obter / Atualizar localização")
                            }

                            Text(
                                text = when {
                                    !accelerometerStatus.available ->
                                        "Acelerómetro não disponível neste dispositivo."

                                    accelerometerStatus.movementDetected ->
                                        "Acelerómetro: movimento detetado. A localização foi atualizada."

                                    else ->
                                        "Acelerómetro ativo: ao detetar movimento, a localização será atualizada."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = comments,
                        onValueChange = {
                            comments = it
                        },
                        label = {
                            Text(res.getString(R.string.field_comments))
                        },
                        placeholder = {
                            Text(res.getString(R.string.field_comments_placeholder))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 4,
                        enabled = !isSaving
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val location = currentGpsLocation

                        if (onSaveWithLocation != null && location != null) {
                            val locationText = String.format(
                                Locale.US,
                                "GPS: %.6f, %.6f",
                                location.latitude,
                                location.longitude
                            )

                            onSaveWithLocation(
                                birdName,
                                scientificName,
                                birdType,
                                locationText,
                                comments,
                                location.latitude,
                                location.longitude,
                                selectedImageUri
                            )
                        } else if (onSave != null) {
                            onSave.invoke(
                                birdName,
                                scientificName,
                                birdType,
                                comments,
                                selectedImageUri
                            )
                        }
                    },
                    enabled = !isSaving &&
                            !isGettingGpsLocation &&
                            currentGpsLocation != null &&
                            birdName.isNotBlank()
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(res.getString(R.string.btn_save_record))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSaving
                ) {
                    Text(res.getString(R.string.btn_cancel))
                }
            }
        )

        if (showSourceChoiceDialog) {
            AlertDialog(
                onDismissRequest = { showSourceChoiceDialog = false },
                title = {
                    Text(
                        text = res.getString(R.string.dialog_photo_source_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                showSourceChoiceDialog = false
                                val hasCameraPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasCameraPermission) {
                                    launchCamera()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(res.getString(R.string.dialog_take_photo))
                        }

                        OutlinedButton(
                            onClick = {
                                showSourceChoiceDialog = false
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(res.getString(R.string.dialog_choose_gallery))
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showSourceChoiceDialog = false }) {
                        Text(res.getString(R.string.btn_cancel))
                    }
                }
            )
        }
    }
}

@Preview(
    showBackground = true,
    name = "Observação - Modo Claro"
)
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Observação - Modo Escuro"
)
@Composable
fun ObservationScreenPreview() {
    MaterialTheme {
        ObservationContent(
            uiState = ObservationUiState(
                showRegisterDialog = false,
                isSaving = false,
                errorMessage = null,
                knownSpeciesList = listOf(
                    BirdSpeciesInfo(
                        id = "1",
                        name = "Poupa",
                        scientificName = "Upupa epops",
                        type = "Bucerotiforme"
                    )
                )
            ),
            currentGpsLocation = null,
            isGettingGpsLocation = false,
            gpsError = null,
            onSetRegisterDialogVisible = {},
            onClearError = {},
            onRequestGpsLocation = {},
            onMotionDetected = {},
            onRegisterSighting = { _, _, _, _, _, _, _, _ -> }
        )
    }
}
