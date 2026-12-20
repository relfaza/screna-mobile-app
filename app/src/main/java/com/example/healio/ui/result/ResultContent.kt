package com.example.healio.ui.result

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.domain.model.Education
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.domain.model.TriageInfo
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.DangerText
import com.example.healio.ui.theme.HealioTealLight
import com.example.healio.ui.theme.triageSurfaceColors

/** Label manusiawi untuk kode fakta pada jejak inferensi (awalan ¬ = premis negatif). */
fun factLabel(code: String, kb: KnowledgeBase?): String {
    if (code.startsWith("¬")) {
        val base = code.drop(1)
        return when (base) {
            "F02" -> "Bukan kelompok rentan"
            "F03" -> "Tanpa tanda waspada"
            else -> "Tidak: ${factLabel(base, kb)}"
        }
    }
    return when (code) {
        "F01" -> "Durasi gejala"
        "F02" -> "Kelompok rentan"
        "F03" -> "Tanda waspada"
        "F04" -> "Faktor risiko obat (NSAID)"
        "NO_DIAGNOSIS" -> "Tidak ada dugaan"
        "NO_RED_FLAG" -> "Tidak ada red flag"
        else -> kb?.symptoms?.firstOrNull { it.code == code }?.label
            ?: kb?.diseases?.firstOrNull { it.code == code }?.name
            ?: kb?.triageLevels?.firstOrNull { it.code == code }?.name
            ?: code
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
fun Chip(
    text: String,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

/**
 * Kartu ringkasan triase bersama untuk S6 dan S7 (CODE-01), adaptif Dark Mode (UX-01).
 */
@Composable
fun TriageSummaryCard(
    triageCode: String,
    triage: TriageInfo,
    notADiagnosisLabel: String = "Ini bukan diagnosis",
    extraActions: (@Composable () -> Unit)? = null,
) {
    val (tBg, tColor) = triageSurfaceColors(triageCode, triage.colorHex, triage.bgHex)
    val badgeBg = when (triageCode) {
        "T1" -> DangerRed
        "T2" -> Color(0xFFB26A00)
        else -> Color(0xFF2E7D32)
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = tBg),
        border = BorderStroke(2.dp, tColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Chip(triageCode, container = badgeBg, color = Color.White)
                Chip(notADiagnosisLabel)
            }
            Text(triage.name, style = MaterialTheme.typography.headlineSmall, color = tColor, fontWeight = FontWeight.Bold)
            Text("Waktu tindakan: ${triage.timeframe}", fontWeight = FontWeight.SemiBold)
            Text(triage.recommendation)
            extraActions?.invoke()
        }
    }
}

/**
 * Tab Edukasi Non-Farmakologis bersama (Lakukan · Hindari · Ke Dokter) untuk S6 & S7 (CODE-01).
 */
@Composable
fun EducationTabsCard(
    education: Education?,
    title: String = "Edukasi Non-Farmakologis",
) {
    var selectedEduTab by rememberSaveable(title) { mutableIntStateOf(0) }
    SectionCard(title) {
        val tabs = listOf("Lakukan", "Hindari", "Ke Dokter")
        PrimaryTabRow(selectedTabIndex = selectedEduTab) {
            tabs.forEachIndexed { i, label ->
                Tab(selected = selectedEduTab == i, onClick = { selectedEduTab = i }, text = { Text(label) })
            }
        }
        val bullets = when (selectedEduTab) {
            0 -> education?.doList ?: listOf(
                "Istirahat cukup dan jaga asupan cairan (air putih hangat / oralit bila diare).",
                "Konsumsi makanan lunak dalam porsi kecil tetapi teratur.",
                "Catat perkembangan gejala selama 24–48 jam ke depan.",
            )
            1 -> education?.avoidList ?: listOf(
                "Hindari makanan terlalu pedas, asam, berlemak tinggi, dan minuman berkafein.",
                "Jangan mengonsumsi obat antinyeri NSAID atau pencahar tanpa anjuran dokter.",
            )
            else -> education?.seeDoctorList ?: listOf(
                "Muncul tanda bahaya: muntah darah, BAB hitam, nyeri perut hebat, atau demam tinggi.",
                "Keluhan tidak membaik dalam 48–72 jam atau justru memburuk.",
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
            bullets.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Item jejak aturan tunggal untuk panel "Mengapa hasil ini?" bersama di S5, S6, dan S7 (CODE-01). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleTraceItem(
    step: Int,
    code: String,
    expression: String,
    conclusionLabel: String,
    explanation: String,
    matchedFacts: List<String>,
    kb: KnowledgeBase?,
    cfResult: Double? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$step.", fontWeight = FontWeight.Bold)
            Chip(code)
            cfResult?.let {
                Chip("CF ${(it * 100).toInt()}%", container = HealioTealLight, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                expression,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp),
            )
        }
        Text("→ $conclusionLabel", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        if (explanation.isNotBlank()) {
            Text(explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (matchedFacts.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                matchedFacts.forEach { Chip(factLabel(it, kb)) }
            }
        }
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultContent(result: ScreeningResult, kb: KnowledgeBase?, answers: Map<String, Boolean>? = null) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        // Tingkat triase bersama (adaptif Dark Mode)
        TriageSummaryCard(
            triageCode = result.triageCode,
            triage = result.triage,
            notADiagnosisLabel = result.notADiagnosisLabel,
            extraActions = if (result.triageCode == "T1") {
                {
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) } },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Hubungi 119") }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Cari IGD terdekat") }
                }
            } else {
                null
            },
        )

        if (result.hasRedFlag) {
            Surface(color = DangerBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tanda bahaya terdeteksi", fontWeight = FontWeight.Bold, color = DangerText)
                    result.triggeredRedFlagSymptoms.forEach { Text("•  ${it.label}", color = DangerText) }
                    result.redFlagReasons.forEach { Text(it.explanation, style = MaterialTheme.typography.bodySmall, color = DangerText) }
                }
            }
        }

        result.triage.dontList?.takeIf { it.isNotEmpty() }?.let {
            SectionCard("Yang tidak boleh dilakukan") { Bullets(it) }
        }

        SectionCard("Kemungkinan kondisi yang sesuai") {
            if (result.suspectedDiseases.isEmpty()) {
                Text(
                    if (result.hasRedFlag) "Penilaian kondisi dihentikan karena tanda bahaya diprioritaskan. Utamakan pertolongan medis segera."
                    else "Kombinasi gejala tidak mengarah spesifik pada 5 kondisi dalam cakupan skrining Screna. Pantau gejala dan konsultasikan ke dokter bila menetap atau memburuk.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.suspectedDiseases.forEachIndexed { i, d ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = if (i > 0) 8.dp else 0.dp)) {
                    Text((if (i == 0) "Dugaan utama: " else "") + d.name, fontWeight = FontWeight.Bold)
                    Text("${d.matchPercentage}% gejala khas cocok", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(progress = { d.matchPercentage / 100f }, modifier = Modifier.fillMaxWidth())
                    Text(d.shortDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.matchedSymptoms.forEach { Chip(it.label) }
                    }
                }
            }
        }

        // Edukasi non-farmakologis memakai komponen tab bersama yang konsisten dengan S6
        if (result.triageCode != "T1") {
            EducationTabsCard(
                education = result.primarySuspected?.education,
                title = "Edukasi Non-Farmakologis",
            )
        }

        SectionCard("Konteks yang dipertimbangkan") {
            val c = result.contextSummary
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Durasi: ${if (c.durationDays <= 0) "< 1 hari" else "${c.durationDays} hari"}")
                Chip("Kelompok rentan: ${if (c.isVulnerable) "Ya" else "Tidak"}")
                Chip("Tanda waspada: ${if (c.hasAlarmSigns) "Ya" else "Tidak"}")
            }
        }

        SectionCard("Mengapa hasilnya seperti ini?") {
            Text(
                "Screna memakai sistem pakar berbasis aturan (forward chaining). Aturan yang terpenuhi secara berurutan:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result.firedRules.forEach { f ->
                RuleTraceItem(
                    step = f.step,
                    code = f.code,
                    expression = f.expression,
                    conclusionLabel = f.conclusionLabel,
                    explanation = f.explanation,
                    matchedFacts = f.matchedFacts,
                    kb = kb,
                )
            }
        }

        answers?.takeIf { it.isNotEmpty() }?.let { a ->
            SectionCard("Jawaban skrining") {
                a.toSortedMap().forEach { (code, value) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(code, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                        Text(factLabel(code, kb), modifier = Modifier.weight(1f))
                        Text(if (value) "Ya" else "Tidak", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Text(
            "Basis pengetahuan v${result.kbVersion} · Hasil ini adalah skrining awal, bukan diagnosis medis.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
