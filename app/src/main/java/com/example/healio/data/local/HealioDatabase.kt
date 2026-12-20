package com.example.healio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

/**
 * Basis data lokal Room untuk cache Stale-While-Revalidate (S3 Beranda), draf skrining,
 * antrean sinkronisasi offline, notifikasi, dan materi edukasi.
 *
 * Keamanan: token autentikasi TIDAK PERNAH disimpan di sini (tetap di SecureCipher / Keystore),
 * dan data sensitif pasien dibersihkan atomik lewat [clearSensitiveUserData] saat sesi berakhir.
 */
@Database(
    entities = [
        ScreeningSessionEntity::class,
        PendingSyncEntity::class,
        NotificationEntity::class,
        EducationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class HealioDatabase : RoomDatabase() {
    abstract fun screeningDao(): ScreeningDao
    abstract fun syncDao(): SyncDao
    abstract fun notificationDao(): NotificationDao
    abstract fun educationDao(): EducationDao

    /**
     * Menghapus seluruh data sensitif milik pasien saat keluar atau refresh token ditolak (UU PDP),
     * agar tidak terbaca oleh akun lain yang masuk di perangkat yang sama.
     * Cache edukasi publik dipertahankan agar tetap siap offline.
     */
    suspend fun clearSensitiveUserData() {
        withTransaction {
            screeningDao().clearAll()
            syncDao().clearAll()
            notificationDao().clearAll()
        }
    }

    companion object {
        private const val DB_NAME = "healio_cache.db"

        fun create(context: Context): HealioDatabase = Room.databaseBuilder(
            context.applicationContext,
            HealioDatabase::class.java,
            DB_NAME,
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
