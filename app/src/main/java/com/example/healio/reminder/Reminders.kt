package com.example.healio.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.healio.MainActivity
import com.example.healio.R
import java.util.concurrent.TimeUnit

const val REMINDER_CHANNEL_ID = "healio_reminder"
private const val REMINDER_TAG = "healio-reminder"
private const val KEY_SESSION_ID = "session_id"
private const val KEY_COMPLAINT = "complaint"

/** Menjadwalkan pengingat cek ulang (T2: 12 jam, T3: 24 jam) via WorkManager. */
class ReminderScheduler(private val context: Context) {
    private fun workName(sessionId: Long) = "healio-reminder-$sessionId"

    fun schedule(sessionId: Long, complaint: String, hours: Long) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(hours, TimeUnit.HOURS)
            .setInputData(workDataOf(KEY_SESSION_ID to sessionId, KEY_COMPLAINT to complaint))
            .addTag(REMINDER_TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(sessionId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(sessionId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(sessionId))
    }

    /** Dipakai saat keluar akun agar pengingat milik akun sebelumnya tidak muncul. */
    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_TAG)
    }

    companion object {
        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Pengingat cek ulang",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = "Pengingat untuk menilai ulang keluhan setelah skrining" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }
        val sessionId = inputData.getLong(KEY_SESSION_ID, 0L)
        val complaint = inputData.getString(KEY_COMPLAINT) ?: "keluhan pencernaan"
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_SESSION_ID, sessionId)
        }
        val pending = PendingIntent.getActivity(
            ctx, sessionId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(ctx, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Waktunya cek ulang keluhan Anda")
            .setContentText("Bagaimana keluhan $complaint Anda sekarang? Lakukan skrining ulang bila belum membaik.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Bagaimana keluhan $complaint Anda sekarang? Lakukan skrining ulang bila belum membaik. " +
                        "Bila muncul tanda bahaya, segera ke IGD atau hubungi 119."
                )
            )
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(sessionId.toInt(), notification)
        return Result.success()
    }
}
