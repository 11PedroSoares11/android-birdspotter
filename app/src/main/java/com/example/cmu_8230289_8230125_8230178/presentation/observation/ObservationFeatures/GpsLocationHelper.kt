package com.example.cmu_8230289_8230125_8230178.presentation.observation.ObservationFeatures

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

object GpsLocationHelper {

    private const val LOCATION_TIMEOUT = 30_000L
    private const val MAX_LOCATION_AGE = 120_000L
    private const val GOOD_ACCURACY = 75f
    private const val ACCEPTABLE_ACCURACY = 1_500f

    @SuppressLint("MissingPermission")
    fun getCurrentGpsLocation(
        context: Context,
        onSuccess: (Location) -> Unit,
        onError: (String) -> Unit
    ) {
        val hasFinePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFinePermission) {
            onError("É necessária a permissão de localização precisa.")
            return
        }

        val locationManager = context.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager

        val providers = try {
            locationManager.getProviders(true).filter {
                it == LocationManager.GPS_PROVIDER ||
                        it == LocationManager.NETWORK_PROVIDER ||
                        it == "fused"
            }.distinct()
        } catch (_: Exception) {
            emptyList()
        }

        if (providers.isEmpty()) {
            onError(
                "Não existem serviços de localização ativos. Ativa a localização do dispositivo."
            )
            return
        }

        val handler = Handler(Looper.getMainLooper())

        var finished = false
        var bestLocation: Location? = null
        var requestedProviders = 0

        var timeout: Runnable? = null
        var fallback: Runnable? = null
        var listener: LocationListener? = null

        fun isRecent(location: Location): Boolean {
            val age = System.currentTimeMillis() - location.time
            return age in 0..MAX_LOCATION_AGE
        }

        fun accuracy(location: Location): Float {
            return if (location.accuracy > 0f) {
                location.accuracy
            } else {
                Float.MAX_VALUE
            }
        }

        fun cleanup() {
            timeout?.let(handler::removeCallbacks)
            fallback?.let(handler::removeCallbacks)

            listener?.let {
                try {
                    locationManager.removeUpdates(it)
                } catch (_: Exception) {
                }
            }
        }

        fun finishWithError(message: String) {
            if (finished) return

            finished = true
            cleanup()
            onError(message)
        }

        fun finishWithLocation(location: Location) {
            if (finished) return

            finished = true
            cleanup()
            onSuccess(location)
        }

        fun updateBestLocation(location: Location) {
            if (!isRecent(location)) return

            val currentBest = bestLocation

            if (
                currentBest == null ||
                !isRecent(currentBest) ||
                accuracy(location) < accuracy(currentBest)
            ) {
                bestLocation = location
            }
        }

        listener = object : LocationListener {

            override fun onLocationChanged(location: Location) {
                updateBestLocation(location)

                val best = bestLocation ?: return

                if (accuracy(best) <= GOOD_ACCURACY) {
                    finishWithLocation(best)
                    return
                }

                if (
                    accuracy(best) <= ACCEPTABLE_ACCURACY &&
                    fallback == null
                ) {
                    fallback = Runnable {
                        val candidate = bestLocation

                        if (
                            candidate != null &&
                            isRecent(candidate) &&
                            accuracy(candidate) <= ACCEPTABLE_ACCURACY
                        ) {
                            finishWithLocation(candidate)
                        }
                    }

                    handler.postDelayed(fallback!!, 8_000L)
                }
            }

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit

            @Deprecated("Deprecated in Android")
            override fun onStatusChanged(
                provider: String?,
                status: Int,
                extras: Bundle?
            ) = Unit
        }

        try {
            providers.forEach { provider ->
                try {
                    val lastKnownLocation =
                        locationManager.getLastKnownLocation(provider)

                    if (lastKnownLocation != null) {
                        updateBestLocation(lastKnownLocation)
                    }
                } catch (_: Exception) {
                }
            }

            val recentLocation = bestLocation

            if (
                recentLocation != null &&
                System.currentTimeMillis() - recentLocation.time <= 10_000L &&
                accuracy(recentLocation) <= GOOD_ACCURACY
            ) {
                finishWithLocation(recentLocation)
                return
            }

            timeout = Runnable {
                val candidate = bestLocation

                if (
                    candidate != null &&
                    isRecent(candidate) &&
                    accuracy(candidate) <= 2_500f
                ) {
                    finishWithLocation(candidate)
                } else {
                    finishWithError(
                        "Não foi possível obter a localização. Verifica o GPS, a ligação Wi-Fi e tenta novamente."
                    )
                }
            }

            handler.postDelayed(timeout!!, LOCATION_TIMEOUT)

            providers.forEach { provider ->
                try {
                    locationManager.requestLocationUpdates(
                        provider,
                        1_000L,
                        0f,
                        listener!!,
                        Looper.getMainLooper()
                    )

                    requestedProviders++
                } catch (_: SecurityException) {
                } catch (_: IllegalArgumentException) {
                }
            }

            if (requestedProviders == 0) {
                val candidate = bestLocation

                if (
                    candidate != null &&
                    isRecent(candidate) &&
                    accuracy(candidate) <= 2_500f
                ) {
                    finishWithLocation(candidate)
                } else {
                    finishWithError(
                        "Não foi possível iniciar a localização neste dispositivo."
                    )
                }
            }

        } catch (_: SecurityException) {
            finishWithError(
                "A aplicação não tem permissão para aceder à localização."
            )
        } catch (e: Exception) {
            finishWithError(
                e.localizedMessage
                    ?: "Ocorreu um erro ao obter a localização."
            )
        }
    }
}