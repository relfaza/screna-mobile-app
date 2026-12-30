package com.example.screna.data.repository

import com.example.screna.data.AuthState
import com.example.screna.data.remote.DoctorDto
import com.example.screna.data.remote.SaveScreeningResponse
import com.example.screna.data.remote.SessionDetailDto
import com.example.screna.data.remote.SessionSummaryDto
import com.example.screna.data.remote.ShareInfoDto
import com.example.screna.data.remote.ShareOptionsDto
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak sesi autentikasi pasien (syarat OOP Repository Pattern PAB — T12).
 * Diimplementasikan oleh [com.example.screna.data.AuthRepository] (produksi) dan Fake untuk pengujian.
 */
interface AuthSessionContract {
    val state: Flow<AuthState>
    suspend fun signOut(message: String? = null)
}

/**
 * Kontrak riwayat skrining & berbagi (syarat OOP Repository Pattern PAB — T12).
 * Diimplementasikan oleh [com.example.screna.data.ScreeningRepository] (produksi) dan Fake untuk pengujian.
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
