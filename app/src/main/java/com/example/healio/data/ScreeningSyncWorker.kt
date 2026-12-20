package com.example.healio.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.healio.HealioApplication
import com.example.healio.data.repository.HomeSyncOutcome
import java.util.concurrent.TimeUnit

/**
 * Background Sync Worker (Non-Blocking) sesuai diagram Core Screening:
 * Mengirim antrean pending_sync secara idempoten (clientUuid) saat perangkat tersambung ke internet,
 * dengan exponential backoff bila server sedang tidak tersedia.
 */
class ScreeningSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as HealioApplication).container
        val outcome = container.home.syncAndRefresh(isOnline = container.networkMonitor.isOnline())
        return when (outcome) {
            is HomeSyncOutcome.Synced, HomeSyncOutcome.SessionExpired, HomeSyncOutcome.SkippedBusy -> Result.success()
            is HomeSyncOutcome.OfflineOrError -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "healio_pending_screening_sync"
        private const val MAX_RETRIES = 5

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<ScreeningSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
