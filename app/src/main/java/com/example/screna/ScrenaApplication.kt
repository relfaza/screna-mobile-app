package com.example.screna

import android.app.Application
import com.example.screna.data.AndroidNetworkMonitor
import com.example.screna.data.AuthRepository
import com.example.screna.data.KbSyncScheduler
import com.example.screna.data.KnowledgeBaseRepository
import com.example.screna.data.NetworkMonitor
import com.example.screna.data.ScreeningRepository
import com.example.screna.data.SettingsRepository
import com.example.screna.data.SyncResult
import com.example.screna.data.local.ScrenaDatabase
import com.example.screna.data.location.AndroidLocationGateway
import com.example.screna.data.location.LocationGateway
import com.example.screna.data.location.OsmMapTileLoader
import com.example.screna.data.observability.NoOpPushNotificationRegistrar
import com.example.screna.data.observability.PushNotificationRegistrar
import com.example.screna.data.remote.ScrenaApi
import com.example.screna.data.remote.ScrenaClient
import com.example.screna.ui.result.ScreeningPdfExporter
import com.example.screna.data.repository.AuthGateway
import com.example.screna.data.repository.HistoryRepository
import com.example.screna.data.repository.HomeRepository
import com.example.screna.data.repository.OfflineFirstHistoryRepository
import com.example.screna.data.repository.OfflineFirstHomeRepository
import com.example.screna.data.repository.ProfileRepository
import com.example.screna.data.repository.RemoteAuthGateway
import com.example.screna.data.repository.RemoteProfileRepository
import com.example.screna.data.repository.RoomScreeningSessionStore
import com.example.screna.data.repository.ScreeningSessionStore
import com.example.screna.domain.engine.ScreeningSubject
import com.example.screna.reminder.ReminderScheduler
import com.google.gson.Gson
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.Period

/** Kontainer dependensi manual berbasis kontrak interface (tanpa framework DI eksternal). */
class AppContainer(app: Application) {
    val gson = Gson()
    val settings = SettingsRepository(app)
    val database = ScrenaDatabase.create(app)
    val networkMonitor: NetworkMonitor = AndroidNetworkMonitor(app)
    val knowledgeBase = KnowledgeBaseRepository(app, gson)
    val reminders = ReminderScheduler(app)
    val client = ScrenaClient(settings, gson)
    val auth = AuthRepository(app, gson, client, settings)
    val authGateway: AuthGateway = RemoteAuthGateway(auth)
    val screenings = ScreeningRepository(auth, reminders, database.screeningDao(), database)
    val screeningStore: ScreeningSessionStore = RoomScreeningSessionStore(
        context = app,
        database = database,
        auth = auth,
        reminders = reminders,
        networkMonitor = networkMonitor,
        gson = gson,
    )
    val home: HomeRepository = OfflineFirstHomeRepository(
        database = database,
        auth = auth,
        knowledgeBase = knowledgeBase,
        gson = gson,
        onSyncKnowledgeBase = ::syncKnowledgeBase,
    )
    val history: HistoryRepository = OfflineFirstHistoryRepository(
        screeningDao = database.screeningDao(),
        screeningRepository = screenings,
        homeRepository = home,
        gson = gson,
    )
    val pushRegistrar: PushNotificationRegistrar = NoOpPushNotificationRegistrar()
    val locationGateway: LocationGateway = AndroidLocationGateway(app)
    val mapTileLoader: OsmMapTileLoader = OsmMapTileLoader(ScrenaApi.sharedHttpClient)
    val profile: ProfileRepository = RemoteProfileRepository(
        auth = auth,
        syncDao = database.syncDao(),
        homeRepository = home,
    )

    init {
        // Sesi berakhir (keluar, refresh ditolak, akun nonaktif):
        // batalkan pengingat, cabut registrasi push, hapus cache sensitif Room & PDF cache (UU PDP / MASVS-STORAGE).
        auth.onSessionEnded = {
            reminders.cancelAll()
            runCatching { pushRegistrar.unregisterCurrentDevice() }
            database.clearSensitiveUserData()
            ScreeningPdfExporter.clearCachedPdfs(app)
        }
    }

    suspend fun signOut(message: String? = null) = auth.signOut(message)

    /** Profil default "Diri sendiri" dari akun pasien aktif untuk S4 (T09, T38). */
    data class SelfProfileDefaults(
        val subject: ScreeningSubject = ScreeningSubject(),
        val isVulnerableManual: Boolean = false,
        val allergyNote: String? = null,
    )

    /** Menghitung profil subjek "Diri sendiri" + F02 + riwayat alergi E11 dari akun pasien aktif (T09, T38). */
    suspend fun loadSelfSubjectProfile(): SelfProfileDefaults {
        val user = auth.current()?.user ?: return SelfProfileDefaults()
        val age = user.tanggalLahir?.let { raw ->
            runCatching { Period.between(LocalDate.parse(raw), LocalDate.now()).years.coerceIn(0, 120) }.getOrNull()
        } ?: user.tahunLahir?.let { year ->
            (LocalDate.now().year - year).coerceIn(0, 120)
        }
        val subject = ScreeningSubject(
            isSelf = true,
            label = user.nama.ifBlank { "Diri sendiri" },
            ageYears = age,
            gender = user.jenisKelamin,
        )
        return SelfProfileDefaults(
            subject = subject,
            isVulnerableManual = user.kelompokRentanManual,
            allergyNote = user.riwayatAlergi?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    data class ServerHealthCheck(
        val ok: Boolean,
        val message: String,
        val kbVersion: Int? = null,
    )

    /** Menguji koneksi server Screna melalui endpoint ringan GET /api/health dengan timeout cepat 5 detik. */
    suspend fun testServerConnection(rawUrl: String): ServerHealthCheck = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val normalized = ScrenaApi.normalizeBaseUrl(rawUrl)
            val probeClient = ScrenaApi.sharedHttpClient.newBuilder()
                .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .callTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val api = ScrenaApi.create(normalized, gson, probeClient)
            val health = api.health()
            val vText = health.kbVersion?.let { " - Basis pengetahuan v$it" }.orEmpty()
            ServerHealthCheck(
                ok = true,
                message = "Terhubung ke server Screna$vText.",
                kbVersion = health.kbVersion,
            )
        } catch (e: IllegalArgumentException) {
            ServerHealthCheck(ok = false, message = e.message ?: "Alamat server tidak valid.")
        } catch (e: Exception) {
            val hint = if (rawUrl.contains("10.0.2.2") && !com.example.screna.data.isAndroidEmulator()) {
                " Kamu memakai HP fisik: pilih mode Kabel USB (http://127.0.0.1:3000/) bukan 10.0.2.2."
            } else {
                " Pastikan server menyala, adb reverse aktif (kabel USB), atau HP satu Wi-Fi dengan laptop."
            }
            ServerHealthCheck(
                ok = false,
                message = "Gagal terhubung ke server.$hint",
            )
        }
    }

    /**
     * Khusus build debug: saat aplikasi dibuka, cek server lokal tersimpan. Jika memakai alamat
     * dev lokal (10.0.2.2 / 127.0.0.1 / localhost) dan gagal, otomatis cari kandidat lokal lain
     * yang hidup (mis. 127.0.0.1:3000 lewat USB adb reverse) lalu perbarui pengaturan.
     */
    suspend fun autoDiscoverLocalServerIfDebug() {
        if (!BuildConfig.DEBUG) return
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val fastClient = ScrenaApi.sharedHttpClient.newBuilder()
                    .connectTimeout(1500, java.util.concurrent.TimeUnit.MILLISECONDS)
                    .readTimeout(1500, java.util.concurrent.TimeUnit.MILLISECONDS)
                    .callTimeout(2000, java.util.concurrent.TimeUnit.MILLISECONDS)
                    .build()
                suspend fun isReachable(url: String): Boolean = runCatching {
                    val api = ScrenaApi.create(url, gson, fastClient)
                    api.health().status.equals("ok", ignoreCase = true)
                }.getOrDefault(false)

                val current = settings.settings.first().serverUrl.trim()
                if (isReachable(current)) return@withContext

                val isLocalDevUrl = current.contains("10.0.2.2") ||
                    current.contains("127.0.0.1") ||
                    current.contains("localhost")
                if (!isLocalDevUrl) return@withContext

                val candidates = listOf(
                    "http://127.0.0.1:3000/",
                    "http://10.0.2.2:3000/",
                ).filterNot { it.equals(current, ignoreCase = true) }

                val found = candidates.firstOrNull { isReachable(it) }
                if (found != null) {
                    settings.setServerUrl(found)
                }
            } catch (_: Throwable) {
                // Abaikan bila offline atau tidak ada server lokal
            }
        }
    }

    /** Mengunduh basis pengetahuan terbit terbaru dari server (dengan cek keselamatan K9) dan mencatat hasilnya. */
    suspend fun syncKnowledgeBase(force: Boolean = false): SyncResult {
        val result = knowledgeBase.sync(settings.settings.first().serverUrl, force = force)
        if (result is SyncResult.Updated) {
            runCatching { home.refreshEducationFromKnowledgeBase() }
        }
        settings.setLastSync(
            when (result) {
                is SyncResult.Updated -> if (result.from == result.to) {
                    "Disinkronkan ulang (v${result.to})."
                } else {
                    "Diperbarui dari v${result.from} ke v${result.to}."
                }
                is SyncResult.UpToDate -> "Sudah versi terbaru (v${result.version})."
                is SyncResult.Failed -> result.message
            }
        )
        return result
    }
}

class ScrenaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.createChannel(this)
        KbSyncScheduler.schedule(this)
    }
}
