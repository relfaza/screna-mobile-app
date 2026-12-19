package com.example.healio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.healio.AppContainer
import com.example.healio.data.AuthState
import com.example.healio.data.KB_AUTO_SYNC_INTERVAL_MS
import com.example.healio.ui.auth.AuthFlow
import com.example.healio.ui.auth.ConsentScreen
import com.example.healio.ui.history.HistoryDetailScreen
import com.example.healio.ui.history.HistoryScreen
import com.example.healio.ui.screening.ScreeningScreen
import com.example.healio.ui.screening.ScreeningViewModel
import com.example.healio.ui.settings.AccountScreen
import com.example.healio.ui.start.InitialDisclaimerScreen
import com.example.healio.ui.start.OnboardingScreen
import com.example.healio.ui.start.SplashScreen
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Beranda", Icons.Filled.Home),
    Tab("screening", "Skrining", Icons.Filled.MedicalServices),
    Tab("history", "Riwayat", Icons.Filled.History),
    Tab("account", "Akun", Icons.Filled.Person),
)

/**
 * Alur pasien sesuai diagram masuk:
 * S1 Splash (cek koneksi + Secure Storage) → sesi valid? Beranda : (pertama kali? Onboarding → Disclaimer) → S2 Masuk/Daftar.
 */
@Composable
fun HealioApp(container: AppContainer, openSessionId: Long?) {
    var booted by rememberSaveable { mutableStateOf(false) }
    var bootOnline by rememberSaveable { mutableStateOf(true) }
    val auth by container.auth.state.collectAsState(initial = null)
    val settings by container.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val state = auth
    val ready = booted && state is AuthState.SignedIn && state.session.user.disclaimerDisetujui
    // Layar sebelum Scaffold (splash/masuk/persetujuan) menangani inset sistem sendiri.
    val insets = if (ready) Modifier else Modifier.safeDrawingPadding()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).then(insets)) {
        val prefs = settings
        when {
            !booted -> SplashScreen(container) { _, online ->
                bootOnline = online
                booted = true
            }
            state == null || prefs == null ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state is AuthState.SignedIn ->
                if (!state.session.user.disclaimerDisetujui) ConsentScreen(container, state.session.user.nama)
                else MainScaffold(container, state.session.user.nama, openSessionId)
            !prefs.onboardingDone -> OnboardingScreen(onFinish = { scope.launch { container.settings.completeOnboarding() } })
            prefs.initialDisclaimerAt == null ->
                InitialDisclaimerScreen(container, onAccept = { scope.launch { container.settings.acceptInitialDisclaimer() } })
            else -> AuthFlow(container, (state as AuthState.SignedOut).message, offline = !bootOnline)
        }
    }
}

@Composable
private fun MainScaffold(container: AppContainer, userName: String, openSessionId: Long?) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    // Saat aplikasi dibuka: cek status akun (nonaktif → keluar) dan sinkronkan basis pengetahuan bila sudah lama.
    LaunchedEffect(Unit) {
        runCatching { container.auth.refreshProfile() }
        val last = container.settings.settings.first().lastSyncAt ?: 0L
        if (System.currentTimeMillis() - last > KB_AUTO_SYNC_INTERVAL_MS) container.syncKnowledgeBase()
    }

    LaunchedEffect(openSessionId) {
        if (openSessionId != null && openSessionId > 0) nav.navigate("history/$openSessionId")
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route || (tab.route == "history" && route?.startsWith("history/") == true),
                        onClick = { nav.navigateTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(userName, onStart = { nav.navigateTab("screening") }) }
            composable("screening") {
                val vm: ScreeningViewModel = viewModel(factory = viewModelFactory { initializer { ScreeningViewModel(container) } })
                ScreeningScreen(
                    vm = vm,
                    onOpenSaved = { id -> nav.navigate("history/$id") },
                    onExit = { nav.navigateTab("home") },
                )
            }
            composable("history") {
                HistoryScreen(container, onOpen = { nav.navigate("history/$it") }, onNewScreening = { nav.navigateTab("screening") })
            }
            composable("history/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                HistoryDetailScreen(container, entry.arguments?.getLong("id") ?: 0L, onDeleted = { nav.popBackStack() })
            }
            composable("account") { AccountScreen(container) }
        }
    }
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo("home") { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun HomeScreen(userName: String, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Halo, ${userName.substringBefore(' ')}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(
            "Kenali tanda bahaya lebih awal, ketahui langkah yang tepat.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Jawab beberapa pertanyaan ya/tidak. Healio menilai tanda bahaya terlebih dahulu, lalu memberi tingkat urgensi, kemungkinan kondisi, edukasi, dan alasan di balik hasilnya. Skrining tetap berjalan tanpa internet; menyimpan riwayat dan berbagi ke dokter memerlukan koneksi.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Mulai skrining") }
        listOf(
            Triple("T1 · Gawat Darurat", "Segera ke IGD atau hubungi 119.", DangerRed),
            Triple("T2 · Perlu Konsultasi Dokter", "Periksa ke dokter dalam 24–72 jam.", androidx.compose.ui.graphics.Color(0xFFE08E0B)),
            Triple("T3 · Perawatan Mandiri", "Edukasi dan pemantauan 24–48 jam.", androidx.compose.ui.graphics.Color(0xFF2E7D32)),
        ).forEach { (title, desc, color) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, color),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(title, color = color, fontWeight = FontWeight.Bold)
                    Text(desc, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Surface(color = WarnBg, shape = MaterialTheme.shapes.medium) {
            Text(
                "Penting: Healio adalah alat bantu skrining awal dan edukasi, bukan pengganti pemeriksaan tenaga medis. Hasil skrining bukan diagnosis. Keadaan darurat: hubungi 119.",
                color = WarnText,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
