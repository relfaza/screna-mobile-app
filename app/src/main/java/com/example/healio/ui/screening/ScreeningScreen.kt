package com.example.healio.ui.screening

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.domain.COMPLAINT_CATEGORIES
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.model.SymptomInfo
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaIconButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaProgressBar
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.result.EmergencyResultScreen
import com.example.healio.ui.result.TriageResultScreen
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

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
    val reducedMotion = rememberReducedMotion()
    val motion = ScrenaTheme.motion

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

    BackHandler {
        vm.onEvent(ScreeningEvent.Back)
    }

    if (state.kb == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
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
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(scroll)
            .padding(
                horizontal = ScrenaTheme.spacing.screenHorizontal,
                vertical = ScrenaTheme.spacing.md,
            ),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
    ) {
        // Header tahap & tombol Batal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val stageLabel = stringResource(
                when (state.stageNumber) {
                    1 -> R.string.screening_stage_1
                    2 -> R.string.screening_stage_2
                    else -> R.string.screening_stage_3
                }
            )
            ScrenaPillBadge(text = stageLabel, tone = ScrenaBadgeTone.CYAN)
            ScrenaIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.screening_cd_cancel),
                tintedBackground = true,
                onClick = {
                    if (state.step == ScreeningStep.SUBJECT) onExit()
                    else vm.onEvent(ScreeningEvent.RequestCancel)
                },
            )
        }

        ScrenaProgressBar(
            progress = state.progress,
            color = if (state.hasReportedRedFlag) ScrenaTheme.colors.dangerSolid else MaterialTheme.colorScheme.primary,
        )

        // K6: Banner merah darurat menetap di setiap layar setelah red flag pertama dilaporkan
        if (state.hasReportedRedFlag) {
            RedFlagPersistentBanner(
                onSkipToResult = { vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag) },
            )
        }

        AnimatedContent(
            targetState = Triple(state.step, state.redFlagIndex, state.symptomIndex),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(motion.standardTween(true)) togetherWith fadeOut(motion.exitTween(true))
                } else {
                    (fadeIn(motion.standardTween(false)) +
                        slideInHorizontally(motion.standardTween(false)) { it / 16 })
                        .togetherWith(
                            fadeOut(motion.fastTween(false)) +
                                slideOutHorizontally(motion.fastTween(false)) { -it / 24 }
                        )
                }
            },
            label = "screening_step_transition",
        ) { (step, _, _) ->
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md)) {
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScrenaTertiaryButton(
                text = stringResource(if (state.step == ScreeningStep.SUBJECT) R.string.screening_nav_home else R.string.screening_nav_back),
                leadingIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { vm.onEvent(ScreeningEvent.Back) },
            )
            if (state.step != ScreeningStep.SUBJECT) {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.action_cancel),
                    contentColor = ScrenaTheme.colors.dangerFg,
                    onClick = { vm.onEvent(ScreeningEvent.RequestCancel) },
                )
            }
        }
    }

    // Dialog Batal: Simpan draf atau Buang (sesuai diagram & T10)
    if (state.showCancelDialog) {
        ScrenaDialog(
            onDismissRequest = { vm.onEvent(ScreeningEvent.DismissCancelDialog) },
            title = stringResource(R.string.screening_cancel_dialog_title),
            message = stringResource(R.string.screening_cancel_dialog_body),
            confirmLabel = stringResource(R.string.screening_cancel_save_draft),
            onConfirm = { vm.onEvent(ScreeningEvent.SaveDraftAndExit) },
            dismissLabel = stringResource(R.string.screening_cancel_discard),
            onDismiss = { vm.onEvent(ScreeningEvent.DiscardDraftAndExit) },
        )
    }
}

/** K6: Banner merah menetap dengan tombol 119 + "Lewati & lihat hasil". */
@Composable
private fun RedFlagPersistentBanner(onSkipToResult: () -> Unit) {
    val context = LocalContext.current
    Surface(
        color = ScrenaTheme.colors.dangerSolid,
        shape = RoundedCornerShape(ScrenaTheme.radius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(ScrenaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
                Text(
                    text = stringResource(R.string.screening_k6_banner_msg),
                    color = Color.White,
                    style = ScrenaTheme.textScale.subheadline,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) }
                    },
                    shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ScrenaTheme.colors.dangerSolid),
                    modifier = Modifier.weight(1f).height(ScrenaTheme.spacing.compactButtonHeight),
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(ScrenaTheme.iconSize.xs))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_call_119),
                        style = ScrenaTheme.textScale.caption1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onSkipToResult,
                    shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(ScrenaTheme.spacing.compactButtonHeight),
                ) {
                    Text(
                        text = stringResource(R.string.screening_k6_skip_btn),
                        style = ScrenaTheme.textScale.caption1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
    val maleLabel = stringResource(R.string.screening_subject_gender_m)
    val femaleLabel = stringResource(R.string.screening_subject_gender_f)
    val selfBase = stringResource(R.string.screening_subject_self_base)
    val ageSuffix = state.selfProfileSubject.ageYears?.let { stringResource(R.string.screening_subject_age_suffix, it) }.orEmpty()
    val genderSuffix = state.selfProfileSubject.gender?.let { " · " + if (it == "L") maleLabel else femaleLabel }.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_subject_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_subject_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val selfSelected = mode == "SELF"
    val selfContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selfSelected) MaterialTheme.colorScheme.primary else ScrenaTheme.colors.cyanTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = if (selfSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.screening_subject_self_title),
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = selfBase + ageSuffix + genderSuffix,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selfSelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
        }
    }
    if (selfSelected) ScrenaTintedCard(onClick = { mode = "SELF" }) { selfContent() }
    else ScrenaCard(onClick = { mode = "SELF" }) { selfContent() }

    val familySelected = mode == "FAMILY"
    val familyContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (familySelected) MaterialTheme.colorScheme.primary else ScrenaTheme.colors.cyanTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FamilyRestroom,
                    contentDescription = null,
                    tint = if (familySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.screening_subject_family_title),
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.screening_subject_family_desc),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (familySelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
        }
        AnimatedVisibility(visible = familySelected) {
            Column(
                modifier = Modifier.padding(top = ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                ScrenaTextField(
                    value = ageInput,
                    onValueChange = { ageInput = it.filter(Char::isDigit).take(3) },
                    label = stringResource(R.string.screening_subject_age_label),
                    placeholder = stringResource(R.string.screening_subject_age_placeholder),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                    ScrenaFilterChip(
                        label = maleLabel,
                        selected = gender == "L",
                        onClick = { gender = "L" },
                    )
                    ScrenaFilterChip(
                        label = femaleLabel,
                        selected = gender == "P",
                        onClick = { gender = "P" },
                    )
                }
            }
        }
    }
    if (familySelected) ScrenaTintedCard(onClick = { mode = "FAMILY" }) { familyContent() }
    else ScrenaCard(onClick = { mode = "FAMILY" }) { familyContent() }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_subject_start_btn),
        enabled = mode == "SELF" || familyValid,
        onClick = {
            val selectedGender = gender
            if (mode == "SELF") vm.onEvent(ScreeningEvent.SelectSelfSubject)
            else if (age != null && age in 0..120 && selectedGender != null) {
                vm.onEvent(ScreeningEvent.SelectFamilySubject(age, selectedGender))
            }
        },
    )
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

    ScrenaCard(contentPadding = ScrenaTheme.spacing.lg) {
        ScrenaPillBadge(
            text = stringResource(R.string.screening_rf_badge, index, total),
            tone = ScrenaBadgeTone.DANGER,
        )
        Text(
            text = question.question,
            style = ScrenaTheme.textScale.title2,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ScrenaTertiaryButton(
            text = stringResource(if (explain) R.string.screening_explain_hide else R.string.screening_explain_show),
            leadingIcon = Icons.AutoMirrored.Outlined.HelpOutline,
            onClick = { explain = !explain },
        )
        AnimatedVisibility(visible = explain) {
            ScrenaBanner(
                message = question.explanation.orEmpty(),
                tone = ScrenaBannerTone.DANGER,
            )
        }
        Spacer(Modifier.height(ScrenaTheme.spacing.xs))
        Row(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ScrenaDestructiveButton(
                text = stringResource(R.string.screening_answer_yes),
                solid = true,
                onClick = onYes,
                modifier = Modifier.weight(1f),
            )
            ScrenaSecondaryButton(
                text = stringResource(R.string.screening_answer_no),
                onClick = onNo,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Tahap 2: Fakta Kontekstual (F01 Durasi, F02 Kelompok Rentan, F03 Tanda Waspada, F04 Risiko Obat NSAID). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    val chips = listOf(
        stringResource(R.string.screening_duration_lt3) to 1,
        stringResource(R.string.screening_duration_3_6) to 4,
        stringResource(R.string.screening_duration_7_13) to 10,
        stringResource(R.string.screening_duration_14_20) to 14,
        stringResource(R.string.screening_duration_ge21) to 21,
    )
    val presetDays = remember { setOf(1, 4, 10, 14, 21) }
    var custom by rememberSaveable(state.sessionUuid) {
        mutableStateOf(state.durationDays?.takeIf { it !in presetDays }?.toString().orEmpty())
    }
    val visibleVulnerableOptions = remember(state.subject.gender) {
        ContextFactorCatalog.vulnerableOptions.filter { !it.femaleOnly || state.subject.gender == "P" }
    }

    Text(
        text = stringResource(R.string.screening_context_title),
        style = ScrenaTheme.textScale.title1,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )

    // F01 Durasi
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_context_duration_title),
            style = ScrenaTheme.textScale.headline,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
        ) {
            chips.forEach { (label, days) ->
                ScrenaFilterChip(
                    label = label,
                    selected = custom.isEmpty() && state.durationDays == days,
                    onClick = { custom = ""; vm.onEvent(ScreeningEvent.SetDuration(days)) },
                )
            }
        }
        ScrenaTextField(
            value = custom,
            onValueChange = { v ->
                val digits = v.filter(Char::isDigit).take(3)
                custom = digits
                vm.onEvent(ScreeningEvent.SetDuration(digits.toIntOrNull()))
            },
            label = stringResource(R.string.screening_duration_custom_label),
            placeholder = stringResource(R.string.screening_duration_custom_placeholder),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }

    // F02 Kelompok Rentan
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_context_f02_title),
            style = ScrenaTheme.textScale.headline,
        )
        if (state.subject.isVulnerableByAge) {
            ScrenaBanner(
                message = stringResource(R.string.screening_context_f02_age_auto, state.subject.ageYears ?: 0),
                tone = ScrenaBannerTone.INFO,
            )
        }
        if (state.isVulnerableManual && state.selectedVulnerableItems.isEmpty()) {
            ScrenaCheckRow(
                checked = true,
                onCheckedChange = { vm.onEvent(ScreeningEvent.SetVulnerableManual(it)) },
                title = stringResource(R.string.screening_context_f02_profile_title),
                subtitle = stringResource(R.string.screening_context_f02_profile_desc),
            )
        }
        visibleVulnerableOptions.forEach { opt ->
            ScrenaCheckRow(
                checked = opt.id in state.selectedVulnerableItems,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleVulnerableItem(opt.id)) },
                title = opt.title,
                subtitle = opt.description,
            )
        }
    }

    // F03 Tanda Waspada
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_context_f03_title),
            style = ScrenaTheme.textScale.headline,
        )
        ContextFactorCatalog.alarmSignOptions.forEach { opt ->
            ScrenaCheckRow(
                checked = opt.id in state.selectedAlarmSigns,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleAlarmSign(opt.id)) },
                title = opt.title,
                subtitle = opt.description,
            )
        }
    }

    // F04 Risiko Obat
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_context_f04_title),
            style = ScrenaTheme.textScale.headline,
        )
        ContextFactorCatalog.drugRiskOptions.forEach { opt ->
            ScrenaCheckRow(
                checked = opt.id in state.selectedDrugRiskItems,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleDrugRiskItem(opt.id)) },
                title = opt.title,
                subtitle = opt.description,
            )
        }
    }

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_context_next_btn),
        enabled = state.durationDays != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmContext) },
    )
}

/** Pilih Keluhan Utama (Multi-Select sesuai diagram). */
@Composable
private fun ComplaintMultiSelectStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_complaint_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_complaint_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    COMPLAINT_CATEGORIES.forEach { cat ->
        val selected = cat.code in state.selectedCategories
        val rowContent: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${cat.icon}  ${cat.label}",
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = cat.hint,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(R.string.screening_complaint_cd_selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.md),
                    )
                }
            }
        }
        if (selected) {
            ScrenaTintedCard(onClick = { vm.onEvent(ScreeningEvent.ToggleComplaint(cat.code)) }) { rowContent() }
        } else {
            ScrenaCard(onClick = { vm.onEvent(ScreeningEvent.ToggleComplaint(cat.code)) }) { rowContent() }
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_complaint_next_btn, state.selectedCategories.size),
        enabled = state.selectedCategories.isNotEmpty(),
        onClick = { vm.onEvent(ScreeningEvent.ConfirmComplaints) },
    )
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

    ScrenaCard(contentPadding = ScrenaTheme.spacing.lg) {
        ScrenaPillBadge(
            text = stringResource(R.string.screening_symptom_badge, index, total, question.code),
            tone = ScrenaBadgeTone.CYAN,
        )
        Text(
            text = question.question,
            style = ScrenaTheme.textScale.title2,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (answerType is AnswerType.Frequency) {
            Text(
                text = answerType.promptHint,
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!question.explanation.isNullOrBlank()) {
            ScrenaTertiaryButton(
                text = stringResource(if (explain) R.string.screening_explain_hide else R.string.screening_explain_show),
                leadingIcon = Icons.AutoMirrored.Outlined.HelpOutline,
                onClick = { explain = !explain },
            )
            AnimatedVisibility(visible = explain) {
                ScrenaBanner(
                    message = question.explanation,
                    tone = ScrenaBannerTone.INFO,
                )
            }
        }

        Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

        when (answerType) {
            is AnswerType.YesNo -> {
                val yesOpt = answerType.options.first()
                val noOpt = answerType.options.last()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScrenaPrimaryButton(
                        text = yesOpt.label,
                        onClick = { onSelectOption(yesOpt) },
                        modifier = Modifier.weight(1f),
                    )
                    ScrenaSecondaryButton(
                        text = noOpt.label,
                        onClick = { onSelectOption(noOpt) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            is AnswerType.BristolStool -> {
                Text(
                    text = stringResource(R.string.screening_bristol_prompt),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                answerType.options.forEachIndexed { idx, opt ->
                    val typeNum = opt.id.substringAfter("bristol_").toIntOrNull() ?: (idx + 1)
                    val isHard = opt.cfUser >= 1.0
                    ScrenaCard(
                        onClick = { onSelectOption(opt) },
                        containerColor = if (isHard) ScrenaTheme.colors.surfaceTinted else ScrenaTheme.colors.surfaceSubtle,
                        shadowElevation = 0.dp,
                        contentPadding = ScrenaTheme.spacing.sm,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                        ) {
                            BristolStoolIllustration(typeNumber = typeNum)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = ScrenaTheme.textScale.subheadline,
                                        color = if (isHard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    ScrenaPillBadge(
                                        text = bristolCategoryHint(typeNum),
                                        tone = if (isHard) ScrenaBadgeTone.CYAN else ScrenaBadgeTone.NEUTRAL,
                                    )
                                }
                                Text(
                                    text = opt.subtitle.orEmpty(),
                                    style = ScrenaTheme.textScale.caption1,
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
                    ScrenaCard(
                        onClick = { onSelectOption(opt) },
                        containerColor = ScrenaTheme.colors.surfaceSubtle,
                        shadowElevation = 0.dp,
                        contentPadding = ScrenaTheme.spacing.md,
                    ) {
                        Text(
                            text = opt.label,
                            style = ScrenaTheme.textScale.headline,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        opt.subtitle?.let {
                            Text(
                                text = it,
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Alias bersama untuk layar lain yang mengimpor CheckRow (mendelegasikan langsung ke ScrenaCheckRow). */
@Composable
fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, title: String, desc: String) {
    ScrenaCheckRow(
        title = title,
        subtitle = desc.takeIf { it.isNotBlank() },
        checked = checked,
        onCheckedChange = onChange,
    )
}
