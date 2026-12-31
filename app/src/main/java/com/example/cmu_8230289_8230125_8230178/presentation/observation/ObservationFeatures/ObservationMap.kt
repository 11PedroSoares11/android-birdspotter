package com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures

import android.content.Context
import android.location.Geocoder
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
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

private const val OBSERVATION_MAP_STYLE_URL =
    "https://tiles.openfreemap.org/styles/liberty"

private val PORTUGAL_MAP_CENTER = LatLng(39.5, -8.0)

private const val PORTUGAL_MAP_ZOOM = 5.5

private val GPS_COORDINATES_REGEX = Regex(
    """(?i)^\s*(?:GPS\s*:\s*)?(-?\d+(?:\.\d+)?)\s*[,;]\s*(-?\d+(?:\.\d+)?)\s*$"""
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

    if (latitude !in -90.0..90.0) {
        return null
    }

    if (longitude !in -180.0..180.0) {
        return null
    }

    if (latitude == 0.0 && longitude == 0.0) {
        return null
    }

    return LatLng(latitude, longitude)
}

private fun parseGpsCoordinates(location: String): LatLng? {
    val match = GPS_COORDINATES_REGEX.matchEntire(location.trim())
        ?: return null

    val latitude = match.groupValues[1].toDoubleOrNull()
        ?: return null

    val longitude = match.groupValues[2].toDoubleOrNull()
        ?: return null

    return validCoordinates(latitude, longitude)
}

private fun Observation.getGpsCoordinates(): LatLng? {
    return validCoordinates(latitude, longitude)
        ?: parseGpsCoordinates(location)
}

@Suppress("DEPRECATION")
private suspend fun resolveLocation(
    context: Context,
    location: String
): LatLng? = withContext(Dispatchers.IO) {

    if (location.isBlank() || !Geocoder.isPresent()) {
        return@withContext null
    }

    if (parseGpsCoordinates(location) != null) {
        return@withContext null
    }

    try {
        val query = if (
            location.contains("Portugal", ignoreCase = true)
        ) {
            location
        } else {
            "$location, Portugal"
        }

        val geocoder = Geocoder(
            context,
            Locale("pt", "PT")
        )

        val address = geocoder.getFromLocationName(
            query,
            1
        )?.firstOrNull()

        address?.let {
            validCoordinates(
                it.latitude,
                it.longitude
            )
        }

    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ObservationMap(
    observations: List<Observation>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val observationsWithLocation = remember(observations) {
        observations.filter {
            it.getGpsCoordinates() != null ||
                    it.location.isNotBlank()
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
        MapLibre.getInstance(context.applicationContext)

        MapView(context).apply {
            onCreate(null)

            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_MOVE -> {
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }

                false
            }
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

        if (
            lifecycleOwner.lifecycle.currentState.isAtLeast(
                Lifecycle.State.STARTED
            )
        ) {
            mapView.onStart()
            started = true
        }

        if (
            lifecycleOwner.lifecycle.currentState.isAtLeast(
                Lifecycle.State.RESUMED
            )
        ) {
            mapView.onResume()
            resumed = true
        }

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
                map.uiSettings.isScrollGesturesEnabled = true

                map.setStyle(OBSERVATION_MAP_STYLE_URL) {
                    if (!disposed) {
                        map.cameraPosition = CameraPosition.Builder()
                            .target(PORTUGAL_MAP_CENTER)
                            .zoom(PORTUGAL_MAP_ZOOM)
                            .build()

                        mapLibreMap = map
                        isMapReady = true
                    }
                }
            }
        }

        onDispose {
            disposed = true
            mapLibreMap = null
            isMapReady = false
        }
    }

    LaunchedEffect(mapLibreMap, observationsWithLocation) {
        val map = mapLibreMap ?: return@LaunchedEffect

        isResolvingLocations = true
        resolvedCount = 0
        unresolvedCount = 0

        map.clear()

        observationsWithLocation.forEach { observation ->
            val location = observation.location.trim()
            val key = location.lowercase(Locale.ROOT)

            var position = observation.getGpsCoordinates()

            if (position == null && location.isNotBlank()) {
                position = if (locationCache.containsKey(key)) {
                    locationCache[key]
                } else {
                    val resolved = resolveLocation(context, location)
                    locationCache[key] = resolved
                    resolved
                }
            }

            if (position != null) {
                val locationDescription = location.ifBlank {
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
                        .title(
                            observation.speciesName.ifBlank {
                                "Ave observada"
                            }
                        )
                        .snippet(
                            buildString {
                                if (observation.observerName.isNotBlank()) {
                                    append(observation.observerName)
                                    append(" · ")
                                }

                                append(locationDescription)
                            }
                        )
                )

                resolvedCount++
            } else {
                unresolvedCount++
            }
        }

        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                PORTUGAL_MAP_CENTER,
                PORTUGAL_MAP_ZOOM
            )
        )

        isResolvingLocations = false
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        if (isMapReady) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.zoomIn()
                        )
                    }
                ) {
                    Text(
                        "+",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                SmallFloatingActionButton(
                    onClick = {
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.zoomOut()
                        )
                    }
                ) {
                    Text(
                        "−",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }

        if (!isMapReady || isLoading || isResolvingLocations) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )

                    Text(
                        text = if (isResolvingLocations) {
                            "A localizar avistamentos..."
                        } else {
                            "A carregar mapa..."
                        },
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
        } else if (observations.isEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Ainda não existem avistamentos.",
                    modifier = Modifier.padding(10.dp)
                )
            }
        } else if (observationsWithLocation.isEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Ainda não existem avistamentos com localização.",
                    modifier = Modifier.padding(10.dp)
                )
            }
        } else if (resolvedCount == 0 && unresolvedCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Não foi possível identificar as localizações. Verifica as coordenadas dos avistamentos.",
                    modifier = Modifier.padding(10.dp)
                )
            }
        } else if (unresolvedCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
            ) {
                Text(
                    text = "$unresolvedCount localização(ões) não reconhecida(s).",
                    modifier = Modifier.padding(8.dp),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}