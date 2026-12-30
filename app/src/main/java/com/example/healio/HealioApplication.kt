package com.example.healio

import android.app.Application
import com.example.healio.data.AndroidNetworkMonitor
import com.example.healio.data.AuthRepository
import com.example.healio.data.KbSyncScheduler
import com.example.healio.data.KnowledgeBaseRepository
import com.example.healio.data.NetworkMonitor
import com.example.healio.data.ScreeningRepository
import com.example.healio.data.SettingsRepository
import com.example.healio.data.SyncResult
import com.example.healio.data.local.HealioDatabase
import com.example.healio.data.location.AndroidLocationGateway
import com.example.healio.data.location.LocationGateway
import com.example.healio.data.location.OsmMapTileLoader
import com.example.healio.data.observability.NoOpPushNotificationRegistrar
import com.example.healio.data.observability.PushNotificationRegistrar
import com.example.healio.data.remote.HealioApi
import com.example.healio.data.remote.HealioClient
import com.example.healio.ui.result.ScreeningPdfExporter
import com.example.healio.data.repository.AuthGateway
import com.example.healio.data.repository.HistoryRepository
import com.example.healio.data.repository.HomeRepository
import com.example.healio.data.repository.OfflineFirstHistoryRepository
import com.example.healio.data.repository.OfflineFirstHomeRepository
import com.example.healio.data.repository.ProfileRepository
import com.example.healio.data.repository.RemoteAuthGateway
import com.example.healio.data.repository.RemoteProfileRepository
import com.example.healio.data.repository.RoomScreeningSessionStore
import com.example.healio.data.repository.ScreeningSessionStore
import com.example.healio.domain.engine.ScreeningSubject
import com.example.healio.reminder.ReminderScheduler
import com.google.gson.Gson
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.Period

/** Kontainer dependensi manual berbasis kontrak interface (tanpa framework DI eksternal). */
class AppContainer(app: Application) {
    val gson = Gson()
    val settings = SettingsRepository(app)
    val database = HealioDatabase.create(app)
    val networkMonitor: NetworkMonitor = AndroidNetworkMonitor(app)
    val knowledgeBase = KnowledgeBaseRepository(app, gson)
    val reminders = ReminderScheduler(app)
    val client = HealioClient(settings, gson)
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
    val mapTileLoader: OsmMapTileLoader = OsmMapTileLoader(HealioApi.sharedHttpClient)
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

    /** Menguji koneksi server Screna melalui endpoint ringan GET /api/health. */
    suspend fun testServerConnection(rawUrl: String): ServerHealthCheck = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val normalized = HealioApi.normalizeBaseUrl(rawUrl)
            val api = HealioApi.create(normalized, gson)
            val health = api.health()
            val vText = health.kbVersion?.let { " · Basis pengetahuan v$it" }.orEmpty()
            ServerHealthCheck(
                ok = true,
                message = "Terhubung ke server Screna$vText.",
                kbVersion = health.kbVersion,
            )
        } catch (e: IllegalArgumentException) {
            ServerHealthCheck(ok = false, message = e.message ?: "Alamat server tidak valid.")
        } catch (e: Exception) {
            ServerHealthCheck(
                ok = false,
                message = "Gagal terhubung ke server. Pastikan server menyala, adb reverse aktif (kabel USB), atau HP satu Wi-Fi dengan laptop.",
            )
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

class HealioApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.createChannel(this)
        KbSyncScheduler.schedule(this)
    }
}
