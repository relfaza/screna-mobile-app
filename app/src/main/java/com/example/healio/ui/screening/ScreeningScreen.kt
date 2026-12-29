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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.engine.AnswerOption
import com.example.healio.domain.engine.AnswerType
import com.example.healio.domain.engine.ScreeningPathwayCatalog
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
    onOpenFacilities: (String) -> Unit,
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

    LaunchedEffect(state.step, state.symptomIndex, state.inSecondaryPathway) {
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
                onOpenFacilities = onOpenFacilities,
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
        // Header tahap ringkas (4 tahap K13) & tombol Batal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val stageLabel = stringResource(
                when (state.stageNumber) {
                    1 -> R.string.screening_k13_stage_1
                    2 -> R.string.screening_k13_stage_2
                    3 -> R.string.screening_k13_stage_3
                    else -> R.string.screening_k13_stage_4
                }
            )
            ScrenaPillBadge(
                text = stageLabel,
                tone = if (state.step == ScreeningStep.RED_FLAG) ScrenaBadgeTone.DANGER else ScrenaBadgeTone.CYAN,
            )
            ScrenaIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.screening_cd_cancel),
                tintedBackground = true,
                onClick = {
                    if (state.step == ScreeningStep.COMPLAINT && state.primaryCategory == null) onExit()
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
            targetState = listOf(state.step, state.symptomIndex, state.inSecondaryPathway),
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
        ) { target ->
            val step = target[0] as ScreeningStep
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md)) {
                when (step) {
                    ScreeningStep.COMPLAINT -> ComplaintAndSubjectStep(state, vm)
                    ScreeningStep.RED_FLAG -> RedFlagChecklistStep(state, vm)
                    ScreeningStep.PATHWAY_OPENER -> PathwayOpenerStep(state, vm)
                    ScreeningStep.SYMPTOMS -> state.currentSymptomStep?.let { symStep ->
                        AdaptiveSymptomCard(
                            index = state.symptomIndex + 1,
                            total = state.activeSymptomSteps.size,
                            question = symStep.symptom,
                            displayQuestion = symStep.displayQuestion,
                            answerType = state.currentAnswerType,
                            onSelectOption = { vm.onEvent(ScreeningEvent.AnswerSymptom(it)) },
                        )
                    }
                    ScreeningStep.CONTEXT -> FocusedContextStep(state, vm)
                    ScreeningStep.ADDITIONAL_COMPLAINT -> AdditionalComplaintStep(state, vm)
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
                text = stringResource(if (state.step == ScreeningStep.COMPLAINT) R.string.screening_nav_home else R.string.screening_nav_back),
                leadingIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { vm.onEvent(ScreeningEvent.Back) },
            )
            if (state.step != ScreeningStep.COMPLAINT || state.primaryCategory != null) {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.action_cancel),
                    contentColor = ScrenaTheme.colors.dangerFg,
                    onClick = { vm.onEvent(ScreeningEvent.RequestCancel) },
                )
            }
        }
    }

    // Dialog Batal: Simpan draf atau Buang (T10)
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

/**
 * Langkah 1/4 (K13): Subjek (toggle kompak Diri Sendiri default / Anggota Keluarga) + Pilih 1 Keluhan Utama.
 * Memangkas 1 layar ekstra untuk 90% pengguna yang menskrining dirinya sendiri tanpa menghilangkan fitur T09.
 */
@Composable
private fun ComplaintAndSubjectStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    var familyMode by rememberSaveable(state.sessionUuid) { mutableStateOf(!state.subject.isSelf) }
    var ageInput by rememberSaveable(state.sessionUuid) {
        mutableStateOf(if (!state.subject.isSelf) state.subject.ageYears?.toString().orEmpty() else "")
    }
    var familyGender by rememberSaveable(state.sessionUuid) {
        mutableStateOf(if (!state.subject.isSelf) state.subject.gender else null)
    }

    val age = ageInput.toIntOrNull()
    val familyValid = age != null && age in 0..120 && familyGender != null
    val maleLabel = stringResource(R.string.screening_subject_gender_m)
    val femaleLabel = stringResource(R.string.screening_subject_gender_f)
    val selfAge = state.selfProfileSubject.ageYears?.let { stringResource(R.string.screening_subject_age_suffix, it) }.orEmpty()
    val selfGender = state.selfProfileSubject.gender?.let { " · " + if (it == "L") maleLabel else femaleLabel }.orEmpty()
    val selectedPrimary = setOfNotNull(state.primaryCategory)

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

    // Toggle subjek ringkas (T09)
    ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
        Text(
            text = stringResource(R.string.screening_subject_compact_label),
            style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ScrenaFilterChip(
                label = stringResource(R.string.screening_subject_self_title),
                selected = !familyMode,
                leadingIcon = Icons.Outlined.Person,
                onClick = {
                    familyMode = false
                    vm.onEvent(ScreeningEvent.SelectSelfSubject)
                },
            )
            ScrenaFilterChip(
                label = stringResource(R.string.screening_subject_family_short),
                selected = familyMode,
                leadingIcon = Icons.Outlined.FamilyRestroom,
                onClick = { familyMode = true },
            )
        }
        if (!familyMode) {
            Text(
                text = stringResource(R.string.screening_subject_self_base) + selfAge + selfGender,
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
        }
        AnimatedVisibility(visible = familyMode) {
            Column(
                modifier = Modifier.padding(top = ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                ScrenaTextField(
                    value = ageInput,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        ageInput = digits
                        val parsed = digits.toIntOrNull()
                        val g = familyGender
                        if (parsed != null && parsed in 0..120 && g != null) {
                            vm.onEvent(ScreeningEvent.SelectFamilySubject(parsed, g))
                        }
                    },
                    label = stringResource(R.string.screening_subject_age_label),
                    placeholder = stringResource(R.string.screening_subject_age_placeholder),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                    ScrenaFilterChip(
                        label = maleLabel,
                        selected = familyGender == "L",
                        onClick = {
                            familyGender = "L"
                            ageInput.toIntOrNull()?.takeIf { it in 0..120 }?.let {
                                vm.onEvent(ScreeningEvent.SelectFamilySubject(it, "L"))
                            }
                        },
                    )
                    ScrenaFilterChip(
                        label = femaleLabel,
                        selected = familyGender == "P",
                        onClick = {
                            familyGender = "P"
                            ageInput.toIntOrNull()?.takeIf { it in 0..120 }?.let {
                                vm.onEvent(ScreeningEvent.SelectFamilySubject(it, "P"))
                            }
                        },
                    )
                }
            }
        }
    }

    ComplaintAnatomyCard(
        selectedCategories = selectedPrimary,
        onToggleCategory = { vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(it)) },
    )

    ComplaintOptionGrid(
        selectedCategories = selectedPrimary,
        onToggleCategory = { vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(it)) },
        singleSelect = true,
    )

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_complaint_next_btn),
        enabled = state.primaryCategory != null && (!familyMode || familyValid),
        onClick = {
            if (familyMode && age != null && age in 0..120 && familyGender != null) {
                vm.onEvent(ScreeningEvent.SelectFamilySubject(age, familyGender!!))
            } else if (!familyMode) {
                vm.onEvent(ScreeningEvent.SelectSelfSubject)
            }
            vm.onEvent(ScreeningEvent.ConfirmComplaints)
        },
    )
}

/**
 * Langkah 2/4 (K13 + K6): 1 Layar Fokus Cek Tanda Bahaya Darurat (G17–G23, urut sesuai jalur keluhan).
 * Menggantikan 6–7 layar beruntun dengan 1 layar kontras tinggi + tombol konfirmasi penyangkalan eksplisit.
 */
@Composable
private fun RedFlagChecklistStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    var expandedCode by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        Text(
            text = stringResource(R.string.screening_rf_checklist_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_rf_checklist_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
        state.redFlags.forEach { rf ->
            val checked = rf.code in state.selectedRedFlags
            val isExpanded = expandedCode == rf.code
            val borderColor = if (checked) ScrenaTheme.colors.dangerSolid else ScrenaTheme.colors.hairline
            val bgColor = if (checked) ScrenaTheme.colors.dangerBg else MaterialTheme.colorScheme.surface

            Surface(
                onClick = { vm.onEvent(ScreeningEvent.ToggleRedFlag(rf.code)) },
                shape = RoundedCornerShape(ScrenaTheme.radius.card),
                color = bgColor,
                border = BorderStroke(if (checked) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { selected = checked },
            ) {
                Column(
                    modifier = Modifier.padding(ScrenaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleRedFlag(rf.code)) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ScrenaTheme.colors.dangerSolid,
                                checkmarkColor = Color.White,
                            ),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = rf.label,
                                style = ScrenaTheme.textScale.headline,
                                color = if (checked) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = rf.question,
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!rf.explanation.isNullOrBlank()) {
                                ScrenaTertiaryButton(
                                    text = stringResource(
                                        if (isExpanded) R.string.screening_explain_hide else R.string.screening_explain_show
                                    ),
                                    leadingIcon = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentColor = if (checked) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
                                    onClick = { expandedCode = if (isExpanded) null else rf.code },
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = isExpanded && !rf.explanation.isNullOrBlank()) {
                        ScrenaBanner(
                            message = rf.explanation.orEmpty(),
                            tone = ScrenaBannerTone.DANGER,
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    if (state.hasReportedRedFlag) {
        ScrenaDestructiveButton(
            text = stringResource(R.string.screening_rf_go_er_now),
            solid = true,
            leadingIcon = Icons.Outlined.WarningAmber,
            onClick = { vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag) },
        )
        ScrenaSecondaryButton(
            text = stringResource(R.string.screening_rf_continue_for_er_notes),
            onClick = { vm.onEvent(ScreeningEvent.ConfirmRedFlags) },
        )
    } else {
        ScrenaPrimaryButton(
            text = stringResource(R.string.screening_rf_none_continue),
            leadingIcon = Icons.Outlined.CheckCircle,
            onClick = { vm.onEvent(ScreeningEvent.ConfirmRedFlags) },
        )
    }
}

/**
 * Langkah 4/4 (K13): 1 Layar Dinamis Durasi (F01) & Faktor Risiko Penentu Triase (F02, F03, F04, E02/E05/E10/E11/E09).
 * Menggabungkan Context + Triggers dengan hanya 2–4 butir bernilai klinis tinggi per jalur.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusedContextStep(state: ScreeningUiState, vm: ScreeningViewModel) {
    val chips = state.durationChips
    val presetDays = remember(chips) { chips.map { it.value }.toSet() }
    var custom by rememberSaveable(state.sessionUuid) {
        mutableStateOf(state.durationDays?.takeIf { it !in presetDays }?.toString().orEmpty())
    }
    val visibleVulnerableOptions = remember(state.subject.isReproductiveFemale) {
        ContextFactorCatalog.vulnerableOptions.filter { !it.femaleOnly || state.subject.isReproductiveFemale }
    }
    val activeLabel = complaintLabel(state.primaryCategory)

    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
        ScrenaPillBadge(
            text = stringResource(R.string.screening_triggers_pathway_badge, activeLabel),
            tone = ScrenaBadgeTone.CYAN,
        )
        Text(
            text = stringResource(R.string.screening_k13_context_title),
            style = ScrenaTheme.textScale.title1,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.screening_k13_context_subtitle),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    // 1. Durasi keluhan (F01 — chip cepat sesuai ambang triase jalur)
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_context_duration_title),
            style = ScrenaTheme.textScale.headline,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
        ) {
            chips.forEach { chip ->
                ScrenaFilterChip(
                    label = chip.label,
                    selected = custom.isEmpty() && state.durationDays == chip.value,
                    onClick = { custom = ""; vm.onEvent(ScreeningEvent.SetDuration(chip.value)) },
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

    // 2. Kelompok rentan ringkas (F02 — usia <5 / >=60 otomatis)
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

    // 3. Tanda Waspada & Risiko Spesifik Jalur (Hanya 2–4 item penentu triase!)
    ScrenaCard {
        Text(
            text = stringResource(R.string.screening_k13_risks_title),
            style = ScrenaTheme.textScale.headline,
        )
        Text(
            text = stringResource(R.string.screening_k13_risks_subtitle),
            style = ScrenaTheme.textScale.caption1,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.activeRiskItems.forEach { item ->
            ScrenaCheckRow(
                checked = item.id in state.selectedRiskItemIds,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleRiskItem(item)) },
                title = item.title,
                subtitle = item.description,
            )
        }

        // E11: otomatis dari profil (T38) atau tampil kondisional saat E10 dicentang
        val hasProfileAllergy = !state.allergyNote.isNullOrBlank()
        val e10Checked = "E10" in state.selectedTriggers
        if (hasProfileAllergy) {
            ScrenaBanner(
                message = stringResource(R.string.screening_k13_allergy_from_profile, state.allergyNote.orEmpty()),
                tone = ScrenaBannerTone.INFO,
            )
        } else if (e10Checked) {
            ScrenaCheckRow(
                checked = state.hasAllergyHistory,
                onCheckedChange = { vm.onEvent(ScreeningEvent.SetAllergyHistory(it)) },
                title = stringResource(R.string.screening_context_e11_title),
                subtitle = stringResource(R.string.screening_context_e11_desc),
            )
        }
    }

    // 4. E09: Jam terakhir makan/minum — HANYA muncul bila ada indikasi IGD/nyeri kanan bawah
    if (state.showLastMealInput) {
        ScrenaCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
                Text(
                    text = stringResource(R.string.screening_e09_title),
                    style = ScrenaTheme.textScale.headline,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.screening_e09_desc),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
            ) {
                ScreeningPathwayCatalog.LAST_MEAL_QUICK_OPTIONS.forEach { option ->
                    ScrenaFilterChip(
                        label = option,
                        selected = state.lastMealTime == option,
                        onClick = {
                            val next = if (state.lastMealTime == option) "" else option
                            vm.onEvent(ScreeningEvent.SetLastMealTime(next))
                        },
                    )
                }
            }
            ScrenaTextField(
                value = state.lastMealTime,
                onValueChange = { vm.onEvent(ScreeningEvent.SetLastMealTime(it)) },
                label = stringResource(R.string.screening_e09_field_label),
                placeholder = stringResource(R.string.screening_e09_field_placeholder),
            )
        }
    }

    Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

    ScrenaPrimaryButton(
        text = stringResource(R.string.screening_k13_submit_btn),
        enabled = state.durationDays != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate) },
    )

    // Opsi keluhan tambahan opsional (tidak memaksa layar ekstra bagi pasien dengan 1 keluhan)
    if (state.secondaryCategory == null) {
        ScrenaTertiaryButton(
            text = stringResource(R.string.screening_k13_add_other_complaint),
            leadingIcon = Icons.Outlined.AddCircleOutline,
            onClick = { vm.onEvent(ScreeningEvent.OpenAdditionalComplaint) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Tahap 3: Pertanyaan Gejala Adaptif sesuai K5 & K13 (Ya/Tidak, Frekuensi, Intensitas 3 tingkat, Suhu, Bristol 1–7). */
@Composable
private fun AdaptiveSymptomCard(
    index: Int,
    total: Int,
    question: SymptomInfo,
    displayQuestion: String,
    answerType: AnswerType,
    onSelectOption: (AnswerOption) -> Unit,
) {
    var explain by remember(question.code) { mutableStateOf(false) }

    ScrenaCard(contentPadding = ScrenaTheme.spacing.lg) {
        ScrenaPillBadge(
            text = stringResource(R.string.screening_symptom_badge_clean, index, total),
            tone = ScrenaBadgeTone.CYAN,
        )
        Text(
            text = displayQuestion,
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
