package com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

import java.util.Locale
import kotlin.math.sqrt

enum class CameraStabilityLevel {
    STABLE,
    SLIGHT_MOVEMENT,
    EXCESSIVE_MOVEMENT,
    UNAVAILABLE
}

data class CameraStabilityStatus(
    val isAvailable: Boolean,
    val level: CameraStabilityLevel,
    val movementMagnitude: Float = 0f
)

@Composable
fun rememberCameraStabilityStatus(): CameraStabilityStatus {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    val accelerometer = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    var status by remember(sensorManager, accelerometer) {
        mutableStateOf(
            if (accelerometer != null) {
                CameraStabilityStatus(
                    isAvailable = true,
                    level = CameraStabilityLevel.STABLE
                )
            } else {
                CameraStabilityStatus(
                    isAvailable = false,
                    level = CameraStabilityLevel.UNAVAILABLE
                )
            }
        )
    }

    DisposableEffect(sensorManager, accelerometer, lifecycleOwner) {

        if (sensorManager == null || accelerometer == null) {

            status = CameraStabilityStatus(
                isAvailable = false,
                level = CameraStabilityLevel.UNAVAILABLE
            )

            onDispose { }

        } else {

            val gravity = FloatArray(3)

            var gravityInitialized = false
            var filteredMovement = 0f
            var lastUiUpdate = 0L
            var isRegistered = false

            val listener = object : SensorEventListener {

                override fun onSensorChanged(event: SensorEvent?) {

                    val values = event?.values ?: return
                    if (values.size < 3) return

                    if (!gravityInitialized) {
                        gravity[0] = values[0]
                        gravity[1] = values[1]
                        gravity[2] = values[2]
                        gravityInitialized = true

                        status = CameraStabilityStatus(
                            isAvailable = true,
                            level = CameraStabilityLevel.STABLE,
                            movementMagnitude = 0f
                        )

                        lastUiUpdate = SystemClock.elapsedRealtime()
                        return
                    }

                    gravity[0] =
                        GRAVITY_FILTER_ALPHA * gravity[0] +
                                (1f - GRAVITY_FILTER_ALPHA) * values[0]

                    gravity[1] =
                        GRAVITY_FILTER_ALPHA * gravity[1] +
                                (1f - GRAVITY_FILTER_ALPHA) * values[1]

                    gravity[2] =
                        GRAVITY_FILTER_ALPHA * gravity[2] +
                                (1f - GRAVITY_FILTER_ALPHA) * values[2]

                    val linearX = values[0] - gravity[0]
                    val linearY = values[1] - gravity[1]
                    val linearZ = values[2] - gravity[2]

                    val magnitude = sqrt(
                        linearX * linearX +
                                linearY * linearY +
                                linearZ * linearZ
                    )

                    filteredMovement =
                        MOVEMENT_FILTER_ALPHA * filteredMovement +
                                (1f - MOVEMENT_FILTER_ALPHA) * magnitude

                    val newLevel = when (status.level) {

                        CameraStabilityLevel.STABLE -> when {
                            filteredMovement >= EXCESSIVE_ENTER_THRESHOLD ->
                                CameraStabilityLevel.EXCESSIVE_MOVEMENT

                            filteredMovement >= SLIGHT_ENTER_THRESHOLD ->
                                CameraStabilityLevel.SLIGHT_MOVEMENT

                            else -> CameraStabilityLevel.STABLE
                        }

                        CameraStabilityLevel.SLIGHT_MOVEMENT -> when {
                            filteredMovement >= EXCESSIVE_ENTER_THRESHOLD ->
                                CameraStabilityLevel.EXCESSIVE_MOVEMENT

                            filteredMovement < STABLE_EXIT_THRESHOLD ->
                                CameraStabilityLevel.STABLE

                            else -> CameraStabilityLevel.SLIGHT_MOVEMENT
                        }

                        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> {
                            if (filteredMovement < EXCESSIVE_EXIT_THRESHOLD) {
                                CameraStabilityLevel.SLIGHT_MOVEMENT
                            } else {
                                CameraStabilityLevel.EXCESSIVE_MOVEMENT
                            }
                        }

                        CameraStabilityLevel.UNAVAILABLE -> when {
                            filteredMovement >= EXCESSIVE_ENTER_THRESHOLD ->
                                CameraStabilityLevel.EXCESSIVE_MOVEMENT

                            filteredMovement >= SLIGHT_ENTER_THRESHOLD ->
                                CameraStabilityLevel.SLIGHT_MOVEMENT

                            else -> CameraStabilityLevel.STABLE
                        }
                    }

                    val now = SystemClock.elapsedRealtime()
                    val levelChanged = newLevel != status.level
                    val updateIntervalReached =
                        now - lastUiUpdate >= UI_UPDATE_INTERVAL_MS

                    if (levelChanged || updateIntervalReached) {
                        status = CameraStabilityStatus(
                            isAvailable = true,
                            level = newLevel,
                            movementMagnitude = filteredMovement
                        )
                        lastUiUpdate = now
                    }
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int
                ) = Unit
            }

            fun startListening() {
                if (isRegistered) return

                gravityInitialized = false
                filteredMovement = 0f
                lastUiUpdate = 0L

                isRegistered = sensorManager.registerListener(
                    listener,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_GAME
                )

                status = if (isRegistered) {
                    CameraStabilityStatus(
                        isAvailable = true,
                        level = CameraStabilityLevel.STABLE
                    )
                } else {
                    CameraStabilityStatus(
                        isAvailable = false,
                        level = CameraStabilityLevel.UNAVAILABLE
                    )
                }
            }

            fun stopListening() {
                if (isRegistered) {
                    sensorManager.unregisterListener(listener)
                    isRegistered = false
                }
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> startListening()
                    Lifecycle.Event.ON_STOP -> stopListening()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            if (
                lifecycleOwner.lifecycle.currentState.isAtLeast(
                    Lifecycle.State.STARTED
                )
            ) {
                startListening()
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                stopListening()
            }
        }
    }

    return status
}

@Composable
fun CameraStabilityIndicator(
    modifier: Modifier = Modifier
) {

    val status = rememberCameraStabilityStatus()
    val configuration = LocalConfiguration.current

    val language = configuration.locales
        .get(0)
        ?.language
        ?: "pt"

    val isEnglish = language.startsWith("en", ignoreCase = true)

    val title = if (isEnglish) {
        "Camera stability"
    } else {
        "Estabilidade da câmara"
    }

    val stateText = when (status.level) {
        CameraStabilityLevel.STABLE -> {
            if (isEnglish) "Phone is steady" else "Telemóvel estável"
        }

        CameraStabilityLevel.SLIGHT_MOVEMENT -> {
            if (isEnglish) "Slight movement detected" else "Pequenos movimentos detetados"
        }

        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> {
            if (isEnglish) "Excessive movement" else "Movimento excessivo"
        }

        CameraStabilityLevel.UNAVAILABLE -> {
            if (isEnglish) "Accelerometer unavailable" else "Acelerómetro não disponível"
        }
    }

    val description = when (status.level) {
        CameraStabilityLevel.STABLE -> {
            if (isEnglish) {
                "The phone is steady. You can take the photo."
            } else {
                "O telemóvel está estável. Podes tirar a fotografia."
            }
        }

        CameraStabilityLevel.SLIGHT_MOVEMENT -> {
            if (isEnglish) {
                "Hold the phone more steadily for a sharper photo."
            } else {
                "Segura o telemóvel com mais firmeza para obter uma fotografia nítida."
            }
        }

        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> {
            if (isEnglish) {
                "Wait until the phone is steady before taking the photo."
            } else {
                "Aguarda até o telemóvel estabilizar antes de fotografar."
            }
        }

        CameraStabilityLevel.UNAVAILABLE -> {
            if (isEnglish) {
                "This device cannot analyse camera stability."
            } else {
                "Este dispositivo não permite analisar a estabilidade da câmara."
            }
        }
    }

    val containerColor = when (status.level) {
        CameraStabilityLevel.STABLE -> MaterialTheme.colorScheme.primaryContainer
        CameraStabilityLevel.SLIGHT_MOVEMENT -> MaterialTheme.colorScheme.secondaryContainer
        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> MaterialTheme.colorScheme.errorContainer
        CameraStabilityLevel.UNAVAILABLE -> MaterialTheme.colorScheme.surfaceVariant
    }

    val contentColor = when (status.level) {
        CameraStabilityLevel.STABLE -> MaterialTheme.colorScheme.onPrimaryContainer
        CameraStabilityLevel.SLIGHT_MOVEMENT -> MaterialTheme.colorScheme.onSecondaryContainer
        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> MaterialTheme.colorScheme.onErrorContainer
        CameraStabilityLevel.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val indicatorColor = when (status.level) {
        CameraStabilityLevel.STABLE -> MaterialTheme.colorScheme.primary
        CameraStabilityLevel.SLIGHT_MOVEMENT -> MaterialTheme.colorScheme.secondary
        CameraStabilityLevel.EXCESSIVE_MOVEMENT -> MaterialTheme.colorScheme.error
        CameraStabilityLevel.UNAVAILABLE -> MaterialTheme.colorScheme.outline
    }

    val movementText = if (isEnglish) {
        String.format(
            Locale.US,
            "Detected movement: %.2f m/s²",
            status.movementMagnitude
        )
    } else {
        String.format(
            Locale.forLanguageTag("pt-PT"),
            "Movimento detetado: %.2f m/s²",
            status.movementMagnitude
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )

                Text(
                    text = stateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor
                )

                if (status.isAvailable) {
                    Text(
                        text = movementText,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor
                    )
                }
            }
        }
    }
}

private const val GRAVITY_FILTER_ALPHA = 0.8f
private const val MOVEMENT_FILTER_ALPHA = 0.75f

private const val SLIGHT_ENTER_THRESHOLD = 0.45f
private const val STABLE_EXIT_THRESHOLD = 0.25f
private const val EXCESSIVE_ENTER_THRESHOLD = 1.10f
private const val EXCESSIVE_EXIT_THRESHOLD = 0.75f

private const val UI_UPDATE_INTERVAL_MS = 150L