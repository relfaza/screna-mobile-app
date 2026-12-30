package com.example.healio.data.repository

import com.example.healio.data.AuthRepository
import com.example.healio.data.local.SyncDao
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.AuthResponseDto
import com.example.healio.data.remote.ChangePasswordRequest
import com.example.healio.data.remote.DeleteAccountRequest
import com.example.healio.data.remote.ProfileUpdateRequest
import com.example.healio.data.remote.ShareInfoDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Kontrak data untuk Tab Profil, Pengaturan Aplikasi, Privasi Data (UU PDP), dan Logout (T14).
 */
interface ProfileRepository {
    fun observePendingSyncCount(): Flow<Int>
    suspend fun updateProfile(request: ProfileUpdateRequest)
    suspend fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String)
    suspend fun getActiveShares(): List<ShareInfoDto>
    suspend fun revokeShare(shareId: Long)
    suspend fun revokeAllShares(): Int
    suspend fun deleteAccount(password: String)
    suspend fun syncPendingBeforeLogout(isOnline: Boolean): Boolean
    suspend fun logout()
}

class RemoteProfileRepository(
    private val auth: AuthRepository,
    private val syncDao: SyncDao,
    private val homeRepository: HomeRepository,
) : ProfileRepository {

    override fun observePendingSyncCount(): Flow<Int> = syncDao.observePendingCount()

    override suspend fun updateProfile(request: ProfileUpdateRequest) = withContext(Dispatchers.IO) {
        auth.updateProfile(request)
    }

    override suspend fun changePassword(
        oldPassword: String,
        newPassword: String,
        confirmPassword: String,
    ) = withContext(Dispatchers.IO) {
        try {
            val res = auth.authed {
                changePassword(
                    it,
                    ChangePasswordRequest(
                        passwordLama = oldPassword,
                        passwordBaru = newPassword,
                        konfirmasiPassword = confirmPassword,
                    ),
                )
            }
            // Server mencabut semua sesi lama & mengembalikan token baru agar perangkat aktif tetap masuk.
            if (!res.token.isNullOrBlank() && !res.refreshToken.isNullOrBlank() && res.user != null) {
                auth.applyRotatedSession(
                    AuthResponseDto(
                        token = res.token,
                        user = res.user,
                        refreshToken = res.refreshToken,
                        accessExpiresIn = res.accessExpiresIn,
                    )
                )
            }
            Unit
        } catch (e: ApiException) {
            if (e.status == 404) {
                throw ApiException(
                    404,
                    "Fitur ubah kata sandi memerlukan pembaruan endpoint PATCH /api/users/me/password di server Screna (T22).",
                )
            }
            throw e
        }
    }

    override suspend fun getActiveShares(): List<ShareInfoDto> = withContext(Dispatchers.IO) {
        try {
            auth.authed { allShares(it) }.filter { it.status == "AKTIF" }
        } catch (e: ApiException) {
            if (e.status != 404) throw e
            // Fallback aman bila GET /api/shares belum aktif: kumpulkan izin aktif dari riwayat yang punya activeShares > 0.
            val summaries = auth.authed { screenings(it) }.filter { it.activeShares > 0 }.take(15)
            buildList {
                for (summary in summaries) {
                    val detail = runCatching { auth.authed { screening(it, summary.id) } }.getOrNull() ?: continue
                    addAll(detail.shares.filter { it.status == "AKTIF" })
                }
            }
        }
    }

    override suspend fun revokeShare(shareId: Long) = withContext(Dispatchers.IO) {
        auth.authed { revokeShare(it, shareId) }
        Unit
    }

    override suspend fun revokeAllShares(): Int = withContext(Dispatchers.IO) {
        val currentActive = getActiveShares()
        if (currentActive.isEmpty()) return@withContext 0
        try {
            val res = auth.authed { revokeAllShares(it) }
            res.revokedCount ?: currentActive.size
        } catch (e: ApiException) {
            if (e.status != 404) throw e
            // Fallback bila POST /api/shares/revoke-all (T22) belum dirilis: cabut satu per satu secara terukur.
            var revoked = 0
            for (share in currentActive) {
                runCatching { auth.authed { revokeShare(it, share.id) } }.onSuccess { revoked++ }
            }
            revoked
        }
    }

    override suspend fun deleteAccount(password: String) = withContext(Dispatchers.IO) {
        try {
            auth.authed { deleteAccount(it, DeleteAccountRequest(password = password)) }
        } catch (e: ApiException) {
            if (e.status == 404) {
                throw ApiException(
                    404,
                    "Fitur hapus akun memerlukan pembaruan endpoint DELETE /api/users/me di server Screna (T22).",
                )
            }
            throw e
        }
        // Bersihkan Secure Storage & cache sensitif Room, lalu arahkan ke S2 Login.
        auth.signOut("Akun Anda telah dihapus sesuai permintaan (UU PDP).")
    }

    override suspend fun syncPendingBeforeLogout(isOnline: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isOnline) return@withContext false
        homeRepository.syncAndRefresh(isOnline = true) is HomeSyncOutcome.Synced
    }

    override suspend fun logout() = withContext(Dispatchers.IO) {
        auth.signOut()
    }
}

/** Implementasi Fake in-memory untuk unit test ProfileViewModel (T12, T14). */
class FakeProfileRepository(
    initialPendingSync: Int = 0,
    initialShares: List<ShareInfoDto> = emptyList(),
) : ProfileRepository {

    private val _pending = MutableStateFlow(initialPendingSync)
    private var shares = initialShares.toMutableList()

    var lastProfileUpdate: ProfileUpdateRequest? = null
        private set
    var changePasswordCalls: Int = 0
        private set
    var revokeAllCalls: Int = 0
        private set
    var deleteAccountCalls: Int = 0
        private set
    var logoutCalls: Int = 0
        private set
    var syncBeforeLogoutCalls: Int = 0
        private set
    var nextChangePasswordError: ApiException? = null
    var nextDeleteAccountError: ApiException? = null

    fun setPendingCount(count: Int) {
        _pending.value = count
    }

    override fun observePendingSyncCount(): Flow<Int> = _pending.asStateFlow()

    override suspend fun updateProfile(request: ProfileUpdateRequest) {
        lastProfileUpdate = request
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String) {
        nextChangePasswordError?.let { throw it }
        changePasswordCalls++
    }

    override suspend fun getActiveShares(): List<ShareInfoDto> = shares.filter { it.status == "AKTIF" }

    override suspend fun revokeShare(shareId: Long) {
        shares = shares.map { if (it.id == shareId) it.copy(status = "DICABUT") else it }.toMutableList()
    }

    override suspend fun revokeAllShares(): Int {
        revokeAllCalls++
        val count = shares.count { it.status == "AKTIF" }
        shares = shares.map { it.copy(status = "DICABUT") }.toMutableList()
        return count
    }

    override suspend fun deleteAccount(password: String) {
        nextDeleteAccountError?.let { throw it }
        deleteAccountCalls++
    }

    override suspend fun syncPendingBeforeLogout(isOnline: Boolean): Boolean {
        syncBeforeLogoutCalls++
        if (isOnline) _pending.value = 0
        return isOnline
    }

    override suspend fun logout() {
        logoutCalls++
    }
}
