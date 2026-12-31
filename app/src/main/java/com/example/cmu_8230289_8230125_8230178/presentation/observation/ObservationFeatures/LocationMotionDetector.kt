package com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

import kotlin.math.abs
import kotlin.math.sqrt

data class AccelerometerStatus(
    val available: Boolean,
    val movementDetected: Boolean
)

@Composable
fun rememberAccelerometerMotion(
    onMotionDetected: () -> Unit
): AccelerometerStatus {

    val context = LocalContext.current

    val sensorManager = remember(context) {
        context.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager
    }

    val accelerometer = remember(sensorManager) {
        sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )
    }

    var movementDetected by remember {
        mutableStateOf(false)
    }

    val latestCallback by rememberUpdatedState(
        onMotionDetected
    )

    DisposableEffect(sensorManager, accelerometer) {

        if (accelerometer == null) {

            onDispose { }

        } else {

            var alreadyDetected = false

            val listener = object : SensorEventListener {

                override fun onSensorChanged(event: SensorEvent?) {

                    if (event == null || alreadyDetected) return

                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]

                    val magnitude = sqrt(
                        (x * x + y * y + z * z).toDouble()
                    ).toFloat()

                    val difference = abs(
                        magnitude - SensorManager.GRAVITY_EARTH
                    )

                    if (difference >= 2.5f) {

                        alreadyDetected = true
                        movementDetected = true

                        latestCallback()

                        sensorManager.unregisterListener(this)
                    }
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int
                ) = Unit
            }

            sensorManager.registerListener(
                listener,
                accelerometer,
                SensorManager.SENSOR_DELAY_NORMAL
            )

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return AccelerometerStatus(
        available = accelerometer != null,
        movementDetected = movementDetected
    )
}