package com.example.healio.ui.screening

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.domain.COMPLAINT_CATEGORIES
import com.example.healio.domain.model.SymptomInfo
import com.example.healio.ui.result.ResultContent
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight

@Composable
fun ScreeningScreen(
    vm: ScreeningViewModel,
    onOpenSaved: (Long) -> Unit,
    onExit: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    LaunchedEffect(state.step, state.redFlagIndex, state.symptomIndex) { scroll.scrollTo(0) }

    BackHandler(enabled = state.step in setOf(Step.RED_FLAG, Step.CONTEXT, Step.SYMPTOMS)) { vm.back() }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.kb == null) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        if (state.step in setOf(Step.RED_FLAG, Step.CONTEXT, Step.SYMPTOMS)) {
            Text(
                COMPLAINT_CATEGORIES.firstOrNull { it.code == state.category }?.label.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
        }

        when (state.step) {
            Step.CATEGORY -> CategoryStep(vm)
            Step.RED_FLAG -> state.redFlags.getOrNull(state.redFlagIndex)?.let { q ->
                QuestionCard(
                    badge = "Tanda bahaya · ${state.redFlagIndex + 1}/${state.redFlags.size}",
                    danger = true,
                    question = q,
                    onYes = { vm.answerRedFlag(true) },
                    onNo = { vm.answerRedFlag(false) },
                )
                TextButton(onClick = vm::back) { Text("← Kembali") }
            }
            Step.CONTEXT -> {
                ContextStep(vm, state)
                TextButton(onClick = vm::back) { Text("← Kembali") }
            }
            Step.SYMPTOMS -> state.symptoms.getOrNull(state.symptomIndex)?.let { q ->
                QuestionCard(
                    badge = "Gejala · ${state.symptomIndex + 1}/${state.symptoms.size}",
                    danger = false,
                    question = q,
                    onYes = { vm.answerSymptom(true) },
                    onNo = { vm.answerSymptom(false) },
                )
                TextButton(onClick = vm::back) { Text("← Kembali") }
            }
            Step.RESULT -> state.result?.let { result ->
                Text("Hasil skrining", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                ResultContent(result, state.kb)
                SaveCard(state, vm, onOpenSaved)
            }
        }
        if (state.step == Step.CATEGORY) {
            TextButton(onClick = onExit) { Text("← Beranda") }
        }
    }
}

@Composable
private fun CategoryStep(vm: ScreeningViewModel) {
    Text("Apa keluhan utama Anda?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Pilih yang paling sesuai. Skrining memakan waktu sekitar 1–3 menit.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    COMPLAINT_CATEGORIES.forEach { c ->
        Card(
            onClick = { vm.chooseCategory(c.code) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("${c.icon}  ${c.label}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(c.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Surface(color = HealioTealLight, shape = MaterialTheme.shapes.medium) {
        Text(
            "Mengalami muntah darah, BAB hitam, sangat lemas, atau nyeri perut hebat? Jangan menunggu — hubungi 119 atau segera ke IGD.",
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun QuestionCard(badge: String, danger: Boolean, question: SymptomInfo, onYes: () -> Unit, onNo: () -> Unit) {
    var explain by remember(question.code) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(badge, style = MaterialTheme.typography.labelMedium, color = if (danger) DangerRed else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                if (explain) "Sembunyikan penjelasan" else "Apa maksudnya?",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { explain = !explain },
            )
            if (explain) Text(question.explanation.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onYes,
                    colors = if (danger) ButtonDefaults.buttonColors(containerColor = DangerRed) else ButtonDefaults.buttonColors(),
                    modifier = Modifier.weight(1f).height(54.dp),
                ) { Text("Ya") }
                OutlinedButton(onClick = onNo, modifier = Modifier.weight(1f).height(54.dp)) { Text("Tidak") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextStep(vm: ScreeningViewModel, state: ScreeningUiState) {
    val facts = state.kb?.contextFacts.orEmpty()
    val f01 = facts.firstOrNull { it.code == "F01" }
    val f02 = facts.firstOrNull { it.code == "F02" }
    val f03 = facts.firstOrNull { it.code == "F03" }
    var custom by rememberSaveable { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(f01?.label ?: "Durasi gejala", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Sejak kapan keluhan ini dirasakan?", color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                f01?.quickChips.orEmpty().forEach { chip ->
                    FilterChip(
                        selected = custom.isEmpty() && state.durationDays == chip.value,
                        onClick = { custom = ""; vm.setDuration(chip.value) },
                        label = { Text(chip.label) },
                    )
                }
            }
            OutlinedTextField(
                value = custom,
                onValueChange = { v ->
                    val digits = v.filter(Char::isDigit).take(3)
                    custom = digits
                    if (digits.isNotEmpty()) vm.setDuration(digits.toInt())
                },
                label = { Text("Atau isi jumlah hari (0–365)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            CheckRow(
                checked = state.isVulnerable,
                onChange = vm::setVulnerable,
                title = f02?.label ?: "Kelompok rentan",
                desc = f02?.description.orEmpty(),
            )
            CheckRow(
                checked = state.hasAlarmSigns,
                onChange = vm::setAlarmSigns,
                title = f03?.label ?: "Tanda waspada",
                desc = f03?.description.orEmpty(),
            )
            Button(
                onClick = vm::confirmContext,
                enabled = state.durationDays != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Lanjut") }
        }
    }
}

@Composable
fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, title: String, desc: String) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Column(Modifier.padding(top = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SaveCard(state: ScreeningUiState, vm: ScreeningViewModel, onOpenSaved: (Long) -> Unit) {
    var consent by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.savedId != null) {
                Text("Hasil tersimpan di riwayat akun Anda.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                state.savedNotice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text(
                    "Dari riwayat, Anda dapat membagikan hasil ini ke dokter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { onOpenSaved(state.savedId) }, modifier = Modifier.fillMaxWidth()) { Text("Buka di riwayat") }
            } else {
                Text("Simpan ke riwayat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                CheckRow(
                    checked = consent,
                    onChange = { consent = it },
                    title = "Saya setuju hasil ini disimpan di akun Healio saya",
                    desc = "Jawaban, hasil, dan jejak penalaran disimpan di server Healio untuk riwayat dan pengingat cek ulang. " +
                        "Tidak dibagikan ke siapa pun tanpa izin Anda, dan dapat dihapus kapan saja. Memerlukan koneksi internet.",
                )
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = vm::save, enabled = consent && !state.saving, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.saving) "Menyimpan…" else "Simpan hasil")
                }
            }
            OutlinedButton(onClick = vm::restart, modifier = Modifier.fillMaxWidth()) { Text("Skrining baru") }
        }
    }
}
