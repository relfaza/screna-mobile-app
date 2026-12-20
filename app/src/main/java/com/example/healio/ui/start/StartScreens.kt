package com.example.healio.ui.start

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.data.BootResult
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_MIN_MS = 2_000L

const val FALLBACK_DISCLAIMER =
    "Screna adalah alat bantu skrining awal dan edukasi gangguan pencernaan, bukan alat diagnosis dan bukan " +
        "pengganti pemeriksaan tenaga medis. Dalam keadaan darurat segera ke IGD atau hubungi 119."

/** Ada jaringan yang mengaku tersambung ke internet (server lokal pengembangan juga lewat jaringan ini). */
fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/** S1 — Splash (±2 detik): cek koneksi, baca token di Secure Storage, segarkan bila perlu. */
@Composable
fun SplashScreen(container: AppContainer, onDone: (result: BootResult, online: Boolean) -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Memeriksa koneksi…") }
    LaunchedEffect(Unit) {
        val started = SystemClock.elapsedRealtime()
        val online = isOnline(context)
        status = if (online) "Memeriksa sesi…" else "Tidak ada koneksi internet. Memeriksa sesi tersimpan…"
        val result = container.auth.bootstrap(online)
        val remaining = SPLASH_MIN_MS - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0) delay(remaining)
        onDone(result, online)
    }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Screna", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Skrining awal keluhan pencernaan", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(40.dp))
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

private data class Slide(val icon: ImageVector, val title: String, val body: String)

private val SLIDES = listOf(
    Slide(
        Icons.Filled.MedicalServices,
        "Cek keluhan pencernaan dalam beberapa menit",
        "Jawab pertanyaan singkat tentang keluhan seperti nyeri ulu hati, diare, atau mual. Screna menilai tingkat " +
            "kegawatannya dan menyarankan langkah berikutnya.",
    ),
    Slide(
        Icons.Filled.VerifiedUser,
        "Aturan disusun dan diperiksa dokter",
        "Setiap aturan skrining ditulis seorang dokter dan diperiksa dokter lain sebelum dipakai. Skrining tetap " +
            "bisa dijalankan tanpa internet.",
    ),
    Slide(
        Icons.Filled.Lock,
        "Data Anda, kendali Anda",
        "Hasil hanya tersimpan bila Anda setujui dan bisa dihapus kapan saja. Hasil dibagikan hanya ke dokter " +
            "yang Anda pilih, selama waktu yang Anda tentukan.",
    ),
)

/** Onboarding 3 slide — hanya saat aplikasi pertama kali dibuka. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == SLIDES.lastIndex
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) TextButton(onClick = onFinish) { Text("Lewati") }
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val slide = SLIDES[page]
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(120.dp).clip(CircleShape).background(HealioTealLight), contentAlignment = Alignment.Center) {
                    Icon(slide.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                }
                Spacer(Modifier.height(32.dp))
                Text(
                    slide.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(12.dp))
                Text(slide.body, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp).semantics {
                contentDescription = "Halaman ${pager.currentPage + 1} dari ${SLIDES.size}"
            },
            horizontalArrangement = Arrangement.Center,
        ) {
            SLIDES.indices.forEach { i ->
                val active = i == pager.currentPage
                Box(
                    Modifier.padding(horizontal = 4.dp).height(8.dp).width(if (active) 24.dp else 8.dp).clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                )
            }
        }
        Button(
            onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (last) "Mulai" else "Lanjut") }
    }
}

/** Disclaimer awal: wajib dicentang sebelum ke halaman masuk/daftar. */
@Composable
fun InitialDisclaimerScreen(container: AppContainer, onAccept: () -> Unit) {
    var agreed by remember { mutableStateOf(false) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull()
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Sebelum mulai", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Text(disclaimer ?: FALLBACK_DISCLAIMER)
        Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Keadaan darurat?", color = DangerRed, fontWeight = FontWeight.Bold)
                Text(
                    "Muntah darah, BAB hitam, nyeri perut hebat, atau sesak napas: jangan menunggu hasil aplikasi. " +
                        "Segera ke IGD terdekat atau hubungi 119.",
                    color = DangerRed,
                )
            }
        }
        CheckRow(
            checked = agreed,
            onChange = { agreed = it },
            title = "Saya mengerti Screna bukan pengganti dokter",
            desc = "Hasil skrining adalah saran awal, bukan diagnosis.",
        )
        Button(onClick = onAccept, enabled = agreed, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Lanjutkan") }
    }
}
