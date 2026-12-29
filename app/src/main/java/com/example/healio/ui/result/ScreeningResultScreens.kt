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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.healio.R
import com.example.healio.domain.engine.AnswerExplanationItem
import com.example.healio.domain.engine.HybridRuleTrace
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.model.CodeLabel
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.common.FacilityMapsHelper
import com.example.healio.ui.common.FacilitySearchType
import com.example.healio.ui.common.NearbyFacilitySheet
import com.example.healio.ui.components.Body3DViewMode
import com.example.healio.ui.components.InteractiveBody3DView
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.resolveAnatomySummary
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaProgressBar
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch

/**
 * S5 — Layar Peringatan Gawat Darurat (T1: Red Flag atau Curiga P05 Apendisitis).
 * K7 & PRD F-5 tetap dipertahankan 100%.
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

    val pdfSuccessMsg = stringResource(R.string.s5_pdf_success)
    val pdfFailedMsg = stringResource(R.string.s5_pdf_failed)

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        FacilityMapsHelper.openNearby(context, FacilitySearchType.ER)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        // Header merah darurat tegas dengan sudut bawah lembut
        Surface(
            color = ScrenaTheme.colors.dangerSolid,
            shape = RoundedCornerShape(
                bottomStart = ScrenaTheme.radius.heroCard,
                bottomEnd = ScrenaTheme.radius.heroCard,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = ScrenaTheme.spacing.screenHorizontal,
                    vertical = ScrenaTheme.spacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(ScrenaTheme.iconSize.md),
                    )
                    ScrenaPillBadge(
                        text = stringResource(R.string.s5_badge_emergency),
                        containerColor = Color.White,
                        contentColor = ScrenaTheme.colors.dangerSolid,
                    )
                }
                Text(
                    text = stringResource(R.string.s5_headline),
                    style = ScrenaTheme.textScale.title1,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = result.triage.recommendation,
                    style = ScrenaTheme.textScale.callout,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }

        Column(
            modifier = Modifier.padding(
                start = ScrenaTheme.spacing.screenHorizontal,
                end = ScrenaTheme.spacing.screenHorizontal,
                top = ScrenaTheme.spacing.lg,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            // Aksi Cepat S5
            ScrenaDestructiveButton(
                text = stringResource(R.string.s5_call_119_local),
                solid = true,
                leadingIcon = Icons.Outlined.Call,
                height = 56.dp,
                onClick = { dialNumber(context, "119") },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ScrenaSecondaryButton(
                    text = stringResource(R.string.s5_find_er),
                    leadingIcon = Icons.Outlined.LocalHospital,
                    onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    modifier = Modifier.weight(1f),
                )
                ScrenaSecondaryButton(
                    text = emergencyContactName?.take(12) ?: stringResource(R.string.s5_family_default),
                    leadingIcon = Icons.Outlined.ContactPhone,
                    onClick = {
                        if (!emergencyContactPhone.isNullOrBlank()) {
                            dialNumber(context, emergencyContactPhone)
                        } else {
                            showFamilyDialog = true
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            ScrenaSecondaryButton(
                text = stringResource(if (exportingPdf) R.string.s5_pdf_generating else R.string.s5_pdf_btn),
                loading = exportingPdf,
                leadingIcon = Icons.Outlined.PictureAsPdf,
                onClick = {
                    exportingPdf = true
                    scope.launch {
                        val ok = ScreeningPdfExporter.exportAndShare(context, result)
                        pdfStatus = if (ok) pdfSuccessMsg else pdfFailedMsg
                        exportingPdf = false
                    }
                },
            )

            pdfStatus?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.INFO) }
            syncNotice?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.WARNING) }

            if (result.hasRedFlag) {
                val rfBody = buildString {
                    result.triggeredRedFlagSymptoms.forEach {
                        appendLine("•  " + it.label)
                    }
                    result.redFlagReasons.forEach { appendLine(it.explanation) }
                }.trim()
                ScrenaBanner(
                    title = stringResource(R.string.s5_rf_reported_title),
                    message = rfBody,
                    tone = ScrenaBannerTone.DANGER,
                )
            }

            if (result.suspectedWithCf.isNotEmpty()) {
                SectionCard(stringResource(R.string.s5_suspected_title)) {
                    result.suspectedWithCf.forEachIndexed { idx, match ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                            modifier = Modifier.padding(top = if (idx > 0) ScrenaTheme.spacing.xs else 0.dp),
                        ) {
                            Text(
                                text = if (idx == 0) {
                                    stringResource(R.string.s5_suspected_primary, match.name, match.cfPercent)
                                } else {
                                    stringResource(R.string.s5_suspected_secondary, match.name, match.cfPercent)
                                },
                                style = ScrenaTheme.textScale.headline,
                                color = if (match.code == "P05") ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
                            )
                            ScrenaProgressBar(
                                progress = match.cfScore.toFloat().coerceIn(0f, 1f),
                                color = if (match.code == "P05") ScrenaTheme.colors.dangerSolid else MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = match.shortDescription,
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            val s5Anatomy = remember(result) {
                resolveAnatomySummary(
                    primaryCategory = result.primaryCategory,
                    secondaryCategory = result.secondaryCategory,
                    diseaseCode = result.primarySuspected?.code,
                    painLocationLabel = result.painLocation,
                )
            }
            if (s5Anatomy != null) {
                InteractiveBody3DView(
                    mode = Body3DViewMode.READONLY_SUMMARY,
                    selectedCategories = s5Anatomy.categories,
                    selectedPainLocation = s5Anatomy.painLocation,
                    summaryTitle = stringResource(R.string.anatomy_summary_result_title),
                    summaryBadge = s5Anatomy.focusBadge,
                    summarySubtitle = s5Anatomy.description,
                )
            }

            val baseDonts = result.triage.dontList?.takeIf { it.isNotEmpty() } ?: listOf(
                stringResource(R.string.s5_dont_default_1),
                stringResource(R.string.s5_dont_default_2),
                stringResource(R.string.s5_dont_default_3),
            )
            val donts = if (result.hasAnaphylaxisRedFlag) {
                listOf(stringResource(R.string.s5_dont_anaphylaxis)) + baseDonts
            } else {
                baseDonts
            }
            SectionCard(stringResource(R.string.s5_dont_title)) {
                donts.forEach {
                    Text(
                        text = "•  $it",
                        style = ScrenaTheme.textScale.callout,
                        color = ScrenaTheme.colors.dangerFg,
                    )
                }
            }

            if (result.triggers.isNotEmpty() || !result.lastMealTime.isNullOrBlank() || !result.painLocation.isNullOrBlank() || !result.allergyNote.isNullOrBlank()) {
                SectionCard(stringResource(R.string.s5_er_context_title)) {
                    result.painLocation?.let { loc ->
                        Text(
                            text = stringResource(R.string.s5_er_pain_location, loc),
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    result.lastMealTime?.let { meal ->
                        Text(
                            text = stringResource(R.string.s5_er_last_meal, meal),
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (!result.allergyNote.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.s5_er_allergy_note, result.allergyNote),
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else if ("E11" in result.triggers) {
                        Text(
                            text = stringResource(R.string.s5_er_allergy_yes),
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    result.triggers.filter { it != "E11" }.sorted().forEach { code ->
                        val title = ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title ?: code
                        Text(
                            text = stringResource(R.string.s5_er_trigger_item, title),
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            YourAnswersCard(
                items = result.answerExplanations,
                triggers = result.triggers,
                skippedSymptoms = result.skippedSymptoms,
            )
            WhyThisResultCard(result.ruleTraces, kb)

            Text(
                text = stringResource(R.string.s5_disclaimer_footer),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )

            ScrenaTertiaryButton(
                text = stringResource(R.string.s6_back_home),
                onClick = onExitToHome,
                modifier = Modifier.fillMaxWidth(),
            )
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
    onOpenFacilities: (String) -> Unit,
    onRestart: () -> Unit,
    onExitToHome: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }
    var actionNote by remember { mutableStateOf<String?>(null) }
    var showFacilitySheet by remember { mutableStateOf(false) }

    val notifGrantedMsg = stringResource(R.string.s6_notif_granted)
    val shareOfflineMsg = stringResource(R.string.s6_share_offline_note)
    val pdfOkMsg = stringResource(R.string.s6_pdf_ok)
    val pdfFailMsg = stringResource(R.string.s6_pdf_fail)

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
        if (granted) actionNote = notifGrantedMsg
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 200.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = ScrenaTheme.spacing.lg,
                    bottom = 130.dp,
                )
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
        Text(
            text = stringResource(R.string.result_title),
            style = ScrenaTheme.textScale.largeTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )

        TriageSummaryCard(
            triageCode = result.triageCode,
            triage = result.triage,
            extraActions = {
                if (result.triageCode == "T2") {
                    ScrenaPrimaryButton(
                        text = stringResource(R.string.s6_maps_open_tab_t2_btn),
                        leadingIcon = Icons.Outlined.LocationOn,
                        onClick = { onOpenFacilities("T2") },
                    )
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.s6_maps_direct_gmaps_btn),
                        onClick = { showFacilitySheet = true },
                    )
                } else {
                    ScrenaSecondaryButton(
                        text = stringResource(R.string.s6_maps_open_tab_t3_btn),
                        leadingIcon = Icons.Outlined.LocalPharmacy,
                        onClick = { onOpenFacilities("T3") },
                    )
                    Text(
                        text = stringResource(R.string.s6_maps_t3_pharmacy_hint),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.s6_maps_direct_pharmacy_btn),
                        leadingIcon = Icons.Outlined.LocationOn,
                        onClick = { FacilityMapsHelper.openNearby(context, FacilitySearchType.PHARMACY) },
                    )
                }
            },
        )

        if (needsNotifPermission) {
            ScrenaBanner(
                title = stringResource(R.string.s6_notif_title),
                message = stringResource(R.string.s6_notif_body, if (result.triageCode == "T2") "12" else "24"),
                tone = ScrenaBannerTone.INFO,
                icon = Icons.Outlined.NotificationsActive,
                actionLabel = stringResource(R.string.s6_notif_allow),
                onAction = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )
        }

        ScrenaBanner(
            message = syncNotice ?: stringResource(
                if (syncedOnline) R.string.s6_sync_ok_default else R.string.s6_sync_offline_default
            ),
            tone = if (syncedOnline) ScrenaBannerTone.SUCCESS else ScrenaBannerTone.WARNING,
            actionLabel = if (!syncedOnline && onRetrySync != null) {
                stringResource(if (isSyncing) R.string.s6_syncing else R.string.action_sync)
            } else {
                null
            },
            onAction = onRetrySync,
            actionEnabled = !isSyncing,
        )

        val s6Anatomy = remember(result) {
            resolveAnatomySummary(
                primaryCategory = result.primaryCategory,
                secondaryCategory = result.secondaryCategory,
                diseaseCode = result.primarySuspected?.code,
                painLocationLabel = result.painLocation,
            )
        }
        if (s6Anatomy != null) {
            InteractiveBody3DView(
                mode = Body3DViewMode.READONLY_SUMMARY,
                selectedCategories = s6Anatomy.categories,
                selectedPainLocation = s6Anatomy.painLocation,
                summaryTitle = stringResource(R.string.anatomy_summary_result_title),
                summaryBadge = s6Anatomy.focusBadge,
                summarySubtitle = s6Anatomy.description,
            )
        }

        SectionCard(stringResource(R.string.s6_ranking_title)) {
            if (result.suspectedWithCf.isEmpty()) {
                Text(
                    text = stringResource(R.string.s6_ranking_empty),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                result.suspectedWithCf.forEachIndexed { idx, match ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                        modifier = Modifier.padding(top = if (idx > 0) ScrenaTheme.spacing.sm else 0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (idx == 0) {
                                    stringResource(R.string.result_suspected_primary_prefix, match.name)
                                } else {
                                    "${idx + 1}. ${match.name}"
                                },
                                style = ScrenaTheme.textScale.headline,
                                modifier = Modifier.weight(1f),
                            )
                            ScrenaPillBadge(
                                text = stringResource(R.string.result_confidence_badge, match.cfPercent),
                                tone = ScrenaBadgeTone.CYAN,
                            )
                        }
                        ScrenaProgressBar(progress = match.cfScore.toFloat().coerceIn(0f, 1f))
                        Text(
                            text = match.shortDescription,
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (match.matchedSymptoms.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                match.matchedSymptoms.forEach { Chip(it.label) }
                            }
                        }
                    }
                }
            }
        }

        EducationTabsCard(
            education = result.primarySuspected?.education,
            triggerTips = result.triggerEducationTips,
        )
        YourAnswersCard(
            items = result.answerExplanations,
            triggers = result.triggers,
            skippedSymptoms = result.skippedSymptoms,
        )
        WhyThisResultCard(result.ruleTraces, kb)

        actionNote?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.INFO) }

        Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

        ScrenaPrimaryButton(
            text = stringResource(R.string.action_share_doctor),
            leadingIcon = Icons.Outlined.Share,
            onClick = {
                if (savedServerId != null && savedServerId > 0) {
                    onShareToDoctor(savedServerId)
                } else {
                    actionNote = shareOfflineMsg
                }
            },
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ScrenaSecondaryButton(
                text = stringResource(if (exportingPdf) R.string.s6_pdf_making else R.string.action_download_pdf),
                loading = exportingPdf,
                leadingIcon = Icons.Outlined.PictureAsPdf,
                onClick = {
                    exportingPdf = true
                    scope.launch {
                        val ok = ScreeningPdfExporter.exportAndShare(context, result)
                        actionNote = if (ok) pdfOkMsg else pdfFailMsg
                        exportingPdf = false
                    }
                },
                modifier = Modifier.weight(1f),
            )
            ScrenaSecondaryButton(
                text = stringResource(R.string.s6_restart),
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onRestart,
                modifier = Modifier.weight(1f),
            )
        }

        ScrenaTertiaryButton(
            text = stringResource(R.string.s6_back_home),
            onClick = onExitToHome,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        }
    }

    if (showFacilitySheet) {
        NearbyFacilitySheet(
            title = stringResource(R.string.s6_maps_sheet_title),
            subtitle = stringResource(
                if (result.triageCode == "T2") R.string.s6_maps_sheet_sub_t2 else R.string.s6_maps_sheet_sub_t3
            ),
            facilities = listOf(
                FacilitySearchType.PUSKESMAS,
                FacilitySearchType.CLINIC,
                FacilitySearchType.HOSPITAL,
            ),
            onSelect = { type -> FacilityMapsHelper.openNearby(context, type) },
            onDismiss = { showFacilitySheet = false },
        )
    }
}

@Composable
private fun YourAnswersCard(
    items: List<AnswerExplanationItem>,
    triggers: Set<String> = emptySet(),
    skippedSymptoms: List<CodeLabel> = emptyList(),
) {
    if (items.isEmpty() && triggers.isEmpty() && skippedSymptoms.isEmpty()) return
    SectionCard(stringResource(R.string.result_your_answers_title)) {
        items.forEach { item ->
            val highlightBg = when {
                item.isRedFlag && item.cfUser > 0.0 -> ScrenaTheme.colors.dangerBg
                item.isTriggering -> ScrenaTheme.colors.surfaceTinted
                else -> Color.Transparent
            }
            Surface(
                color = highlightBg,
                shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.sm, vertical = ScrenaTheme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.label,
                            style = if (item.isTriggering) ScrenaTheme.textScale.subheadline else ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = item.rawAnswer,
                            style = ScrenaTheme.textScale.caption1,
                            color = if (item.isRedFlag && item.cfUser > 0.0) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (item.isTriggering) {
                        Text(
                            text = stringResource(R.string.result_contributing_answer),
                            style = ScrenaTheme.textScale.caption2,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (triggers.isNotEmpty()) {
            Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
            Text(
                text = stringResource(R.string.result_triggers_title),
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.primary,
            )
            triggers.sorted().forEach { code ->
                val title = ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title ?: code
                Text(
                    text = "•  $title",
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (skippedSymptoms.isNotEmpty()) {
            Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
            Text(
                text = stringResource(R.string.result_skipped_answers_title),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
            skippedSymptoms.forEach { sym ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sym.label,
                        style = ScrenaTheme.textScale.caption1,
                        color = ScrenaTheme.colors.textTertiary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.result_skipped_label),
                        style = ScrenaTheme.textScale.caption2,
                        color = ScrenaTheme.colors.textTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun WhyThisResultCard(traces: List<HybridRuleTrace>, kb: KnowledgeBase?) {
    SectionCard(stringResource(R.string.result_why_title)) {
        Text(
            text = stringResource(R.string.result_why_intro_hybrid),
            style = ScrenaTheme.textScale.footnote,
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
    val defaultName = stringResource(R.string.s5_family_default)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(stringResource(R.string.s5_quick_contact_title), style = ScrenaTheme.textScale.title3)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                Text(
                    text = stringResource(R.string.s5_quick_contact_desc),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ScrenaTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = stringResource(R.string.s5_quick_contact_name_label),
                )
                ScrenaTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(18) },
                    label = stringResource(R.string.s5_quick_contact_phone_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
            }
        },
        confirmButton = {
            ScrenaTertiaryButton(
                text = stringResource(R.string.s5_quick_contact_save_call),
                enabled = cleanDigits.length >= 8,
                onClick = { onSaveAndCall(name.ifBlank { defaultName }, phone) },
            )
        },
        dismissButton = {
            ScrenaTertiaryButton(
                text = stringResource(R.string.action_cancel),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onDismiss,
            )
        },
    )
}

private fun dialNumber(context: Context, number: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }
}
