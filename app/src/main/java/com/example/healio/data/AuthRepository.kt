package com.example.healio.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.AuthResponseDto
import com.example.healio.data.remote.ConsentRequest
import com.example.healio.data.remote.ForgotPasswordRequest
import com.example.healio.data.remote.HealioApi
import com.example.healio.data.remote.HealioClient
import com.example.healio.data.remote.LoginRequest
import com.example.healio.data.remote.OtpChallengeDto
import com.example.healio.data.remote.OtpRefRequest
import com.example.healio.data.remote.OtpVerifyRequest
import com.example.healio.data.remote.ProfileUpdateRequest
import com.example.healio.data.remote.RefreshRequest
import com.example.healio.data.remote.RegisterStartRequest
import com.example.healio.data.remote.ResetPasswordRequest
import com.example.healio.data.remote.UserProfileDto
import com.example.healio.data.repository.AuthSessionContract
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private val Context.authStore by preferencesDataStore(name = "healio_auth")

data class Session(
    val token: String,
    val refreshToken: String,
    /** Waktu kedaluwarsa token akses (epoch ms). */
    val accessExpiresAt: Long,
    val user: UserProfileDto,
) {
    val bearer: String get() = "Bearer $token"
}

sealed interface AuthState {
    /** [message] menjelaskan kenapa pengguna keluar (mis. sesi berakhir), bila ada. */
    data class SignedOut(val message: String?) : AuthState
    data class SignedIn(val session: Session) : AuthState
}

/** Hasil pemeriksaan sesi di splash screen. */
enum class BootResult { NO_SESSION, SIGNED_IN, OFFLINE_SESSION, EXPIRED }

const val STAFF_ACCOUNT_MESSAGE =
    "Akun ini akun staf (pakar atau admin). Aplikasi Android khusus pasien, silakan masuk lewat portal web Screna."
const val SESSION_ENDED_MESSAGE = "Sesi Anda berakhir. Silakan masuk kembali."

/** Token akses dianggap habis sedikit lebih awal agar tidak kedaluwarsa di tengah permintaan. */
private const val EXPIRY_MARGIN_MS = 60_000L

/**
 * Sesi masuk pasien: token akses (30 menit) + refresh token (30 hari, dirotasi server) yang disimpan
 * terenkripsi lewat [SecureCipher]. Panggilan berautentikasi memakai [authed], yang menyegarkan token
 * akses sekali bila server menjawab 401 dan mengakhiri sesi bila penyegaran juga ditolak.
 */
class AuthRepository(
    private val context: Context,
    private val gson: Gson,
    private val client: HealioClient,
    private val settings: SettingsRepository,
) : AuthSessionContract {
    private object Keys {
        val access = stringPreferencesKey("access_enc")
        val refresh = stringPreferencesKey("refresh_enc")
        val accessExpiresAt = longPreferencesKey("access_expires_at")
        val user = stringPreferencesKey("user_enc")
        /** Kunci versi 3.0.0 (token tunggal, tidak terenkripsi): dihapus saat pertama dibuka. */
        val legacyToken = stringPreferencesKey("token")
    }

    /** Dipanggil saat sesi berakhir (keluar / ditolak server), mis. untuk membatalkan pengingat. */
    var onSessionEnded: (suspend () -> Unit)? = null

    private val notice = MutableStateFlow<String?>(null)
    private val refreshLock = Mutex()

    /**
     * Cache sesi di memori (PERF-03): menghindari 3x dekripsi Android Keystore AES-GCM
     * dan parsing Gson berulang pada setiap panggilan API [current]/[authed].
     */
    @Volatile
    private var cachedSession: Session? = null

    @Volatile
    private var cacheInitialized: Boolean = false

    override val state: Flow<AuthState> = combine(
        context.authStore.data.map { readSession(it) }.distinctUntilChanged(),
        notice,
    ) { session, message ->
        session?.let { AuthState.SignedIn(it) } ?: AuthState.SignedOut(message)
    }.flowOn(Dispatchers.Default)

    private fun readSession(p: Preferences): Session? {
        val token = p[Keys.access]?.let(SecureCipher::decrypt)
        val refresh = if (token != null) p[Keys.refresh]?.let(SecureCipher::decrypt) else null
        val user = if (refresh != null) {
            p[Keys.user]?.let(SecureCipher::decrypt)
                ?.let { runCatching { gson.fromJson(it, UserProfileDto::class.java) }.getOrNull() }
        } else {
            null
        }
        val session = if (token != null && refresh != null && user != null) {
            Session(token, refresh, p[Keys.accessExpiresAt] ?: 0L, user)
        } else {
            null
        }
        cachedSession = session
        cacheInitialized = true
        return session
    }

    suspend fun current(): Session? {
        if (cacheInitialized) return cachedSession
        return (state.first() as? AuthState.SignedIn)?.session
    }

    private suspend fun requireSession(): Session = current() ?: throw ApiException(401, "Silakan masuk terlebih dahulu.")

    // ------------------------------------------------------------ splash

    /**
     * Splash: token ada di Secure Storage? → token akses masih berlaku, atau refresh berhasil? → Beranda.
     * Refresh ditolak server → token lokal dihapus (wajib masuk ulang). Tanpa koneksi, sesi tetap dipakai
     * (skrining berjalan offline) dan diperiksa lagi saat ada koneksi.
     */
    suspend fun bootstrap(online: Boolean): BootResult {
        val prefs = context.authStore.data.first()
        if (prefs[Keys.legacyToken] != null) context.authStore.edit { it.clear() }
        val session = readSession(context.authStore.data.first())
        if (session == null) {
            // Data rusak / kunci Keystore hilang: bersihkan sisa token yang tidak bisa dibaca.
            if (prefs[Keys.access] != null) context.authStore.edit { it.clear() }
            return BootResult.NO_SESSION
        }
        if (!session.accessExpired()) return BootResult.SIGNED_IN
        if (!online) return BootResult.OFFLINE_SESSION
        return try {
            refreshSession(session)
            BootResult.SIGNED_IN
        } catch (e: ApiException) {
            if (e.isNetwork) BootResult.OFFLINE_SESSION else BootResult.EXPIRED
        }
    }

    private fun Session.accessExpired() = accessExpiresAt - System.currentTimeMillis() < EXPIRY_MARGIN_MS

    // ------------------------------------------------------------ masuk & daftar

    suspend fun login(identitas: String, password: String) {
        store(client.call { login(LoginRequest(identitas.trim(), password)) })
        recordInitialConsent()
    }

    /** Langkah 1 pendaftaran: validasi formulir di server lalu kirim OTP ke email. */
    suspend fun startRegistration(request: RegisterStartRequest): OtpChallengeDto =
        client.call { registerStart(request) }

    /** Langkah 2: OTP benar → akun pasien dibuat dan langsung masuk. */
    suspend fun verifyRegistration(ref: String, kode: String) {
        store(client.call { registerVerify(OtpVerifyRequest(ref, kode.trim())) })
        recordInitialConsent()
    }

    /** Disclaimer awal disetujui di perangkat → dicatat juga di akun bila belum (mis. akun lama). */
    private suspend fun recordInitialConsent() {
        val user = current()?.user ?: return
        if (!user.disclaimerDisetujui && settings.settings.first().initialDisclaimerAt != null) {
            runCatching { acceptDisclaimer() }
        }
    }

    suspend fun resendOtp(ref: String): OtpChallengeDto = client.call { resendOtp(OtpRefRequest(ref)) }

    suspend fun forgotPassword(identitas: String): OtpChallengeDto =
        client.call { forgotPassword(ForgotPasswordRequest(identitas.trim())) }

    /** Sandi baru disimpan dan semua sesi lama dicabut server; pengguna lalu masuk dengan sandi baru. */
    suspend fun resetPassword(ref: String, kode: String, passwordBaru: String, konfirmasi: String) {
        client.call { resetPassword(ResetPasswordRequest(ref, kode.trim(), passwordBaru, konfirmasi)) }
    }

    // ------------------------------------------------------------ panggilan berautentikasi

    /** Menjalankan panggilan API dengan token akses yang berlaku; disegarkan otomatis bila perlu. */
    suspend fun <T> authed(block: suspend HealioApi.(bearer: String) -> T): T {
        var session = requireSession()
        if (session.accessExpired()) session = refreshSession(session)
        return try {
            client.call { block(session.bearer) }
        } catch (e: ApiException) {
            if (e.status != 401) throw e
            val renewed = refreshSession(session)
            try {
                client.call { block(renewed.bearer) }
            } catch (again: ApiException) {
                if (again.status == 401) endSession(SESSION_ENDED_MESSAGE)
                throw again
            }
        }
    }

    /**
     * Rotasi refresh token. Bila beberapa panggilan gagal bersamaan, hanya satu yang menyegarkan;
     * yang lain memakai sesi baru tersebut.
     */
    private suspend fun refreshSession(stale: Session): Session = refreshLock.withLock {
        val now = current() ?: throw ApiException(401, SESSION_ENDED_MESSAGE)
        if (now.token != stale.token && !now.accessExpired()) return@withLock now
        try {
            store(client.call { refresh(RefreshRequest(now.refreshToken)) })
            current() ?: throw ApiException(401, SESSION_ENDED_MESSAGE)
        } catch (e: ApiException) {
            // Refresh ditolak (kedaluwarsa, dicabut, akun nonaktif) → hapus token lokal, wajib masuk ulang.
            if (!e.isNetwork) {
                endSession(SESSION_ENDED_MESSAGE)
                throw ApiException(401, SESSION_ENDED_MESSAGE)
            }
            throw e
        }
    }

    /** Mencatat persetujuan "bukan alat diagnosis" di server (dengan waktu dan log audit). */
    suspend fun acceptDisclaimer() {
        storeUser(authed { consent(it, ConsentRequest(disclaimerDisetujui = true)) })
    }

    /** Memperbarui profil dari server; sekaligus memastikan akun masih aktif dan masih akun pasien. */
    suspend fun refreshProfile() {
        if (current() == null) return
        val remote = authed { me(it) }
        val localAllergy = cachedSession?.user?.takeIf { it.id == remote.id }?.riwayatAlergi
        storeUser(if (remote.riwayatAlergi == null && localAllergy != null) remote.copy(riwayatAlergi = localAllergy) else remote)
    }

    /** Memperbarui profil tersimpan dari respons agregat (mis. GET /api/home) dengan tetap menjaga role guard pasien. */
    suspend fun updateCachedUser(user: UserProfileDto) {
        if (current() == null) return
        val localAllergy = cachedSession?.user?.takeIf { it.id == user.id }?.riwayatAlergi
        storeUser(if (user.riwayatAlergi == null && localAllergy != null) user.copy(riwayatAlergi = localAllergy) else user)
    }

    suspend fun updateProfile(request: ProfileUpdateRequest) {
        val remote = authed { updateProfile(it, request) }
        // T38 backward-compatibility: bila server v1 belum mengembalikan kolom riwayat_alergi,
        // tetap simpan terenkripsi di sesi lokal (ikut terhapus otomatis saat logout/hapus akun).
        val merged = when {
            request.riwayatAlergi != null && remote.riwayatAlergi == null ->
                remote.copy(riwayatAlergi = request.riwayatAlergi.trim().ifEmpty { null })
            request.riwayatAlergi == null && remote.riwayatAlergi == null -> {
                val localAllergy = cachedSession?.user?.takeIf { it.id == remote.id }?.riwayatAlergi
                if (localAllergy != null) remote.copy(riwayatAlergi = localAllergy) else remote
            }
            else -> remote
        }
        storeUser(merged)
    }

    /** Memperbarui token akses & refresh terenkripsi setelah server merotasi sesi (mis. ubah kata sandi). */
    suspend fun applyRotatedSession(response: AuthResponseDto) {
        store(response)
    }

    /** Keluar: token lokal dihapus lebih dulu, lalu refresh token dicabut di server (bila terhubung). */
    override suspend fun signOut(message: String?) {
        val refresh = current()?.refreshToken
        endSession(message)
        if (refresh != null) {
            withTimeoutOrNull(5_000) { runCatching { client.call { logout(RefreshRequest(refresh)) } } }
        }
    }

    private suspend fun endSession(message: String?) {
        cachedSession = null
        cacheInitialized = true
        notice.value = message
        context.authStore.edit { it.clear() }
        onSessionEnded?.invoke()
    }

    private suspend fun store(response: AuthResponseDto) {
        if (response.user.peran != "pasien") throw ApiException(403, STAFF_ACCOUNT_MESSAGE)
        val refresh = response.refreshToken ?: throw ApiException(null, "Versi server Screna terlalu lama untuk aplikasi ini. Perbarui server.")
        notice.value = null
        val expiresAt = System.currentTimeMillis() + (response.accessExpiresIn ?: 1800) * 1000L
        context.authStore.edit {
            it[Keys.access] = SecureCipher.encrypt(response.token)
            it[Keys.refresh] = SecureCipher.encrypt(refresh)
            it[Keys.accessExpiresAt] = expiresAt
            it[Keys.user] = SecureCipher.encrypt(gson.toJson(response.user))
        }
        cachedSession = Session(response.token, refresh, expiresAt, response.user)
        cacheInitialized = true
    }

    private suspend fun storeUser(user: UserProfileDto) {
        if (user.peran != "pasien") {
            signOut(STAFF_ACCOUNT_MESSAGE)
            return
        }
        context.authStore.edit { it[Keys.user] = SecureCipher.encrypt(gson.toJson(user)) }
        cachedSession = cachedSession?.copy(user = user)
    }
}
