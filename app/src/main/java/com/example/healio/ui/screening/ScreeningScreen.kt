package com.example.healio.ui.screening

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.domain.COMPLAINT_CATEGORIES
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.model.SymptomInfo
import com.example.healio.ui.result.EmergencyResultScreen
import com.example.healio.ui.result.TriageResultScreen
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight

@Composable
fun ScreeningScreen(
    vm: ScreeningViewModel,
    emergencyContactName: String?,
    emergencyContactPhone: String?,
    onSaveEmergencyContact: (name: String, phone: String) -> Unit,
    onOpenSaved: (Long) -> Unit,
    onExit: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                ScreeningEffect.ExitToHome -> onExit()
            }
        }
    }

    LaunchedEffect(state.step, state.redFlagIndex, state.symptomIndex) {
        scroll.scrollTo(0)
    }

    BackHandler(enabled = state.step != ScreeningStep.RESULT) {
        if (state.step == ScreeningStep.SUBJECT) vm.onEvent(ScreeningEvent.Back)
        else vm.onEvent(ScreeningEvent.Back)
    }

    if (state.kb == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    // Output Layer: S5 (T1 Darurat) atau S6 (T2/T3/R20 Hasil Triase)
    if (state.step == ScreeningStep.RESULT && state.result != null) {
        val result = state.result!!
        if (result.triageCode == "T1") {
            EmergencyResultScreen(
                result = result,
                kb = state.kb,
                emergencyContactName = emergencyContactName,
                emergencyContactPhone = emergencyContactPhone,
                syncNotice = state.syncNotice,
                onSaveEmergencyContact = onSaveEmergencyContact,
                onExitToHome = onExit,
            )
        } else {
            TriageResultScreen(
                result = result,
                kb = state.kb,
                savedServerId = state.savedServerId,
                syncedOnline = state.syncedOnline,
                syncNotice = state.syncNotice,
                isSyncing = state.isCommitting,
                onRetrySync = { vm.onEvent(ScreeningEvent.RetryCommitSync) },
                onShareToDoctor = onOpenSaved,
                onRestart = { vm.onEvent(ScreeningEvent.Restart) },
                onExitToHome = onExit,
            )
        }
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header tahap & tombol Batal
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val stageLabel = when (state.stageNumber) {
                1 -> "Tahap 1/3 · Tanda Bahaya"
                2 -> "Tahap 2/3 · Informasi Umum"
                else -> "Tahap 3/3 · Gejala"
            }
            Text(
                stageLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            IconButton(
                onClick = {
                    if (state.step == ScreeningStep.SUBJECT) onExit()
                    else vm.onEvent(ScreeningEvent.RequestCancel)
                }
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Batalkan skrining")
            }
        }

        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())

        // K6: Banner merah darurat menetap di setiap layar setelah red flag pertama dilaporkan
        if (state.hasReportedRedFlag) {
            RedFlagPersistentBanner(
                onSkipToResult = { vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag) },
            )
        }

        AnimatedContent(
            targetState = Triple(state.step, state.redFlagIndex, state.symptomIndex),
            label = "screening_step_transition",
        ) { (step, _, _) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    ScreeningStep.SUBJECT -> SubjectStep(state, vm)
                    ScreeningStep.RED_FLAG -> state.currentRedFlag?.let { q ->
                        RedFlagQuestionCard(
                            index = state.redFlagIndex + 1,
                            total = state.redFlags.size,
                            question = q,
                            onYes = { vm.onEvent(ScreeningEvent.AnswerRedFlag(true)) },
                            onNo = { vm.onEvent(ScreeningEvent.AnswerRedFlag(false)) },
                        )
                    }
                    ScreeningStep.CONTEXT -> ContextStep(state, vm)
                    ScreeningStep.COMPLAINT -> ComplaintMultiSelectStep(state, vm)
                    ScreeningStep.SYMPTOMS -> state.currentSymptom?.let { q ->
                        AdaptiveSymptomCard(
                            index = state.symptomIndex + 1,
                            total = state.symptoms.size,
                            question = q,
                            answerType = state.currentAnswerType,
                            onSelectOption = { vm.onEvent(ScreeningEvent.AnswerSymptom(it)) },
                        )
                    }
                    ScreeningStep.RESULT -> Unit
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { vm.onEvent(ScreeningEvent.Back) }) {
                Text(if (state.step == ScreeningStep.SUBJECT) "← Beranda" else "← Kembali")
            }
            if (state.step != ScreeningStep.SUBJECT) {
                TextButton(onClick = { vm.onEvent(ScreeningEvent.RequestCancel) }) {
                    Text("Batal", color = DangerRed)
                }
            }
        }
    }

    // Dialog Batal: Simpan draf atau Buang (sesuai diagram & T10)
    if (state.showCancelDialog) {
        AlertDialog(
            onDismissRequest = { vm.onEvent(ScreeningEvent.DismissCancelDialog) },
            title = { Text("Batalkan skrining?") },
            text = { Text("Anda dapat menyimpan jawaban sejauh ini sebagai draf untuk dilanjutkan nanti, atau membuangnya.") },
            confirmButton = {
                Button(onClick = { vm.onEvent(ScreeningEvent.SaveDraftAndExit) }) {
                    Text("Simpan draf")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.onEvent(ScreeningEvent.DiscardDraftAndExit) }) {
                    Text("Buang", color = DangerRed)
                }
            },
        )
    }
}

/** K6: Banner merah menetap dengan tombol 119 + "Lewati sisa pertanyaan & lihat hasil". */
@Composable
private fun RedFlagPersistentBanner(onSkipToResult: () -> Unit) {
    val context = LocalContext.current
    Surface(
        color = DangerRed,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = Color.White)
                Text(
                    "Anda melaporkan tanda bahaya. Jangan menunda: Hubungi 119.",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = DangerRed),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Hubungi 119", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSkipToResult,
                    border = BorderStroke(1.dp, Color.White),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Lewati & lihat hasil", maxLines = 1)
                }
            }
        }
    }
}

/** Step 1: Skrining untuk siapa? (Diri sendiri / Anggota keluarga — T09). */
@Composable
private fun SubjectStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    var mode by rememberSaveable { mutableStateOf("SELF") }
    var ageInput by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf<String?>(null) }

    val age = ageInput.toIntOrNull()
    val familyValid = age != null && age in 0..120 && gender != null

    Text(
        "Skrining ini untuk siapa?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        "Usia dan jenis kelamin subjek membantu menyesuaikan pertanyaan tanda bahaya dan faktor usia rentan.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Card(
        onClick = { mode = "SELF" },
        colors = CardDefaults.cardColors(
            containerColor = if (mode == "SELF") HealioTealLight else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (mode == "SELF") 2.dp else 1.dp, if (mode == "SELF") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text("Diri sendiri", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                val info = buildString {
                    append("Memakai data profil akun Anda")
                    state.selfProfileSubject.ageYears?.let { append(" · Usia $it tahun") }
                    state.selfProfileSubject.gender?.let { append(if (it == "L") " · Laki-laki" else " · Perempuan") }
                }
                Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    Card(
        onClick = { mode = "FAMILY" },
        colors = CardDefaults.cardColors(
            containerColor = if (mode == "FAMILY") HealioTealLight else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (mode == "FAMILY") 2.dp else 1.dp, if (mode == "FAMILY") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Anggota keluarga / Anak", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("Isi usia & jenis kelamin subjek yang mengalami keluhan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (mode == "FAMILY") {
                OutlinedTextField(
                    value = ageInput,
                    onValueChange = { ageInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("Usia subjek (tahun, 0–120)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.selectableGroup()) {
                    listOf("L" to "Laki-laki", "P" to "Perempuan").forEach { (code, label) ->
                        Row(
                            Modifier.selectable(selected = gender == code, role = Role.RadioButton, onClick = { gender = code })
                                .padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = gender == code, onClick = null)
                            Text(label, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }

    Button(
        onClick = {
            val selectedGender = gender
            if (mode == "SELF") vm.onEvent(ScreeningEvent.SelectSelfSubject)
            else if (age != null && age in 0..120 && selectedGender != null) {
                vm.onEvent(ScreeningEvent.SelectFamilySubject(age, selectedGender))
            }
        },
        enabled = mode == "SELF" || familyValid,
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Text("Mulai Pemeriksaan Tanda Bahaya")
    }
}

@Composable
private fun RedFlagQuestionCard(
    index: Int,
    total: Int,
    question: SymptomInfo,
    onYes: () -> Unit,
    onNo: () -> Unit,
) {
    var explain by remember(question.code) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Tanda Bahaya · $index/$total",
                style = MaterialTheme.typography.labelMedium,
                color = DangerRed,
                fontWeight = FontWeight.Bold,
            )
            Text(question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                if (explain) "Sembunyikan penjelasan" else "Apa maksudnya?",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { explain = !explain },
            )
            if (explain) {
                Surface(color = DangerBg, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        question.explanation.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onYes,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(54.dp),
                ) { Text("Ya", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = onNo,
                    modifier = Modifier.weight(1f).height(54.dp),
                ) { Text("Tidak") }
            }
        }
    }
}

/** Tahap 2: Fakta Kontekstual (F01 Durasi, F02 Kelompok Rentan, F03 Tanda Waspada, F04 Risiko Obat NSAID). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    val chips = listOf(
        "< 3 hari" to 1,
        "3–6 hari" to 4,
        "7–13 hari" to 10,
        "14–20 hari" to 14,
        "≥ 21 hari" to 21,
    )
    val presetDays = remember { chips.map { it.second }.toSet() }
    var custom by rememberSaveable(state.sessionUuid) {
        mutableStateOf(state.durationDays?.takeIf { it !in presetDays }?.toString().orEmpty())
    }
    val visibleVulnerableOptions = remember(state.subject.gender) {
        ContextFactorCatalog.vulnerableOptions.filter { !it.femaleOnly || state.subject.gender == "P" }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Informasi Umum & Faktor Risiko", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Sejak kapan keluhan ini dirasakan? (F01)", fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { (label, days) ->
                    FilterChip(
                        selected = custom.isEmpty() && state.durationDays == days,
                        onClick = { custom = ""; vm.onEvent(ScreeningEvent.SetDuration(days)) },
                        label = { Text(label) },
                    )
                }
            }
            OutlinedTextField(
                value = custom,
                onValueChange = { v ->
                    val digits = v.filter(Char::isDigit).take(3)
                    custom = digits
                    vm.onEvent(ScreeningEvent.SetDuration(digits.toIntOrNull()))
                },
                label = { Text("Atau isi jumlah hari (0–365)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // F02 — Kelompok Rentan (usia otomatis terpisah sebagai banner read-only + pilihan spesifik)
            Text("Kondisi Kelompok Rentan (F02)", fontWeight = FontWeight.SemiBold)
            if (state.subject.isVulnerableByAge) {
                Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Usia subjek (${state.subject.ageYears} tahun) otomatis tercatat sebagai kelompok rentan (F02).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            if (state.isVulnerableManual && state.selectedVulnerableItems.isEmpty()) {
                CheckRow(
                    checked = true,
                    onChange = { vm.onEvent(ScreeningEvent.SetVulnerableManual(it)) },
                    title = "Kelompok rentan (dari pengaturan profil akun)",
                    desc = "Hilangkan centang jika kondisi kelompok rentan sudah tidak berlaku untuk skrining ini.",
                )
            }
            visibleVulnerableOptions.forEach { opt ->
                CheckRow(
                    checked = opt.id in state.selectedVulnerableItems,
                    onChange = { vm.onEvent(ScreeningEvent.ToggleVulnerableItem(opt.id)) },
                    title = opt.title,
                    desc = opt.description,
                )
            }

            // F03 — Tanda Waspada / Alarm Features (pilihan granular)
            Text("Tanda Waspada / Alarm Features (F03)", fontWeight = FontWeight.SemiBold)
            ContextFactorCatalog.alarmSignOptions.forEach { opt ->
                CheckRow(
                    checked = opt.id in state.selectedAlarmSigns,
                    onChange = { vm.onEvent(ScreeningEvent.ToggleAlarmSign(opt.id)) },
                    title = opt.title,
                    desc = opt.description,
                )
            }

            // F04 — Faktor Risiko Obat / Spesifik (pilihan granular)
            Text("Faktor Risiko Obat & Keluhan Khusus (F04)", fontWeight = FontWeight.SemiBold)
            ContextFactorCatalog.drugRiskOptions.forEach { opt ->
                CheckRow(
                    checked = opt.id in state.selectedDrugRiskItems,
                    onChange = { vm.onEvent(ScreeningEvent.ToggleDrugRiskItem(opt.id)) },
                    title = opt.title,
                    desc = opt.description,
                )
            }

            Button(
                onClick = { vm.onEvent(ScreeningEvent.ConfirmContext) },
                enabled = state.durationDays != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Lanjut Pilih Keluhan Utama") }
        }
    }
}

/** Pilih Keluhan Utama (Multi-Select sesuai diagram). */
@Composable
private fun ComplaintMultiSelectStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    Text(
        "Keluhan utama apa yang dirasakan?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        "Anda dapat memilih lebih dari satu keluhan yang sesuai.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    COMPLAINT_CATEGORIES.forEach { cat ->
        val selected = cat.code in state.selectedCategories
        Card(
            onClick = { vm.onEvent(ScreeningEvent.ToggleComplaint(cat.code)) },
            colors = CardDefaults.cardColors(
                containerColor = if (selected) HealioTealLight else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("${cat.icon}  ${cat.label}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(cat.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    Button(
        onClick = { vm.onEvent(ScreeningEvent.ConfirmComplaints) },
        enabled = state.selectedCategories.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Text("Lanjut ke Pertanyaan Gejala (${state.selectedCategories.size} dipilih)")
    }
}

/** Tahap 3: Pertanyaan Gejala Adaptif sesuai K5 (Ya/Tidak, Frekuensi, Intensitas 3 tingkat, Suhu, Bristol 1–7). */
@Composable
private fun AdaptiveSymptomCard(
    index: Int,
    total: Int,
    question: SymptomInfo,
    answerType: AnswerType,
    onSelectOption: (AnswerOption) -> Unit,
) {
    var explain by remember(question.code) { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Gejala · $index/$total (${question.code})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (answerType is AnswerType.Frequency) {
                Text(answerType.promptHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!question.explanation.isNullOrBlank()) {
                Text(
                    if (explain) "Sembunyikan penjelasan" else "Apa maksudnya?",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { explain = !explain },
                )
                if (explain) {
                    Text(question.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when (answerType) {
                is AnswerType.YesNo -> {
                    val yesOpt = answerType.options.first()
                    val noOpt = answerType.options.last()
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { onSelectOption(yesOpt) }, modifier = Modifier.weight(1f).height(54.dp)) {
                            Text(yesOpt.label)
                        }
                        OutlinedButton(onClick = { onSelectOption(noOpt) }, modifier = Modifier.weight(1f).height(54.dp)) {
                            Text(noOpt.label)
                        }
                    }
                }

                is AnswerType.BristolStool -> {
                    Text(
                        "Pilih bentuk feses yang paling mirip dengan kondisi Anda (Bristol Stool Chart 1–7):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    answerType.options.forEachIndexed { idx, opt ->
                        val typeNum = opt.id.substringAfter("bristol_").toIntOrNull() ?: (idx + 1)
                        val isHard = opt.cfUser >= 1.0
                        Card(
                            onClick = { onSelectOption(opt) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (isHard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BristolStoolIllustration(typeNumber = typeNum)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            opt.label,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isHard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Surface(
                                            color = if (isHard) HealioTealLight else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = MaterialTheme.shapes.extraSmall,
                                        ) {
                                            Text(
                                                bristolCategoryHint(typeNum),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isHard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        opt.subtitle.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                is AnswerType.Frequency,
                is AnswerType.Intensity3Level,
                is AnswerType.Temperature,
                -> {
                    answerType.options.forEach { opt ->
                        Card(
                            onClick = { onSelectOption(opt) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(opt.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                                opt.subtitle?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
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
