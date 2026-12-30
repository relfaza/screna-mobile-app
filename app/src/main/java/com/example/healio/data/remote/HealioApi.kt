package com.example.healio.data.remote

import com.example.healio.BuildConfig
import com.example.healio.data.SettingsRepository
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningResult
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.io.IOException

/*
 * DTO cermin dari healio-web/shared/api.ts. Field opsional dibuat nullable karena Gson tidak memakai
 * nilai default Kotlin, dan Gson tidak mengirim field bernilai null (cocok dengan t.Optional di server).
 */

data class HealthResponseDto(
    val status: String?,
    val service: String?,
    val runtime: String?,
    val db: String?,
    val kbVersion: Int?,
    val time: String?,
)

data class KbVersionDto(
    val version: Int,
    val updatedAt: String?,
    val status: String?,
    val rulesCount: Int?,
)

data class UserProfileDto(
    val id: Long,
    val nama: String,
    val email: String,
    val noHp: String?,
    val peran: String,
    val tahunLahir: Int?,
    val kelompokRentanManual: Boolean,
    val pengingatAktif: Boolean,
    val disclaimerDisetujui: Boolean,
    val disclaimerWaktu: String?,
    val aktif: Boolean?,
    /** YYYY-MM-DD; hanya akun yang mendaftar lewat aplikasi. */
    val tanggalLahir: String?,
    /** L | P */
    val jenisKelamin: String?,
    /** Riwayat alergi makanan/obat opsional (T38 → otomatis mengisi E11 & ringkasan IGD/dokter). */
    val riwayatAlergi: String? = null,
)

/** [refreshToken] dan [accessExpiresIn] (detik) selalu diisi server untuk aplikasi Android. */
data class AuthResponseDto(
    val token: String,
    val user: UserProfileDto,
    val refreshToken: String?,
    val accessExpiresIn: Int?,
)

/** [identitas] berupa email atau nomor HP. */
data class LoginRequest(val identitas: String, val password: String, val aplikasi: String = "android")

data class RefreshRequest(val refreshToken: String)

data class RegisterStartRequest(
    val nama: String,
    val email: String,
    val noHp: String?,
    val tanggalLahir: String,
    val jenisKelamin: String,
    val password: String,
    val konfirmasiPassword: String,
    val setujuKebijakanPrivasi: Boolean,
    val disclaimerDisetujui: Boolean,
)

/** Kode OTP terkirim. [kodeUji] hanya ada pada server mode pengembangan (belum ada layanan email/SMS). */
data class OtpChallengeDto(
    val ref: String,
    val dikirimKe: String,
    val kedaluwarsa: String,
    val kirimUlangDetik: Int,
    val kodeUji: String?,
)

data class OtpVerifyRequest(val ref: String, val kode: String)

data class OtpRefRequest(val ref: String)

data class ForgotPasswordRequest(val identitas: String)

data class ResetPasswordRequest(
    val ref: String,
    val kode: String,
    val passwordBaru: String,
    val konfirmasiPassword: String,
)

data class ConsentRequest(val disclaimerDisetujui: Boolean, val sumber: String = "android")

/** Hanya field yang tidak null yang dikirim; field lain tidak diubah server. */
data class ProfileUpdateRequest(
    val nama: String? = null,
    val noHp: String? = null,
    val tanggalLahir: String? = null,
    val jenisKelamin: String? = null,
    val tahunLahir: Int? = null,
    val kelompokRentanManual: Boolean? = null,
    val pengingatAktif: Boolean? = null,
    val riwayatAlergi: String? = null,
)

data class ChangePasswordRequest(
    val passwordLama: String,
    val passwordBaru: String,
    val konfirmasiPassword: String,
)

/** Respons rotasi token saat ubah sandi (server mencabut sesi lama & menerbitkan token baru untuk perangkat ini). */
data class ChangePasswordResponseDto(
    val ok: Boolean,
    val token: String? = null,
    val refreshToken: String? = null,
    val accessExpiresIn: Int? = null,
    val user: UserProfileDto? = null,
)

data class DeleteAccountRequest(val password: String)

data class RawAnswerMetaDto(
    val label: String,
    val cfUser: Double,
)

data class SuspectedCfMetaDto(
    val code: String,
    val name: String,
    val cf: Double,
)

/** Metadata klinis lengkap K4/K5/K6/K10/K13 yang disinkronkan ke dasbor Pakar (cermin shared/api.ts). */
data class ScreeningClinicalMetadataDto(
    /** "SELF" | "FAMILY" */
    val subjectType: String? = null,
    val subjectLabel: String? = null,
    val subjectAge: Int? = null,
    /** "L" | "P" | null */
    val subjectGender: String? = null,
    val hasDrugRiskFactor: Boolean? = null,
    val triggers: List<String>? = null,
    val rawAnswers: Map<String, RawAnswerMetaDto>? = null,
    val cfFinal: Double? = null,
    val suspectedCf: List<SuspectedCfMetaDto>? = null,
    val skippedAfterRedFlag: Boolean? = null,
)

data class SaveScreeningRequest(
    val complaintCategory: String,
    val answers: Map<String, Boolean>,
    val durationDays: Int,
    val isVulnerable: Boolean,
    val hasAlarmSigns: Boolean,
    val durationSeconds: Int,
    val consent: Boolean,
    /** UUID klien untuk idempotensi sinkronisasi offline (T23); null tidak dikirim Gson. */
    val clientUuid: String? = null,
    /** Lokasi nyeri perut (Jalur D) untuk ringkasan IGD & Pakar. */
    val painLocation: String? = null,
    /** Jam makan/minum terakhir (E09, konteks IGD). */
    val lastMealTime: String? = null,
    /** Keluhan tambahan opsional (K13). */
    val secondaryComplaintCategory: String? = null,
    /** Metadata klinis K4/K5/K6/K10/K13 (subjek, pemicu, CF, jawaban mentah, status K6). */
    val clinicalMetadata: ScreeningClinicalMetadataDto? = null,
)

data class SaveScreeningResponse(val id: Long, val result: ScreeningResult)

data class SessionSummaryDto(
    val id: Long,
    val createdAt: String,
    val keluhanUtama: String,
    val triageCode: String,
    val triageName: String,
    val triageColor: String?,
    val isRedFlag: Boolean,
    val dugaanUtama: String?,
    val dugaanUtamaNama: String?,
    val kbVersion: Int,
    val nextCheckAt: String?,
    val activeShares: Int,
)

data class SessionAnswerDto(val code: String, val label: String, val answer: Boolean, val isRedFlag: Boolean)

data class ShareOptionsDto(val jawaban: Boolean, val jejakAturan: Boolean, val konteks: Boolean)

data class ShareInfoDto(
    val id: Long,
    val sessionId: Long,
    val token: String,
    /** AKTIF | KEDALUWARSA | DICABUT */
    val status: String,
    val doctorId: Long?,
    val doctorName: String?,
    val options: ShareOptionsDto,
    val durasiHari: Int,
    val createdAt: String,
    val expiresAt: String,
    val revokedAt: String?,
    val lastOpenedAt: String?,
    val openCount: Int,
    val doctorNote: String?,
    val doctorNoteAt: String?,
)

data class SessionDetailDto(
    val summary: SessionSummaryDto,
    val result: ScreeningResult,
    val answers: List<SessionAnswerDto>,
    val durationSeconds: Int,
    val shares: List<ShareInfoDto>,
)

data class DoctorDto(val id: Long, val nama: String, val spesialisasi: String?, val instansi: String?)

data class CreateShareRequest(
    val sessionId: Long,
    val doctorId: Long?,
    val options: ShareOptionsDto,
    val durasiHari: Int,
    val consent: Boolean,
)

data class OkResponse(val ok: Boolean)

data class RevokeAllSharesResponseDto(
    val ok: Boolean,
    val revokedCount: Int? = null,
)

/** Item notifikasi pasien (catatan ahli pakar atau pengingat kontrol). */
data class NotificationDto(
    val id: Long,
    /** DOCTOR_NOTE | REMINDER | SYSTEM */
    val tipe: String?,
    val judul: String?,
    val pesan: String?,
    val sessionId: Long?,
    val dibaca: Boolean?,
    val createdAt: String?,
)

data class HomeNotificationsDto(
    val unreadCount: Int?,
    val items: List<NotificationDto>?,
)

data class HomeEducationDto(
    val code: String,
    val judul: String?,
    val ringkasan: String?,
    val triageRange: String?,
    val doList: List<String>?,
    val avoidList: List<String>?,
    val seeDoctorList: List<String>?,
)

/** Respons agregat Beranda (GET /api/home, T23). */
data class HomeResponseDto(
    val profil: UserProfileDto?,
    val notifikasi: HomeNotificationsDto?,
    val sesiTerakhir: SessionSummaryDto?,
    val edukasi: List<HomeEducationDto>?,
    val versiKb: Int?,
    val versiKbUpdatedAt: String? = null,
)

/** Server Healio (Elysia): basis pengetahuan publik + API pasien yang memerlukan token. */
interface HealioApi {
    @GET("api/health")
    suspend fun health(): HealthResponseDto

    @GET("kb/version.json")
    suspend fun version(): KbVersionDto

    @GET("kb/knowledge_base.json")
    suspend fun knowledgeBase(): KnowledgeBase

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponseDto

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthResponseDto

    @POST("api/auth/logout")
    suspend fun logout(@Body body: RefreshRequest): OkResponse

    @POST("api/auth/register/start")
    suspend fun registerStart(@Body body: RegisterStartRequest): OtpChallengeDto

    @POST("api/auth/register/verify")
    suspend fun registerVerify(@Body body: OtpVerifyRequest): AuthResponseDto

    @POST("api/auth/otp/resend")
    suspend fun resendOtp(@Body body: OtpRefRequest): OtpChallengeDto

    @POST("api/auth/password/forgot")
    suspend fun forgotPassword(@Body body: ForgotPasswordRequest): OtpChallengeDto

    @POST("api/auth/password/reset")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): OkResponse

    @GET("api/auth/me")
    suspend fun me(@Header("Authorization") auth: String): UserProfileDto

    @GET("api/home")
    suspend fun home(@Header("Authorization") auth: String): HomeResponseDto

    @GET("api/notifications")
    suspend fun notifications(@Header("Authorization") auth: String): List<NotificationDto>

    @PATCH("api/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") auth: String,
        @Path("id") id: Long,
    ): OkResponse

    @POST("api/users/me/consent")
    suspend fun consent(@Header("Authorization") auth: String, @Body body: ConsentRequest): UserProfileDto

    @PATCH("api/users/me")
    suspend fun updateProfile(@Header("Authorization") auth: String, @Body body: ProfileUpdateRequest): UserProfileDto

    @PATCH("api/users/me/password")
    suspend fun changePassword(@Header("Authorization") auth: String, @Body body: ChangePasswordRequest): ChangePasswordResponseDto

    @HTTP(method = "DELETE", path = "api/users/me", hasBody = true)
    suspend fun deleteAccount(@Header("Authorization") auth: String, @Body body: DeleteAccountRequest): OkResponse

    @POST("api/screenings")
    suspend fun saveScreening(@Header("Authorization") auth: String, @Body body: SaveScreeningRequest): SaveScreeningResponse

    @GET("api/screenings")
    suspend fun screenings(@Header("Authorization") auth: String): List<SessionSummaryDto>

    @GET("api/screenings/{id}")
    suspend fun screening(@Header("Authorization") auth: String, @Path("id") id: Long): SessionDetailDto

    @DELETE("api/screenings/{id}")
    suspend fun deleteScreening(@Header("Authorization") auth: String, @Path("id") id: Long): OkResponse

    @GET("api/doctors")
    suspend fun doctors(@Header("Authorization") auth: String): List<DoctorDto>

    @GET("api/shares")
    suspend fun allShares(@Header("Authorization") auth: String): List<ShareInfoDto>

    @POST("api/shares")
    suspend fun createShare(@Header("Authorization") auth: String, @Body body: CreateShareRequest): ShareInfoDto

    @POST("api/shares/{id}/revoke")
    suspend fun revokeShare(@Header("Authorization") auth: String, @Path("id") id: Long): ShareInfoDto

    @POST("api/shares/revoke-all")
    suspend fun revokeAllShares(@Header("Authorization") auth: String): RevokeAllSharesResponseDto

    companion object {
        /** Shared OkHttpClient singleton dengan timeout eksplisit (hemat thread & connection pool). */
        val sharedHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

        fun normalizeBaseUrl(raw: String, allowCleartext: Boolean = BuildConfig.DEBUG): String {
            val trimmed = raw.trim()
            require(trimmed.isNotEmpty()) { "Alamat server tidak boleh kosong." }
            val withScheme = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> {
                    if (!allowCleartext) throw IllegalArgumentException("Rilis mewajibkan koneksi HTTPS.")
                    trimmed
                }
                else -> if (allowCleartext) "http://$trimmed" else "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

        fun create(
            baseUrl: String,
            gson: Gson,
            httpClient: OkHttpClient = sharedHttpClient,
        ): HealioApi = Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(baseUrl))
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(HealioApi::class.java)
    }
}

/**
 * Galat yang aman ditampilkan ke pengguna; [status] null berarti tidak ada respons server.
 * [fields] berisi pesan per kolom formulir; [retryAfterSeconds] diisi saat dibatasi (penguncian / jeda kirim ulang).
 */
class ApiException(
    val status: Int?,
    message: String,
    val fields: Map<String, String> = emptyMap(),
    val retryAfterSeconds: Int? = null,
) : Exception(message) {
    val isNetwork: Boolean get() = status == null
}

const val NETWORK_ERROR_MESSAGE =
    "Tidak dapat terhubung ke server Screna. Periksa koneksi internet, lalu coba lagi."

/** Membuat klien sesuai alamat server di pengaturan dan menerjemahkan galat HTTP ke [ApiException]. */
class HealioClient(private val settings: SettingsRepository, private val gson: Gson) {
    @Volatile private var cached: Pair<String, HealioApi>? = null

    suspend fun api(): HealioApi {
        val url = HealioApi.normalizeBaseUrl(settings.settings.first().serverUrl)
        cached?.takeIf { it.first == url }?.let { return it.second }
        return HealioApi.create(url, gson).also { cached = url to it }
    }

    /** Panggilan mentah; penyegaran token akses saat 401 ditangani [com.example.healio.data.AuthRepository.authed]. */
    suspend fun <T> call(block: suspend HealioApi.() -> T): T {
        val api = try {
            api()
        } catch (e: IllegalArgumentException) {
            throw ApiException(null, "Alamat server Screna tidak valid. Periksa alamat server di layar masuk.")
        }
        return try {
            api.block()
        } catch (e: HttpException) {
            throw toApiException(e)
        } catch (e: IOException) {
            throw ApiException(null, NETWORK_ERROR_MESSAGE)
        } catch (e: com.google.gson.JsonParseException) {
            throw ApiException(null, "Respons server tidak dapat dibaca. Pastikan alamat server Screna benar.")
        }
    }

    private fun toApiException(e: HttpException): ApiException {
        val body = runCatching {
            e.response()?.errorBody()?.string()?.let { gson.fromJson(it, JsonObject::class.java) }
        }.getOrNull()
        val fromBody = runCatching { body?.get("error")?.takeIf { it.isJsonPrimitive }?.asString }.getOrNull()
        val detail = runCatching { body?.getAsJsonObject("detail") }.getOrNull()
        val fields = runCatching {
            detail?.getAsJsonObject("fields")?.entrySet()
                ?.filter { it.value.isJsonPrimitive }
                ?.associate { it.key to it.value.asString }
        }.getOrNull().orEmpty()
        val retryAfter = runCatching { detail?.get("retryAfterSeconds")?.asInt }.getOrNull()
        return ApiException(e.code(), fromBody ?: defaultMessage(e.code()), fields, retryAfter)
    }

    private fun defaultMessage(code: Int): String {
        return when (code) {
            401 -> "Sesi Anda berakhir. Silakan masuk kembali."
            403 -> "Anda tidak memiliki akses untuk tindakan ini."
            404 -> "Data tidak ditemukan di server."
            in 500..599 -> "Server Screna sedang bermasalah. Coba lagi beberapa saat lagi."
            else -> "Permintaan ditolak server (kode $code)."
        }
    }
}
