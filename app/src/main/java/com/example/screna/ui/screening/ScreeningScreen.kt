package com.example.screna.ui.screening

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.screna.R
import com.example.screna.domain.COMPLAINT_CATEGORIES
import com.example.screna.domain.complaintLabel
import com.example.screna.domain.engine.AnswerOption
import com.example.screna.domain.engine.AnswerType
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.domain.model.SymptomInfo
import com.example.screna.ui.components.ScrenaAdaptiveGlassBackButton
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaCheckRow
import com.example.screna.ui.components.ScrenaDestructiveButton
import com.example.screna.ui.components.ScrenaDialog
import com.example.screna.ui.components.ScrenaFilterChip
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.components.ScrenaTertiaryButton
import com.example.screna.ui.components.ScrenaTextField
import com.example.screna.ui.result.EmergencyResultScreen
import com.example.screna.ui.result.TriageResultScreen
import com.example.screna.ui.theme.ScrenaTheme
import com.example.screna.ui.theme.rememberReducedMotion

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

    val isDark = ScrenaTheme.colors.isDark
    val canvasBg = screeningCanvasColor(isDark)

    if (state.kb == null) {
        Box(
            Modifier.fillMaxSize().background(canvasBg),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    // Output Layer: S5 (T1 Darurat) atau S6 (T2/T3/R20 Hasil Triase) tetap memakai tema hasilnya sendiri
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

    ScreeningLightStatusBarIcons(enabled = true)

    val onRequestCancel: () -> Unit = {
        if (state.step == ScreeningStep.COMPLAINT && state.primaryCategory == null) onExit()
        else vm.onEvent(ScreeningEvent.RequestCancel)
    }

    val density = LocalDensity.current
    val screeningBackdropLayer = rememberGraphicsLayer()
    var contentOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var headerPosInRoot by remember { mutableStateOf(Offset.Zero) }
    val statusTopFallbackPx = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp).roundToPx()
    }
    var headerHeightPx by remember { mutableIntStateOf(statusTopFallbackPx) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val headerBlurAlpha by animateFloatAsState(
        targetValue = if (scroll.value > 2) 1f else 0f,
        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
        label = "screening_header_blur_alpha",
    )
    val supportsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(modifier = Modifier.fillMaxSize().background(canvasBg)) {
        // Konten skrining yang digulir penuh di belakang Sticky Liquid Glass Header
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> contentOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    screeningBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(screeningBackdropLayer)
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scroll)
                    .navigationBarsPadding()
                    .padding(
                        start = ScrenaTheme.spacing.screenHorizontal,
                        end = ScrenaTheme.spacing.screenHorizontal,
                        top = headerHeightDp + 18.dp,
                        bottom = if (state.step == ScreeningStep.SYMPTOMS) 136.dp else 44.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when (step) {
                            ScreeningStep.COMPLAINT -> ComplaintAndSubjectStep(state, vm, onRequestCancel)
                            ScreeningStep.RED_FLAG -> RedFlagChecklistStep(state, vm, onRequestCancel)
                            ScreeningStep.PATHWAY_OPENER -> {
                                PathwayOpenerStep(state, vm)
                                AestheticWhiteCircleCancelButton(
                                    label = "Batal",
                                    onClick = onRequestCancel,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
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
                            ScreeningStep.CONTEXT -> FocusedContextStep(state, vm, onRequestCancel)
                            ScreeningStep.ADDITIONAL_COMPLAINT -> {
                                AdditionalComplaintStep(state, vm)
                                AestheticWhiteCircleCancelButton(
                                    label = "Batal",
                                    onClick = onRequestCancel,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            ScreeningStep.RESULT -> Unit
                        }
                    }
                }
            }
        }

        // Sticky Top Header dengan 4 segmen progres putih & tipis frosted blur saat digulir
        val stageLabel = stringResource(
            when (state.stageNumber) {
                1 -> R.string.screening_k13_stage_1
                2 -> R.string.screening_k13_stage_2
                3 -> R.string.screening_k13_stage_3
                else -> R.string.screening_k13_stage_4
            }
        ).replace('\u2014', '-').replace('\u2013', '-')

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onGloballyPositioned { coords -> headerPosInRoot = coords.positionInRoot() }
                .onSizeChanged { size -> headerHeightPx = size.height },
        ) {
            // Layer 1: Background Frosted Blur + warna kanvas solid (terpotong rapi di tepi bawah header)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds(),
            ) {
                if (supportsLiveBlur && headerBlurAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = headerBlurAlpha
                                renderEffect = BlurEffect(
                                    radiusX = 48f,
                                    radiusY = 48f,
                                    edgeTreatment = TileMode.Clamp,
                                )
                            }
                            .drawBehind {
                                if (screeningBackdropLayer.size.width > 0 && screeningBackdropLayer.size.height > 0) {
                                    translate(
                                        left = contentOriginInRoot.x - headerPosInRoot.x,
                                        top = contentOriginInRoot.y - headerPosInRoot.y,
                                    ) {
                                        drawLayer(screeningBackdropLayer)
                                    }
                                }
                            },
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            canvasBg.copy(
                                alpha = (if (supportsLiveBlur) 0.88f else 0.96f) * headerBlurAlpha,
                            )
                        ),
                )
            }

            // Layer 2: Foreground Tajam & Simetris (tanpa BlendMode.DstIn)
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = 10.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AestheticSegmentedProgressBar(
                        totalSteps = 4,
                        activeStep = state.stageNumber,
                        hasRedFlag = state.hasReportedRedFlag,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            ScrenaAdaptiveGlassBackButton(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(
                                    if (state.step == ScreeningStep.COMPLAINT) R.string.screening_nav_home
                                    else R.string.screening_nav_back
                                ),
                                tint = Color.White,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                borderColor = Color.White.copy(alpha = 0.30f),
                                onClick = { vm.onEvent(ScreeningEvent.Back) },
                            )
                        }
                        Text(
                            text = stageLabel,
                            style = ScrenaTheme.textScale.caption1.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                }
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = Color.White.copy(alpha = 0.18f * headerBlurAlpha),
                )
            }
        }

        // Tombol lingkaran putih ikonik [ X / Batal ] melayang di bawah untuk layar pertanyaan cepat
        if (state.step == ScreeningStep.SYMPTOMS) {
            AestheticWhiteCircleCancelButton(
                label = "Batal",
                onClick = onRequestCancel,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            )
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
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) }
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = ScrenaTheme.colors.dangerSolid,
                    ),
                    modifier = Modifier.weight(1f).height(ScrenaTheme.spacing.compactButtonHeight),
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(ScrenaTheme.iconSize.xs))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_call_119),
                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onSkipToResult,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(ScrenaTheme.spacing.compactButtonHeight),
                ) {
                    Text(
                        text = stringResource(R.string.screening_k6_skip_btn),
                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Langkah 1/4 (K13): Layar aesthetic fokus memilih 1 keluhan utama dalam bentuk pill putih putus-putus,
 * diikuti pemilih subjek kaca transparan dan peta tubuh 3D yang bisa dibuka kapan saja.
 */
@Composable
private fun ComplaintAndSubjectStep(
    state: ScreeningUiState,
    vm: ScreeningViewModel,
    onRequestCancel: () -> Unit,
) {
    var familyMode by rememberSaveable(state.sessionUuid) { mutableStateOf(!state.subject.isSelf) }
    var ageInput by rememberSaveable(state.sessionUuid) {
        mutableStateOf(if (!state.subject.isSelf) state.subject.ageYears?.toString().orEmpty() else "")
    }
    var familyGender by rememberSaveable(state.sessionUuid) {
        mutableStateOf(if (!state.subject.isSelf) state.subject.gender else null)
    }
    var showBodyMap by rememberSaveable(state.sessionUuid) { mutableStateOf(false) }

    val age = ageInput.toIntOrNull()
    val familyValid = age != null && age in 0..120 && familyGender != null
    val maleLabel = stringResource(R.string.screening_subject_gender_m)
    val femaleLabel = stringResource(R.string.screening_subject_gender_f)
    val selfBase = stringResource(R.string.screening_subject_self_base).trim()
    val selfAge = state.selfProfileSubject.ageYears?.let { ageVal ->
        stringResource(R.string.screening_subject_age_suffix, ageVal)
            .replace("·", "")
            .trim()
    }.orEmpty()
    val selfGender = state.selfProfileSubject.gender?.let { g ->
        if (g == "L") maleLabel else femaleLabel
    }.orEmpty()
    val selfSummaryLine = listOf(selfBase, selfAge, selfGender)
        .filter { it.isNotBlank() }
        .joinToString(" - ")
    val selectedPrimary = setOfNotNull(state.primaryCategory)

    Spacer(Modifier.height(6.dp))

    AestheticStepHeading(
        title = stringResource(R.string.screening_complaint_title),
        subtitle = stringResource(R.string.screening_complaint_subtitle),
    )

    Spacer(Modifier.height(6.dp))

    // 4 pill pilihan utama bertepi putih putus-putus langsung terlihat rapi di layar pertama
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        COMPLAINT_CATEGORIES.forEach { cat ->
            val style = complaintVisualStyle(cat.code)
            AestheticDashedPill(
                title = cat.label,
                subtitle = cat.hint,
                leadingDrawableRes = style.organIconRes,
                selected = cat.code == state.primaryCategory,
                onClick = { vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(cat.code)) },
            )
        }
    }

    // Pemilih subjek kompak kaca transparan (T09)
    val isDark = ScrenaTheme.colors.isDark
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val options = listOf(
                    Triple(0, stringResource(R.string.screening_subject_self_title), Icons.Outlined.Person),
                    Triple(1, stringResource(R.string.screening_subject_family_short), Icons.Outlined.FamilyRestroom),
                )
                options.forEach { (idx, label, icon) ->
                    val isSelected = (if (familyMode) 1 else 0) == idx
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Color.Transparent,
                        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
                        label = "subject_seg_bg_$idx",
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (isSelected) screeningWhiteButtonFg(isDark) else Color.White.copy(alpha = 0.90f),
                        animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
                        label = "subject_seg_fg_$idx",
                    )
                    val tabInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null,
                                onClick = {
                                    if (idx == 0) {
                                        familyMode = false
                                        vm.onEvent(ScreeningEvent.SelectSelfSubject)
                                    } else {
                                        familyMode = true
                                    }
                                },
                            )
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .padding(vertical = 10.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = pillFg, modifier = Modifier.size(16.dp))
                            Text(
                                text = label,
                                style = ScrenaTheme.textScale.caption1.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = pillFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (!familyMode) {
            Text(
                text = selfSummaryLine,
                style = ScrenaTheme.textScale.caption1,
                color = Color.White.copy(alpha = 0.80f),
                textAlign = TextAlign.Center,
            )
        }

        AnimatedVisibility(visible = familyMode) {
            AestheticGlassSectionCard(
                title = "Data Keluarga / Anak",
                subtitle = "Dipakai untuk menyesuaikan tanda bahaya dan kelompok usia rentan.",
                icon = Icons.Outlined.FamilyRestroom,
            ) {
                AestheticGlassTextField(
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
                    AestheticGlassChip(
                        label = maleLabel,
                        selected = familyGender == "L",
                        onClick = {
                            familyGender = "L"
                            ageInput.toIntOrNull()?.takeIf { it in 0..120 }?.let {
                                vm.onEvent(ScreeningEvent.SelectFamilySubject(it, "L"))
                            }
                        },
                    )
                    AestheticGlassChip(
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

    // Peta tubuh 3D tetap tersedia 100% dan tersinkronisasi dua arah dengan pill pilihan di atas
    AestheticTranslucentPillButton(
        text = if (showBodyMap) "Sembunyikan peta tubuh 3D" else "Tunjuk pada peta tubuh 3D",
        leadingIcon = if (showBodyMap) Icons.Rounded.KeyboardArrowUp else Icons.Outlined.AccessibilityNew,
        onClick = { showBodyMap = !showBodyMap },
    )

    AnimatedVisibility(visible = showBodyMap) {
        ComplaintAnatomyCard(
            selectedCategories = selectedPrimary,
            onToggleCategory = { vm.onEvent(ScreeningEvent.SelectPrimaryComplaint(it)) },
            onColoredCanvas = true,
        )
    }

    Spacer(Modifier.height(4.dp))

    AestheticWhitePillButton(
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

    AestheticWhiteCircleCancelButton(
        label = "Batal",
        onClick = onRequestCancel,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * Langkah 2/4 (K13 + K6): Cek tanda bahaya darurat pada kanvas biru tenang.
 * Item yang dicentang berubah menjadi kartu putih tegas bertepi merah agar tetap menonjol secara klinis.
 */
@Composable
private fun RedFlagChecklistStep(
    state: ScreeningUiState,
    vm: ScreeningViewModel,
    onRequestCancel: () -> Unit,
) {
    var expandedCode by remember { mutableStateOf<String?>(null) }

    AestheticStepHeading(
        title = stringResource(R.string.screening_rf_checklist_title),
        subtitle = stringResource(R.string.screening_rf_checklist_subtitle),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.redFlags.forEach { rf ->
            val checked = rf.code in state.selectedRedFlags
            val isExpanded = expandedCode == rf.code
            val borderColor by animateColorAsState(
                targetValue = if (checked) Color(0xFFFECACA) else Color.White.copy(alpha = 0.34f),
                animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
                label = "rf_border_${rf.code}",
            )
            val bgColor by animateColorAsState(
                targetValue = if (checked) Color(0xFFB91C1C).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.13f),
                animationSpec = ScrenaTheme.motion.fastTween(rememberReducedMotion()),
                label = "rf_bg_${rf.code}",
            )
            val rfInteraction = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(bgColor)
                    .border(width = if (checked) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(22.dp))
                    .semantics { selected = checked }
                    .clickable(
                        role = Role.Checkbox,
                        interactionSource = rfInteraction,
                        indication = null,
                        onClick = { vm.onEvent(ScreeningEvent.ToggleRedFlag(rf.code)) },
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (checked) Color.White else Color.Transparent)
                                .border(
                                    width = 1.6.dp,
                                    color = if (checked) Color.White else Color.White.copy(alpha = 0.80f),
                                    shape = RoundedCornerShape(7.dp),
                                ),
                        ) {
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(0xFFB91C1C),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = rf.label,
                                style = ScrenaTheme.textScale.headline.copy(fontSize = 15.5.sp),
                                color = Color.White,
                            )
                            Text(
                                text = rf.question,
                                style = ScrenaTheme.textScale.footnote.copy(lineHeight = 19.sp),
                                color = Color.White.copy(alpha = if (checked) 0.94f else 0.84f),
                            )
                            if (!rf.explanation.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { expandedCode = if (isExpanded) null else rf.code },
                                        )
                                        .padding(vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isExpanded) R.string.screening_explain_hide else R.string.screening_explain_show
                                        ),
                                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = isExpanded && !rf.explanation.isNullOrBlank()) {
                        AestheticGlassInfoBanner(
                            message = rf.explanation.orEmpty(),
                            isDanger = checked,
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    if (state.hasReportedRedFlag) {
        ScrenaDestructiveButton(
            text = stringResource(R.string.screening_rf_go_er_now),
            solid = true,
            leadingIcon = Icons.Outlined.WarningAmber,
            onClick = { vm.onEvent(ScreeningEvent.SkipRemainingAfterRedFlag) },
        )
        AestheticTranslucentPillButton(
            text = stringResource(R.string.screening_rf_continue_for_er_notes),
            onClick = { vm.onEvent(ScreeningEvent.ConfirmRedFlags) },
        )
    } else {
        AestheticWhitePillButton(
            text = stringResource(R.string.screening_rf_none_continue),
            leadingIcon = Icons.Outlined.CheckCircle,
            onClick = { vm.onEvent(ScreeningEvent.ConfirmRedFlags) },
        )
        AestheticWhiteCircleCancelButton(
            label = "Batal",
            onClick = onRequestCancel,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * Langkah 4/4 (K13): Durasi & faktor risiko penentu triase dengan kartu putih kontras tinggi
 * di atas kanvas biru agar input dan centang tetap bersih dan mudah dibaca.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusedContextStep(
    state: ScreeningUiState,
    vm: ScreeningViewModel,
    onRequestCancel: () -> Unit,
) {
    val chips = state.durationChips
    val presetDays = remember(chips) { chips.map { it.value }.toSet() }
    var custom by rememberSaveable(state.sessionUuid) {
        mutableStateOf(state.durationDays?.takeIf { it !in presetDays }?.toString().orEmpty())
    }
    val visibleVulnerableOptions = remember(state.subject.isReproductiveFemale) {
        ContextFactorCatalog.vulnerableOptions.filter { !it.femaleOnly || state.subject.isReproductiveFemale }
    }
    val activeLabel = complaintLabel(state.primaryCategory)

    AestheticStepHeading(
        badge = stringResource(R.string.screening_triggers_pathway_badge, activeLabel),
        title = stringResource(R.string.screening_k13_context_title),
        subtitle = stringResource(R.string.screening_k13_context_subtitle),
    )

    // 1. Durasi keluhan (Apple Liquid Glass)
    AestheticGlassSectionCard(
        title = stringResource(R.string.screening_context_duration_title),
        icon = Icons.Outlined.Schedule,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { chip ->
                AestheticGlassChip(
                    label = chip.label.replace('\u2013', '-').replace('\u2014', '-'),
                    selected = custom.isEmpty() && state.durationDays == chip.value,
                    onClick = { custom = ""; vm.onEvent(ScreeningEvent.SetDuration(chip.value)) },
                )
            }
        }
        AestheticGlassTextField(
            value = custom,
            onValueChange = { v ->
                val digits = v.filter(Char::isDigit).take(3)
                custom = digits
                vm.onEvent(ScreeningEvent.SetDuration(digits.toIntOrNull()))
            },
            label = stringResource(R.string.screening_duration_custom_label)
                .replace('\u2013', '-')
                .replace('\u2014', '-'),
            placeholder = stringResource(R.string.screening_duration_custom_placeholder),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }

    // 2. Kelompok rentan ringkas (Apple Liquid Glass)
    AestheticGlassSectionCard(
        title = stringResource(R.string.screening_context_f02_title),
        icon = Icons.Outlined.HealthAndSafety,
    ) {
        if (state.subject.isVulnerableByAge) {
            AestheticGlassInfoBanner(
                message = stringResource(R.string.screening_context_f02_age_auto, state.subject.ageYears ?: 0),
                isDanger = false,
            )
        }
        if (state.isVulnerableManual && state.selectedVulnerableItems.isEmpty()) {
            AestheticGlassCheckRow(
                checked = true,
                onCheckedChange = { vm.onEvent(ScreeningEvent.SetVulnerableManual(it)) },
                title = stringResource(R.string.screening_context_f02_profile_title),
                subtitle = stringResource(R.string.screening_context_f02_profile_desc),
            )
        }
        visibleVulnerableOptions.forEach { opt ->
            AestheticGlassCheckRow(
                checked = opt.id in state.selectedVulnerableItems,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleVulnerableItem(opt.id)) },
                title = opt.title,
                subtitle = opt.description,
            )
        }
    }

    // 3. Tanda Waspada & Risiko Spesifik Jalur (Apple Liquid Glass)
    AestheticGlassSectionCard(
        title = stringResource(R.string.screening_k13_risks_title),
        subtitle = stringResource(R.string.screening_k13_risks_subtitle),
        icon = Icons.Outlined.WarningAmber,
    ) {
        state.activeRiskItems.forEach { item ->
            AestheticGlassCheckRow(
                checked = item.id in state.selectedRiskItemIds,
                onCheckedChange = { vm.onEvent(ScreeningEvent.ToggleRiskItem(item)) },
                title = item.title,
                subtitle = item.description,
            )
        }

        val hasProfileAllergy = !state.allergyNote.isNullOrBlank()
        val e10Checked = "E10" in state.selectedTriggers
        if (hasProfileAllergy) {
            AestheticGlassInfoBanner(
                message = stringResource(R.string.screening_k13_allergy_from_profile, state.allergyNote.orEmpty()),
                isDanger = false,
            )
        } else if (e10Checked) {
            AestheticGlassCheckRow(
                checked = state.hasAllergyHistory,
                onCheckedChange = { vm.onEvent(ScreeningEvent.SetAllergyHistory(it)) },
                title = stringResource(R.string.screening_context_e11_title),
                subtitle = stringResource(R.string.screening_context_e11_desc),
            )
        }
    }

    // 4. Jam terakhir makan/minum bila ada indikasi IGD atau nyeri kanan bawah
    if (state.showLastMealInput) {
        AestheticGlassSectionCard(
            title = stringResource(R.string.screening_e09_title),
            subtitle = stringResource(R.string.screening_e09_desc),
            icon = Icons.Outlined.Restaurant,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScreeningPathwayCatalog.LAST_MEAL_QUICK_OPTIONS.forEach { option ->
                    AestheticGlassChip(
                        label = option,
                        selected = state.lastMealTime == option,
                        onClick = {
                            val next = if (state.lastMealTime == option) "" else option
                            vm.onEvent(ScreeningEvent.SetLastMealTime(next))
                        },
                    )
                }
            }
            AestheticGlassTextField(
                value = state.lastMealTime,
                onValueChange = { vm.onEvent(ScreeningEvent.SetLastMealTime(it)) },
                label = stringResource(R.string.screening_e09_field_label),
                placeholder = stringResource(R.string.screening_e09_field_placeholder),
            )
        }
    }

    Spacer(Modifier.height(4.dp))

    AestheticWhitePillButton(
        text = stringResource(R.string.screening_k13_submit_btn),
        enabled = state.durationDays != null,
        onClick = { vm.onEvent(ScreeningEvent.ConfirmContextAndEvaluate) },
    )

    if (state.secondaryCategory == null) {
        AestheticTranslucentPillButton(
            text = stringResource(R.string.screening_k13_add_other_complaint),
            leadingIcon = Icons.Outlined.AddCircleOutline,
            onClick = { vm.onEvent(ScreeningEvent.OpenAdditionalComplaint) },
        )
    }

    AestheticWhiteCircleCancelButton(
        label = "Batal",
        onClick = onRequestCancel,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * Tahap 3: Pertanyaan Gejala Adaptif langsung di atas kanvas biru tenang
 * dengan pilihan pill putih putus-putus persis mengikuti referensi aesthetic.
 */
@Composable
private fun AdaptiveSymptomCard(
    index: Int,
    total: Int,
    question: SymptomInfo,
    displayQuestion: String,
    answerType: AnswerType,
    onSelectOption: (AnswerOption) -> Unit,
) {
    val isDark = ScrenaTheme.colors.isDark
    val bristolCardBg = if (isDark) Color(0xFF1A2F49) else Color.White
    var explain by remember(question.code) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AestheticStepHeading(
            badge = stringResource(R.string.screening_symptom_badge_clean, index, total),
            title = displayQuestion,
            subtitle = (answerType as? AnswerType.Frequency)?.promptHint,
        )

        if (!question.explanation.isNullOrBlank()) {
            Surface(
                onClick = { explain = !explain },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (explain) R.string.screening_explain_hide else R.string.screening_explain_show
                        ),
                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
            AnimatedVisibility(visible = explain) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = question.explanation,
                        style = ScrenaTheme.textScale.footnote.copy(lineHeight = 20.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when (answerType) {
            is AnswerType.YesNo,
            is AnswerType.Frequency,
            is AnswerType.Intensity3Level,
            is AnswerType.Temperature,
            -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    answerType.options.forEach { opt ->
                        AestheticDashedPill(
                            title = opt.label,
                            subtitle = opt.subtitle,
                            selected = false,
                            onClick = { onSelectOption(opt) },
                        )
                    }
                }
            }

            is AnswerType.BristolStool -> {
                Text(
                    text = stringResource(R.string.screening_bristol_prompt),
                    style = ScrenaTheme.textScale.footnote,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    answerType.options.forEachIndexed { idx, opt ->
                        val typeNum = opt.id.substringAfter("bristol_").toIntOrNull() ?: (idx + 1)
                        val isHard = opt.cfUser >= 1.0
                        val itemInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isHard) Color.White.copy(alpha = 0.24f)
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .border(
                                    width = if (isHard) 1.5.dp else 1.dp,
                                    color = if (isHard) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .clickable(
                                    role = Role.Button,
                                    interactionSource = itemInteraction,
                                    indication = null,
                                    onClick = { onSelectOption(opt) },
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.92f),
                                ) {
                                    Box(modifier = Modifier.padding(4.dp)) {
                                        BristolStoolIllustration(typeNumber = typeNum)
                                    }
                                }
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = opt.label,
                                            style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isHard) Color.White else Color.White.copy(alpha = 0.18f),
                                        ) {
                                            Text(
                                                text = bristolCategoryHint(typeNum),
                                                style = ScrenaTheme.textScale.caption2.copy(
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = if (isHard) screeningWhiteButtonFg(ScrenaTheme.colors.isDark) else Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = opt.subtitle.orEmpty(),
                                        style = ScrenaTheme.textScale.caption1.copy(lineHeight = 16.sp),
                                        color = Color.White.copy(alpha = 0.86f),
                                    )
                                }
                            }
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
