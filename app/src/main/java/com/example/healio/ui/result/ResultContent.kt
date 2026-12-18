package com.example.healio.ui.result

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.hexColor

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
fun Chip(text: String, container: Color = MaterialTheme.colorScheme.surfaceVariant, color: Color = MaterialTheme.colorScheme.onSurface) {
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun Expandable(title: String, initiallyOpen: Boolean = false, items: List<String>) {
    var open by remember { mutableStateOf(initiallyOpen) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                (if (open) "▾ " else "▸ ") + title,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clickable { open = !open },
            )
            if (open) {
                Spacer(Modifier.padding(top = 6.dp))
                Bullets(items)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultContent(result: ScreeningResult, kb: KnowledgeBase?, answers: Map<String, Boolean>? = null) {
    val context = LocalContext.current
    val tColor = hexColor(result.triage.colorHex)
    val tBg = hexColor(result.triage.bgHex, Color.White)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        // Tingkat triase
        Card(
            colors = CardDefaults.cardColors(containerColor = tBg),
            border = BorderStroke(2.dp, tColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Chip(result.triageCode, container = tColor, color = Color.White)
                    Chip(result.notADiagnosisLabel)
                }
                Text(result.triage.name, style = MaterialTheme.typography.headlineSmall, color = tColor, fontWeight = FontWeight.Bold)
                Text("Waktu tindakan: ${result.triage.timeframe}", fontWeight = FontWeight.SemiBold)
                Text(result.triage.recommendation)
                if (result.triageCode == "T1") {
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📞 Hubungi 119") }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("🏥 Cari IGD terdekat") }
                }
            }
        }

        if (result.hasRedFlag) {
            Surface(color = DangerBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tanda bahaya terdeteksi", fontWeight = FontWeight.Bold, color = DangerRed)
                    result.triggeredRedFlagSymptoms.forEach { Text("•  ${it.label}") }
                    result.redFlagReasons.forEach { Text(it.explanation, style = MaterialTheme.typography.bodySmall) }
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
                    else "Kombinasi gejala tidak mengarah spesifik pada 5 kondisi dalam cakupan skrining Healio. Pantau gejala dan konsultasikan ke dokter bila menetap atau memburuk.",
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
                    d.education?.let { e ->
                        Expandable("✅ Yang dapat dilakukan", initiallyOpen = i == 0, items = e.doList)
                        Expandable("🚫 Yang perlu dihindari", items = e.avoidList)
                        Expandable("🩺 Segera ke dokter bila", items = e.seeDoctorList)
                    }
                }
            }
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
                "Healio memakai sistem pakar berbasis aturan (forward chaining). Aturan yang terpenuhi secara berurutan:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result.firedRules.forEach { f ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${f.step}.", fontWeight = FontWeight.Bold)
                        Chip(f.code)
                        Text(
                            f.expression,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp),
                        )
                    }
                    Text("→ ${f.conclusionLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(f.explanation, style = MaterialTheme.typography.bodySmall)
                    if (f.matchedFacts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            f.matchedFacts.forEach { Chip(factLabel(it, kb)) }
                        }
                    }
                }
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
