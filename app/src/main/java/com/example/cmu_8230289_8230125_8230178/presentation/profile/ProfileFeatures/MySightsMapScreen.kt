package com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileFeatures

import android.content.Context
import android.location.Geocoder
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.presentation.profile.ProfileViewModel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import java.io.IOException
import java.util.Locale

private const val MAP_STYLE_URL =
    "https://tiles.openfreemap.org/styles/liberty"

private val PORTUGAL_CENTER = LatLng(39.5, -8.0)

private const val PORTUGAL_ZOOM = 5.5

data class ProfileSighting(
    val id: String,
    val speciesName: String,
    val latitude: Double?,
    val longitude: Double?,
    val createdAt: Timestamp?,
    val locationName: String = ""
)

private fun validCoordinates(
    latitude: Double?,
    longitude: Double?
): LatLng? {
    if (latitude == null || longitude == null) {
        return null
    }

    if (!latitude.isFinite() || !longitude.isFinite()) {
        return null
    }

    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
        return null
    }

    if (latitude == 0.0 && longitude == 0.0) {
        return null
    }

    return LatLng(latitude, longitude)
}

private val GPS_COORDINATES_REGEX = Regex(
    """(?i)^\s*(?:GPS\s*:\s*)?(-?\d+(?:\.\d+)?)\s*[,;]\s*(-?\d+(?:\.\d+)?)\s*$"""
)

private fun parseGpsCoordinates(
    location: String
): LatLng? {
    val match = GPS_COORDINATES_REGEX.matchEntire(location)
        ?: return null

    val latitude = match.groupValues[1].toDoubleOrNull()
        ?: return null

    val longitude = match.groupValues[2].toDoubleOrNull()
        ?: return null

    return validCoordinates(latitude, longitude)
}

internal fun parseProfileSighting(
    document: DocumentSnapshot
): ProfileSighting {
    val location = listOf(
        document.getString("location"),
        document.getString("localizacao"),
        document.getString("local")
    ).firstOrNull {
        !it.isNullOrBlank()
    }?.trim() ?: ""

    val storedLatitude =
        (document.get("latitude") as? Number)?.toDouble()

    val storedLongitude =
        (document.get("longitude") as? Number)?.toDouble()

    val coordinatesFromText = parseGpsCoordinates(location)

    return ProfileSighting(
        id = document.id,
        speciesName = document.getString("speciesName")
            ?: "Espécie desconhecida",
        latitude = storedLatitude ?: coordinatesFromText?.latitude,
        longitude = storedLongitude ?: coordinatesFromText?.longitude,
        createdAt = document.getTimestamp("createdAt"),
        locationName = location
    )
}

@Suppress("DEPRECATION")
private suspend fun geocodeLocation(
    context: Context,
    locationName: String
): LatLng? = withContext(Dispatchers.IO) {
    if (locationName.isBlank()) {
        return@withContext null
    }

    if (!Geocoder.isPresent()) {
        return@withContext null
    }

    try {
        val query = if (
            locationName.contains("Portugal", ignoreCase = true)
        ) {
            locationName
        } else {
            "$locationName, Portugal"
        }

        val geocoder = Geocoder(
            context,
            Locale("pt", "PT")
        )

        val addresses = geocoder.getFromLocationName(query, 1)
        val address = addresses?.firstOrNull()

        if (address != null) {
            validCoordinates(
                address.latitude,
                address.longitude
            )
        } else {
            null
        }
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: Exception) {
        null
    }
}

private fun ProfileSighting.getGpsCoordinates(): LatLng? {
    return validCoordinates(
        latitude,
        longitude
    )
}

@Composable
fun MySightingsMapScreen(
    onBackClick: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapSightings = remember(uiState.userSightings) {
        uiState.userSightings.filter { sighting ->
            sighting.getGpsCoordinates() != null ||
                    sighting.locationName.isNotBlank()
        }
    }

    var mapLibreMap by remember {
        mutableStateOf<MapLibreMap?>(null)
    }

    var isMapReady by remember {
        mutableStateOf(false)
    }

    var isResolvingLocations by remember {
        mutableStateOf(false)
    }

    var resolvedCount by remember {
        mutableIntStateOf(0)
    }

    var unresolvedCount by remember {
        mutableIntStateOf(0)
    }

    val locationCache = remember {
        mutableMapOf<String, LatLng?>()
    }

    val mapView = remember(context.applicationContext) {
        MapLibre.getInstance(
            context.applicationContext
        )

        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(mapView, lifecycleOwner) {
        var started = false
        var resumed = false
        var destroyed = false

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (!started && !destroyed) {
                        mapView.onStart()
                        started = true
                    }
                }

                Lifecycle.Event.ON_RESUME -> {
                    if (!resumed && !destroyed) {
                        mapView.onResume()
                        resumed = true
                    }
                }

                Lifecycle.Event.ON_PAUSE -> {
                    if (resumed && !destroyed) {
                        mapView.onPause()
                        resumed = false
                    }
                }

                Lifecycle.Event.ON_STOP -> {
                    if (started && !destroyed) {
                        mapView.onStop()
                        started = false
                    }
                }

                Lifecycle.Event.ON_DESTROY -> {
                    if (resumed) {
                        mapView.onPause()
                        resumed = false
                    }

                    if (started) {
                        mapView.onStop()
                        started = false
                    }

                    if (!destroyed) {
                        mapView.onDestroy()
                        destroyed = true
                    }
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)

            if (resumed && !destroyed) {
                mapView.onPause()
            }

            if (started && !destroyed) {
                mapView.onStop()
            }

            if (!destroyed) {
                mapView.onDestroy()
            }
        }
    }

    DisposableEffect(mapView) {
        var disposed = false

        mapView.getMapAsync { map ->
            if (!disposed) {
                map.uiSettings.isCompassEnabled = true
                map.uiSettings.isRotateGesturesEnabled = true
                map.uiSettings.isTiltGesturesEnabled = false
                map.uiSettings.isZoomGesturesEnabled = true

                map.setStyle(MAP_STYLE_URL) {
                    if (!disposed) {
                        map.cameraPosition =
                            CameraPosition.Builder()
                                .target(PORTUGAL_CENTER)
                                .zoom(PORTUGAL_ZOOM)
                                .build()

                        mapLibreMap = map
                        isMapReady = true
                    }
                }
            }
        }

        onDispose {
            disposed = true
        }
    }

    LaunchedEffect(mapLibreMap, mapSightings) {
        val map = mapLibreMap ?: return@LaunchedEffect

        isResolvingLocations = true
        resolvedCount = 0
        unresolvedCount = 0

        map.clear()

        for (sighting in mapSightings) {
            var position = sighting.getGpsCoordinates()

            if (
                position == null &&
                sighting.locationName.isNotBlank()
            ) {
                val location = sighting.locationName.trim()
                val key = location.lowercase(Locale.ROOT)

                position = if (locationCache.containsKey(key)) {
                    locationCache[key]
                } else {
                    val result = geocodeLocation(
                        context,
                        location
                    )

                    locationCache[key] = result
                    result
                }
            }

            if (position != null) {
                val locationDescription =
                    sighting.locationName.ifBlank {
                        String.format(
                            Locale.US,
                            "%.6f, %.6f",
                            position.latitude,
                            position.longitude
                        )
                    }

                map.addMarker(
                    MarkerOptions()
                        .position(position)
                        .title(sighting.speciesName)
                        .snippet("Local: $locationDescription")
                )

                resolvedCount++
            } else {
                unresolvedCount++
            }
        }

        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                PORTUGAL_CENTER,
                PORTUGAL_ZOOM
            )
        )

        isResolvingLocations = false
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBackClick
            ) {
                Text("← Voltar")
            }

            Text(
                text = "Mapa dos meus avistamentos",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )

            if (isMapReady) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 16.dp,
                            bottom = 24.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            mapLibreMap?.animateCamera(
                                CameraUpdateFactory.zoomIn()
                            )
                        },
                        modifier = Modifier.size(48.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }

                    FloatingActionButton(
                        onClick = {
                            mapLibreMap?.animateCamera(
                                CameraUpdateFactory.zoomOut()
                            )
                        },
                        modifier = Modifier.size(48.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }

            if (
                !isMapReady ||
                uiState.isLoading ||
                isResolvingLocations
            ) {
                Card(
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )

                        Text(
                            text = if (isResolvingLocations) {
                                "A localizar os teus avistamentos..."
                            } else {
                                "A carregar mapa..."
                            },
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            } else if (uiState.errorMessage != null) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = uiState.errorMessage
                            ?: "Erro ao carregar mapa.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else if (mapSightings.isEmpty()) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Ainda não tens avistamentos com localização registada.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else if (
                resolvedCount == 0 &&
                unresolvedCount > 0
            ) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Não foi possível identificar os locais. Verifica as coordenadas ou indica também a cidade ou região.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else if (unresolvedCount > 0) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "$unresolvedCount localização(ões) não reconhecida(s).",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}