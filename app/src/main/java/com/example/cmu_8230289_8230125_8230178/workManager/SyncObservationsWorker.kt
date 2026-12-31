package com.example.cmu_8230289_8230125_8230178.WorkManager

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.cmu_8230289_8230125_8230178.data.local.AppDatabase
import com.example.cmu_8230289_8230125_8230178.data.repository.ObservationRepository
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.TimeUnit
import com.example.cmu_8230289_8230125_8230178.notification.NotificationHelper

class SyncObservationsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "doWork iniciado (tentativa $runAttemptCount)")

        if (FirebaseAuth.getInstance().currentUser == null) {
            Log.w(TAG, "Sem utilizador autenticado -> failure")
            return Result.failure()
        }

        val database = AppDatabase.getDatabase(applicationContext)
        val observationDao = database.observationDao()
        val repository = ObservationRepository(observationDao, database.birdDao())

        val pendingBefore = observationDao.getUnsyncedObservations().size
        Log.d(TAG, "Observações por sincronizar: $pendingBefore")
        if (pendingBefore == 0) {
            return Result.success(workDataOf(KEY_SYNCED_COUNT to 0))
        }

        repository.syncUnsyncedObservations()
        val pendingAfter = observationDao.getUnsyncedObservations().size
        Log.d(TAG, "Depois de sincronizar, ficaram por enviar: $pendingAfter")

        val synced = pendingBefore - pendingAfter
        val output = workDataOf(KEY_SYNCED_COUNT to synced)

        if (synced > 0) {
            NotificationHelper.showSyncNotification(applicationContext, synced)
        }

        return when {
            pendingAfter == 0 -> Result.success(output)
            runAttemptCount >= MAX_ATTEMPTS -> Result.failure(output)
            else -> Result.retry() // volta a tentar com backoff exponencial
        }
    }

    companion object {
        const val KEY_SYNCED_COUNT = "synced_count"
        private const val TAG = "SyncWorker"

        private const val UNIQUE_ONE_TIME = "sync_observations_one_time"
        private const val UNIQUE_PERIODIC = "sync_observations_periodic"
        private const val MAX_ATTEMPTS = 5

        fun enqueueOneTime(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()

                val request = OneTimeWorkRequestBuilder<SyncObservationsWorker>()
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .build()

                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    UNIQUE_ONE_TIME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request
                )
            }.onFailure { Log.w(TAG, "Erro ao agendar WorkManager one time: ${it.message}") }
        }

        fun schedulePeriodic(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true) // poupar bateria
                    .build()

                val request = PeriodicWorkRequestBuilder<SyncObservationsWorker>(1, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()

                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }.onFailure { Log.w(TAG, "Erro ao agendar WorkManager periodic: ${it.message}") }
        }
    }
}