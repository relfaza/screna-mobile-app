package com.example.healio.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.result.ScreeningPdfExporter
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText

/**
 * S8 — Wizard Berbagi ke Ahli Pakar 3 Langkah (UU PDP):
 * 1) Cek online & sync (bila offline → tawarkan Fallback Unduh PDF).
 * 2) Langkah 1: Cari Dokter Terverifikasi (nama/faskes) atau Kode Akses HLO-… (K9).
 * 3) Langkah 2: Data Minimization & TTL (1 / 3 / 7 hari).
 * 4) Langkah 3: Konfirmasi Explicit Consent (UU PDP) → Terbitkan token & kode akses.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareWizardScreen(
    vm: ShareWizardViewModel,
    kb: KnowledgeBase?,
    onCancel: () -> Unit,
    onCompleted: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }

    BackHandler(enabled = state.step in setOf(ShareWizardStep.STEP2_SCOPE_TTL, ShareWizardStep.STEP3_CONSENT)) {
        vm.onEvent(ShareWizardEvent.Back)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    when (state.step) {
                        ShareWizardStep.STEP2_SCOPE_TTL, ShareWizardStep.STEP3_CONSENT -> vm.onEvent(ShareWizardEvent.Back)
                        ShareWizardStep.SUCCESS -> onCompleted()
                        else -> onCancel()
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                "Bagikan ke Ahli Pakar",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }

        val stepProgress = when (state.step) {
            ShareWizardStep.STEP1_DOCTOR -> 1f / 3f
            ShareWizardStep.STEP2_SCOPE_TTL -> 2f / 3f
            ShareWizardStep.STEP3_CONSENT, ShareWizardStep.SUCCESS -> 1f
            else -> 0f
        }
        if (stepProgress > 0f) {
            LinearProgressIndicator(progress = { stepProgress }, modifier = Modifier.fillMaxWidth())
        }

        when (state.step) {
            ShareWizardStep.CHECKING -> {
                Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text(state.statusMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            ShareWizardStep.OFFLINE_BLOCKED -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WarnBg),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = WarnText)
                            Text("Berbagi membutuhkan internet", fontWeight = FontWeight.Bold, color = WarnText)
                        }
                        Text(
                            state.error ?: "Sambungkan internet untuk berbagi ke portal ahli pakar, atau gunakan ringkasan PDF offline.",
                            color = WarnText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                state.cachedDetailForPdf?.let { detail ->
                    Button(
                        enabled = !exportingPdf,
                        onClick = {
                            exportingPdf = true
                            scope.launch {
                                ScreeningPdfExporter.exportSessionDetail(context, detail, kb)
                                exportingPdf = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (exportingPdf) "Membuat PDF…" else "Unduh Ringkasan PDF (Offline)")
                    }
                }
                OutlinedButton(
                    onClick = { vm.onEvent(ShareWizardEvent.RetryCheck) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Coba lagi") }
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke Detail Sesi") }
            }

            ShareWizardStep.STEP1_DOCTOR -> {
                Text("Langkah 1/3 · Pilih Ahli Pakar Terverifikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { vm.onEvent(ShareWizardEvent.SearchQueryChanged(it)) },
                    label = { Text("Cari nama dokter, spesialisasi, atau faskes") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (state.filteredDoctors.isEmpty()) {
                            Text(
                                "Tidak ada ahli pakar yang cocok dengan pencarian. Anda tetap dapat memakai kode akses HLO-….",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        } else {
                            state.filteredDoctors.forEach { doc ->
                                DoctorRadioRow(
                                    selected = state.selectedDoctorId == doc.id,
                                    title = doc.nama,
                                    desc = listOfNotNull(doc.spesialisasi, doc.instansi).joinToString(" · "),
                                    onSelect = { vm.onEvent(ShareWizardEvent.SelectDoctor(doc.id)) },
                                )
                            }
                        }
                        DoctorRadioRow(
                            selected = state.selectedDoctorId == null,
                            title = "Dokter lain (pakai kode akses HLO-…)",
                            desc = "Bagikan kode akses kepada dokter Anda. Dokter pertama yang membukanya menjadi satu-satunya penerima.",
                            onSelect = { vm.onEvent(ShareWizardEvent.SelectDoctor(null)) },
                        )
                    }
                }

                Button(
                    onClick = { vm.onEvent(ShareWizardEvent.NextFromStep1) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Lanjut: Pilih Data & Masa Berlaku") }
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
            }

            ShareWizardStep.STEP2_SCOPE_TTL -> {
                Text("Langkah 2/3 · Data Minimization & Masa Berlaku", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Pilih data minimum yang ingin Anda bagikan sesuai prinsip UU PDP. Tingkat triase & dugaan selalu disertakan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CheckRow(
                            checked = state.shareAnswers,
                            onChange = { vm.onEvent(ShareWizardEvent.ToggleAnswers(it)) },
                            title = "Jawaban gejala",
                            desc = "Daftar pertanyaan dan jawaban skrining Anda.",
                        )
                        CheckRow(
                            checked = state.shareRuleTrace,
                            onChange = { vm.onEvent(ShareWizardEvent.ToggleRuleTrace(it)) },
                            title = "Jejak aturan inferensi",
                            desc = "Aturan klinis dan skor keyakinan yang membentuk hasil.",
                        )
                        CheckRow(
                            checked = state.shareContext,
                            onChange = { vm.onEvent(ShareWizardEvent.ToggleContext(it)) },
                            title = "Konteks (durasi & kelompok rentan)",
                            desc = "Lama keluhan, tanda waspada, dan status kelompok rentan.",
                        )
                    }
                }

                Text("Masa berlaku akses (TTL)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 7).forEach { days ->
                        FilterChip(
                            selected = state.ttlDays == days,
                            onClick = { vm.onEvent(ShareWizardEvent.SelectTtlDays(days)) },
                            label = { Text("$days hari") },
                        )
                    }
                }

                Button(
                    onClick = { vm.onEvent(ShareWizardEvent.NextFromStep2) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Lanjut: Konfirmasi Persetujuan") }
            }

            ShareWizardStep.STEP3_CONSENT -> {
                Text("Langkah 3/3 · Konfirmasi Persetujuan (UU PDP)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val summaryOptions = ShareOptionsDto(state.shareAnswers, state.shareRuleTrace, state.shareContext)
                Card(
                    colors = CardDefaults.cardColors(containerColor = HealioTealLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ringkasan Izin Berbagi", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Penerima: ${state.selectedDoctorName ?: "Ahli Pakar penerima kode akses HLO-…"}")
                        Text("Cakupan data: ${describeSharedData(summaryOptions)}")
                        Text("Masa berlaku: ${state.ttlDays} hari (otomatis kedaluwarsa & bisa dicabut kapan saja)")
                    }
                }

                CheckRow(
                    checked = state.explicitConsent,
                    onChange = { vm.onEvent(ShareWizardEvent.ToggleExplicitConsent(it)) },
                    title = "Saya menyetujui pembagian data kesehatan di atas secara eksplisit",
                    desc = "Waktu persetujuan dan setiap akses ahli pakar dicatat di log audit sesuai UU PDP No. 27/2022.",
                )

                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Button(
                    onClick = { vm.onEvent(ShareWizardEvent.SubmitShare) },
                    enabled = state.explicitConsent && !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text(if (state.isSubmitting) "Menerbitkan izin…" else "Setuju & Bagikan") }

                OutlinedButton(
                    onClick = onCancel,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Batal") }
            }

            ShareWizardStep.SUCCESS -> {
                val created = state.createdShare
                Card(
                    colors = CardDefaults.cardColors(containerColor = HealioTealLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Hasil Berhasil Dibagikan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (created != null) {
                            Text(
                                if (created.doctorName != null) "${created.doctorName} dapat membuka hasil ini di portal web Screna selama ${created.durasiHari} hari."
                                else "Berikan kode akses di bawah ini kepada dokter Anda. Berlaku ${created.durasiHari} hari untuk satu dokter."
                            )
                            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    AccessCodeBox(created.token, onCopy = { copyAccessCode(context, created.token) })
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = onCompleted,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Selesai & Lihat Detail Sesi") }
            }
        }
    }
}

@Composable
private fun DoctorRadioRow(
    selected: Boolean,
    title: String,
    desc: String,
    onSelect: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(12.dp))
        Column(Modifier.padding(top = 10.dp, end = 12.dp, bottom = 8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (desc.isNotBlank()) {
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
