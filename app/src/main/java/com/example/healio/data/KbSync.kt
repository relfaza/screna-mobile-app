package com.example.healio.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.healio.HealioApplication
import java.util.concurrent.TimeUnit

/** Jarak minimum antar-sinkronisasi otomatis saat aplikasi dibuka (1 menit agar pembaruan dokter cepat masuk). */
const val KB_AUTO_SYNC_INTERVAL_MS = 60_000L

/** Sinkronisasi basis pengetahuan di latar belakang setiap 12 jam bila ada koneksi. */
object KbSyncScheduler {
    private const val WORK_NAME = "healio-kb-sync"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<KbSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class KbSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as HealioApplication).container
        return when (container.syncKnowledgeBase()) {
            is SyncResult.Failed -> Result.retry()
            else -> Result.success()
        }
    }
}
