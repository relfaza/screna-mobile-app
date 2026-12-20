package com.example.healio.ui.result

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.healio.domain.engine.AnswerExplanationItem
import com.example.healio.domain.engine.HybridRuleTrace
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.DangerText
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText

/**
 * S5 — Layar Peringatan Gawat Darurat (T1: Red Flag atau Curiga P05 Apendisitis).
 * Sesuai K7 & PRD F-5:
 * - Header merah penuh #C62828
 * - Alasan red flag + dugaan beserta skor keyakinan CF
 * - Bagian "Jawaban Anda" dengan sorotan jawaban penentu
 * - Larangan tindakan (TANPA perawatan mandiri)
 * - Aksi cepat: Hubungi 119, Cari IGD, Hubungi Keluarga, Ringkasan Cepat / PDF.
 */
@Composable
fun EmergencyResultScreen(
    result: HybridScreeningResult,
    kb: KnowledgeBase?,
    emergencyContactName: String?,
    emergencyContactPhone: String?,
    syncNotice: String?,
    onSaveEmergencyContact: (name: String, phone: String) -> Unit,
    onExitToHome: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showFamilyDialog by remember { mutableStateOf(false) }
    var exportingPdf by remember { mutableStateOf(false) }
    var pdfStatus by remember { mutableStateOf<String?>(null) }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        openNearestEr(context)
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        // Banner merah penuh S5
        Surface(color = DangerRed, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Color.White)
                    Chip("T1 · GAWAT DARURAT", container = Color.White, color = DangerRed)
                }
                Text(
                    "Kondisi Anda Memerlukan Pertolongan Segera",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    result.triage.recommendation,
                    color = Color.White.copy(alpha = 0.95f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Aksi Cepat S5 (prioritas paling atas agar langsung terjangkau)
            Button(
                onClick = { dialNumber(context, "119") },
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Hubungi 119 Sekarang (100% Lokal)", fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Icons.Filled.LocalHospital, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cari IGD")
                }
                OutlinedButton(
                    onClick = {
                        if (!emergencyContactPhone.isNullOrBlank()) {
                            dialNumber(context, emergencyContactPhone)
                        } else {
                            showFamilyDialog = true
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Icons.Filled.ContactPhone, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(emergencyContactName?.take(12) ?: "Keluarga")
                }
            }

            OutlinedButton(
                enabled = !exportingPdf,
                onClick = {
                    exportingPdf = true
                    scope.launch {
                        val ok = ScreeningPdfExporter.exportAndShare(context, result)
                        pdfStatus = if (ok) "Ringkasan PDF siap untuk ditunjukkan ke petugas IGD." else "Gagal membuat PDF di perangkat ini."
                        exportingPdf = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (exportingPdf) "Membuat PDF…" else "Ringkasan Cepat / PDF untuk Petugas IGD")
            }

            pdfStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            syncNotice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

            // Alasan Red Flag
            if (result.hasRedFlag) {
                Surface(color = DangerBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tanda Bahaya yang Anda Laporkan", fontWeight = FontWeight.Bold, color = DangerText)
                        result.triggeredRedFlagSymptoms.forEach {
                            Text("•  Anda menjawab Ya pada: ${it.label}", color = DangerText, fontWeight = FontWeight.SemiBold)
                        }
                        result.redFlagReasons.forEach {
                            Text(it.explanation, style = MaterialTheme.typography.bodySmall, color = DangerText)
                        }
                    }
                }
            }

            // Dugaan + Skor CF (K7: tetap ditampilkan di S5 bila ada)
            if (result.suspectedWithCf.isNotEmpty()) {
                SectionCard("Dugaan Kondisi (Bukan Diagnosis)") {
                    result.suspectedWithCf.forEachIndexed { idx, match ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = if (idx > 0) 8.dp else 0.dp)) {
                            Text(
                                (if (idx == 0) "Curiga utama: " else "Gejala penyerta: ") +
                                    "${match.name} (keyakinan ${match.cfPercent}%)",
                                fontWeight = FontWeight.Bold,
                                color = if (match.code == "P05") DangerText else MaterialTheme.colorScheme.onSurface,
                            )
                            LinearProgressIndicator(
                                progress = { match.cfScore.toFloat().coerceIn(0f, 1f) },
                                color = if (match.code == "P05") DangerText else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(match.shortDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Larangan Tindakan (TANPA perawatan mandiri)
            val donts = result.triage.dontList?.takeIf { it.isNotEmpty() } ?: listOf(
                "Jangan menunda keberangkatan ke IGD atau menunggu gejala reda sendiri.",
                "Jangan makan atau minum bila dicurigai radang usus buntu (apendisitis).",
                "Jangan minum obat pencahar atau antinyeri tanpa arahan tenaga medis.",
            )
            SectionCard("Larangan Tindakan (Tanpa Perawatan Mandiri)") {
                donts.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium, color = DangerText) }
            }

            // Bagian "Jawaban Anda" (K7)
            YourAnswersCard(result.answerExplanations)

            // Panel "Mengapa hasil ini?"
            WhyThisResultCard(result.ruleTraces, kb)

            Text(
                "Hasil skrining ini BUKAN diagnosis medis dan tidak memuat rekomendasi obat. Segera cari pertolongan medis darurat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TextButton(onClick = onExitToHome, modifier = Modifier.fillMaxWidth()) {
                Text("Kembali ke Beranda")
            }
        }
    }

    if (showFamilyDialog) {
        QuickEmergencyContactDialog(
            onDismiss = { showFamilyDialog = false },
            onSaveAndCall = { name, phone ->
                onSaveEmergencyContact(name, phone)
                showFamilyDialog = false
                dialNumber(context, phone)
            },
        )
    }
}

/**
 * S6 — Halaman Hasil Triase & Edukasi (T2 Perlu Konsultasi Dokter / T3 Perawatan Mandiri / R20).
 * Sesuai K7 & PRD F-6:
 * - Kartu warna triase + batas waktu
 * - Peringkat dugaan + skor CF (≥ 20%) + label "Ini bukan diagnosis"
 * - Tab Edukasi Non-Farmakologis (Lakukan · Hindari · Segera ke Dokter/IGD)
 * - Panel "Mengapa hasil ini?" & bagian "Jawaban Anda"
 * - Aksi: Bagikan ke Dokter, Unduh PDF, Skrining Ulang, Kembali ke Beranda.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageResultScreen(
    result: HybridScreeningResult,
    kb: KnowledgeBase?,
    savedServerId: Long?,
    syncedOnline: Boolean,
    syncNotice: String?,
    isSyncing: Boolean = false,
    onRetrySync: (() -> Unit)? = null,
    onShareToDoctor: (Long) -> Unit,
    onRestart: () -> Unit,
    onExitToHome: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }
    var actionNote by remember { mutableStateOf<String?>(null) }

    // UX-02: Permintaan izin POST_NOTIFICATIONS kontekstual saat pengingat T2 (12 jam) / T3 (24 jam) dijadwalkan.
    var needsNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        needsNotifPermission = false
        if (granted) actionNote = "Pengingat cek ulang aktif. Screna akan mengingatkan Anda memantau gejala."
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Hasil Skrining",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )

        // Kartu warna triase bersama (adaptif Dark Mode)
        TriageSummaryCard(
            triageCode = result.triageCode,
            triage = result.triage,
        )

        if (needsNotifPermission) {
            Surface(color = HealioTealLight, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Aktifkan pengingat cek ulang?", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Izinkan notifikasi agar Screna mengingatkan Anda memantau gejala dalam ${if (result.triageCode == "T2") "12" else "24"} jam.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { needsNotifPermission = false }) { Text("Nanti") }
                    TextButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    ) { Text("Izinkan") }
                }
            }
        }

        // Status sinkronisasi (FUNC-04: tombol Sinkronkan saat offline/pending agar bisa lanjut berbagi ke dokter)
        Surface(color = if (syncedOnline) HealioTealLight else WarnBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    syncNotice ?: if (syncedOnline) "Hasil otomatis tersimpan & tersinkron ke riwayat akun Anda."
                    else "Hasil tersimpan di perangkat dan akan disinkronkan saat online.",
                    color = if (syncedOnline) MaterialTheme.colorScheme.primary else WarnText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                if (!syncedOnline && onRetrySync != null) {
                    TextButton(
                        enabled = !isSyncing,
                        onClick = onRetrySync,
                    ) {
                        Text(if (isSyncing) "Menyinkronkan…" else "Sinkronkan")
                    }
                }
            }
        }

        // Peringkat dugaan + skor CF
        SectionCard("Peringkat Dugaan (Certainty Factor)") {
            if (result.suspectedWithCf.isEmpty()) {
                Text(
                    "Kombinasi gejala Anda tidak mengarah spesifik ke 5 kondisi dalam cakupan Screna (R20). " +
                        "Ikuti pemantauan umum dan konsultasikan ke dokter bila keluhan menetap atau memburuk.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                result.suspectedWithCf.forEachIndexed { idx, match ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = if (idx > 0) 10.dp else 0.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                (if (idx == 0) "Dugaan utama: " else "${idx + 1}. ") + match.name,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Chip("Keyakinan ${match.cfPercent}%", container = HealioTealLight, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { match.cfScore.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(match.shortDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (match.matchedSymptoms.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                match.matchedSymptoms.forEach { Chip(it.label) }
                            }
                        }
                    }
                }
            }
        }

        // Tab Edukasi Non-Farmakologis bersama (atau pemantauan umum bila R20)
        EducationTabsCard(education = result.primarySuspected?.education)

        // Bagian "Jawaban Anda" (K7)
        YourAnswersCard(result.answerExplanations)

        // Panel "Mengapa hasil ini?"
        WhyThisResultCard(result.ruleTraces, kb)

        actionNote?.let {
            Surface(color = WarnBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = WarnText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        // Aksi Lanjutan S6
        Button(
            onClick = {
                if (savedServerId != null && savedServerId > 0) {
                    onShareToDoctor(savedServerId)
                } else {
                    actionNote = "Berbagi ke dokter memerlukan koneksi internet. Anda tetap bisa mengunduh ringkasan PDF secara offline."
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Bagikan ke Dokter")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = !exportingPdf,
                onClick = {
                    exportingPdf = true
                    scope.launch {
                        val ok = ScreeningPdfExporter.exportAndShare(context, result)
                        actionNote = if (ok) "Ringkasan PDF berhasil dibuat secara offline." else "Gagal membuat PDF."
                        exportingPdf = false
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (exportingPdf) "Membuat…" else "Unduh PDF")
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Ulangi")
            }
        }

        TextButton(onClick = onExitToHome, modifier = Modifier.fillMaxWidth()) {
            Text("Kembali ke Beranda")
        }
    }
}

@Composable
private fun YourAnswersCard(items: List<AnswerExplanationItem>) {
    if (items.isEmpty()) return
    SectionCard("Jawaban Anda") {
        items.forEach { item ->
            val highlightBg = when {
                item.isRedFlag && item.cfUser > 0.0 -> DangerBg
                item.isTriggering -> HealioTealLight
                else -> Color.Transparent
            }
            Surface(color = highlightBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${item.code} · ${item.label}",
                            fontWeight = if (item.isTriggering) FontWeight.Bold else FontWeight.Medium,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            item.rawAnswer,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isRedFlag && item.cfUser > 0.0) DangerText else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (item.triggeringRules.isNotEmpty()) {
                        Text(
                            "Memicu aturan: ${item.triggeringRules.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhyThisResultCard(traces: List<HybridRuleTrace>, kb: KnowledgeBase?) {
    SectionCard("Mengapa hasil ini?") {
        Text(
            "Screna memakai sistem pakar forward chaining hybrid (red flag & triase deterministik; peringkat dugaan memakai Certainty Factor):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        traces.forEach { t ->
            RuleTraceItem(
                step = t.step,
                code = t.code,
                expression = t.expression,
                conclusionLabel = t.conclusionLabel,
                explanation = t.explanation,
                matchedFacts = t.matchedFacts,
                kb = kb,
                cfResult = t.cfResult,
            )
        }
    }
}

@Composable
private fun QuickEmergencyContactDialog(
    onDismiss: () -> Unit,
    onSaveAndCall: (name: String, phone: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    val cleanDigits = phone.filter(Char::isDigit)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kontak Darurat Keluarga") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Simpan nomor keluarga secara lokal di perangkat ini agar bisa langsung dihubungi saat kondisi darurat.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = { Text("Nama kontak (mis. Ibu / Kakak)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(18) },
                    label = { Text("Nomor telepon") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = cleanDigits.length >= 8,
                onClick = { onSaveAndCall(name.ifBlank { "Keluarga" }, phone) },
            ) { Text("Simpan & Hubungi") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

private fun dialNumber(context: Context, number: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }
}

private fun openNearestEr(context: Context) {
    val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (runCatching { context.startActivity(mapsIntent) }.isFailure) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")))
        }
    }
}
