package com.example.cmu_8230289_8230125_8230178.WorkManager

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.cmu_8230289_8230125_8230178.data.local.UserPreferences
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation
import com.example.cmu_8230289_8230125_8230178.data.repository.IpmaWeatherRepository
import com.example.cmu_8230289_8230125_8230178.notification.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class DailyRainWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val isCatchUp: Boolean
        get() = inputData.getBoolean(KEY_CATCH_UP, false)

    override suspend fun doWork(): Result {
        Log.d(TAG, "doWork iniciado (tentativa $runAttemptCount, catchUp=$isCatchUp)")

        val prefs = UserPreferences(applicationContext)
        val todayDate = todayIso()

        if (prefs.lastRainNotificationDateFlow.first() == todayDate) {
            Log.d(TAG, "Já notificado hoje ($todayDate)")
            return Result.success()
        }

        if (isCatchUp && !hasPassedRunTime()) {
            Log.d(TAG, "Ainda não passou a hora certa")
            return Result.success()
        }

        return try {
            val repository = IpmaWeatherRepository()
            val location = resolveLocation(repository)
            val forecast = repository.getForecast(location)
            Log.d(TAG, "IPMA ${location.local}, dataUpdate=${forecast.dataUpdate}")

            val todayForecast = forecast.days.firstOrNull { it.forecastDate == todayDate }
            val probability = todayForecast?.precipitationProbability
            if (probability == null) {
                Log.w(TAG, "Sem previsão de precipitação para hoje")
                return retryOrGiveUp()
            }

            val willRain = probability >= RAIN_THRESHOLD
            Log.d(TAG, "Probabilidade de chuva: $probability% -> willRain=$willRain")

            val shown = NotificationHelper.showRainNotification(
                context = applicationContext,
                locationName = location.local,
                probability = probability.roundToInt(),
                willRain = willRain
            )
            if (shown) {
                prefs.saveLastRainNotificationDate(todayDate)
            } else {
                Log.w(TAG, "Notificação não mostrada (permissão em falta?)")
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao obter a previsão", e)
            retryOrGiveUp()
        }
    }

    private suspend fun resolveLocation(repository: IpmaWeatherRepository): IpmaLocation {
        UserPreferences(applicationContext).weatherLocationFlow.first()?.let { return it }
        val locations = repository.getLocations()
        return locations.firstOrNull { it.local.equals("Porto", ignoreCase = true) }
            ?: locations.first()
    }

    private fun retryOrGiveUp(): Result =
        if (runAttemptCount >= MAX_ATTEMPTS) Result.success() else Result.retry()

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    companion object {
        private const val TAG = "DailyRainWorker"
        private const val UNIQUE_PERIODIC = "daily_rain_periodic"
        private const val UNIQUE_CATCH_UP = "daily_rain_catch_up"
        private const val OLD_UNIQUE_NAME_1 = "daily_rain_notification"
        private const val OLD_UNIQUE_NAME_2 = "daily_rain_notification_01h"

        private const val KEY_CATCH_UP = "catch_up"
        private const val MAX_ATTEMPTS = 3

        private const val RAIN_THRESHOLD = 50.0

        private const val RUN_HOUR = 1
        private const val RUN_MINUTE = 0

        fun schedule(context: Context) {
            val workManager = WorkManager.getInstance(context)

            workManager.cancelUniqueWork(OLD_UNIQUE_NAME_1)
            workManager.cancelUniqueWork(OLD_UNIQUE_NAME_2)

            val periodicRequest = PeriodicWorkRequestBuilder<DailyRainWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(millisUntilNextRun(), TimeUnit.MILLISECONDS)
                .setConstraints(networkConstraints())
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )

            val catchUpRequest = OneTimeWorkRequestBuilder<DailyRainWorker>()
                .setInputData(workDataOf(KEY_CATCH_UP to true))
                .setConstraints(networkConstraints())
                .build()
            workManager.enqueueUniqueWork(
                UNIQUE_CATCH_UP,
                ExistingWorkPolicy.KEEP,
                catchUpRequest
            )
        }

        private fun networkConstraints(): Constraints =
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED) // precisa da API do IPMA
                .build()

        private fun hasPassedRunTime(): Boolean {
            val runTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, RUN_HOUR)
                set(Calendar.MINUTE, RUN_MINUTE)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return !Calendar.getInstance().before(runTime)
        }
        
        private fun millisUntilNextRun(): Long {
            val now = Calendar.getInstance()
            val next = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, RUN_HOUR)
                set(Calendar.MINUTE, RUN_MINUTE)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            return next.timeInMillis - now.timeInMillis
        }
    }
}