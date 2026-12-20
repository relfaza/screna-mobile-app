package com.example.healio.data.repository

import com.example.healio.data.AuthState
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.remote.SaveScreeningResponse
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.data.remote.SessionSummaryDto
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak sesi autentikasi pasien (syarat OOP Repository Pattern PAB — T12).
 * Diimplementasikan oleh [com.example.healio.data.AuthRepository] (produksi) dan Fake untuk pengujian.
 */
interface AuthSessionContract {
    val state: Flow<AuthState>
    suspend fun signOut(message: String? = null)
}

/**
 * Kontrak riwayat skrining & berbagi (syarat OOP Repository Pattern PAB — T12).
 * Diimplementasikan oleh [com.example.healio.data.ScreeningRepository] (produksi) dan Fake untuk pengujian.
 */
interface ScreeningRepositoryContract {
    suspend fun history(): List<SessionSummaryDto>
    suspend fun detail(id: Long): SessionDetailDto
    suspend fun save(
        category: String,
        answers: Map<String, Boolean>,
        durationDays: Int,
        isVulnerable: Boolean,
        hasAlarmSigns: Boolean,
        durationSeconds: Int,
    ): SaveScreeningResponse
    suspend fun delete(id: Long)
    suspend fun doctors(): List<DoctorDto>
    suspend fun share(sessionId: Long, doctorId: Long?, options: ShareOptionsDto, days: Int): ShareInfoDto
    suspend fun revokeShare(shareId: Long): ShareInfoDto
}
