package com.example.healio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.healio.BuildConfig

/**
 * Basis data lokal Room v2 untuk cache Stale-While-Revalidate, draf skrining, antrean offline,
 * notifikasi, dan materi edukasi.
 *
 * Keamanan:
 * - Token sesi tetap hanya di DataStore terenkripsi [com.example.healio.data.SecureCipher].
 * - Kolom sensitif PHI (draftPayloadJson, detailJson, payloadJson, pesan notifikasi) dienkripsi per kolom.
 * - Migrasi eksplisit [MIGRATION_1_2] menjaga data lama pasien; fallback destructive hanya aktif di DEBUG.
 */
@Database(
    entities = [
        ScreeningSessionEntity::class,
        PendingSyncEntity::class,
        NotificationEntity::class,
        EducationEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HealioDatabase : RoomDatabase() {
    abstract fun screeningDao(): ScreeningDao
    abstract fun syncDao(): SyncDao
    abstract fun notificationDao(): NotificationDao
    abstract fun educationDao(): EducationDao

    /** Menghapus seluruh data sensitif pasien secara atomik saat sesi berakhir (UU PDP). */
    suspend fun clearSensitiveUserData() {
        withTransaction {
            screeningDao().clearAll()
            syncDao().clearAll()
            notificationDao().clearAll()
        }
    }

    companion object {
        private const val DB_NAME = "healio_cache.db"

        /** Migrasi v1 → v2: tambah kolom detailJson (offline detail) & failedPermanent (anti poison-pill). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE screening_session ADD COLUMN detailJson TEXT")
                db.execSQL("ALTER TABLE pending_sync ADD COLUMN failedPermanent INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): HealioDatabase = Room.databaseBuilder(
            context.applicationContext,
            HealioDatabase::class.java,
            DB_NAME,
        )
            .addMigrations(MIGRATION_1_2)
            .apply {
                if (BuildConfig.DEBUG) fallbackToDestructiveMigration(dropAllTables = true)
            }
            .build()
    }
}
