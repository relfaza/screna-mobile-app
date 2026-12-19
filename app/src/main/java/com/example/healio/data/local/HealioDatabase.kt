package com.example.healio.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Riwayat skrining yang disimpan di perangkat (hanya dengan persetujuan pengguna). */
@Entity(tableName = "screening_sessions")
data class ScreeningEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val complaintCategory: String,
    val complaintLabel: String,
    val triageCode: String,
    val triageName: String,
    val primaryDiseaseName: String?,
    val isRedFlag: Boolean,
    val kbVersion: Int,
    val durationSeconds: Int,
    val nextCheckAt: Long?,
    /** ScreeningResult lengkap (JSON) — hasil historis tidak berubah walau KB diperbarui. */
    val resultJson: String,
    /** Map kode gejala → jawaban (JSON). */
    val answersJson: String,
)

@Dao
interface ScreeningDao {
    @Query("SELECT * FROM screening_sessions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ScreeningEntity>>

    @Query("SELECT * FROM screening_sessions WHERE id = :id")
    suspend fun get(id: Long): ScreeningEntity?

    @Insert
    suspend fun insert(entity: ScreeningEntity): Long

    @Query("DELETE FROM screening_sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM screening_sessions")
    suspend fun deleteAll()
}

@Database(entities = [ScreeningEntity::class], version = 1, exportSchema = false)
abstract class HealioDatabase : RoomDatabase() {
    abstract fun screeningDao(): ScreeningDao

    companion object {
        fun create(context: Context): HealioDatabase =
            Room.databaseBuilder(context, HealioDatabase::class.java, "healio.db").build()
    }
}
