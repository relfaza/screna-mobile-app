package com.example.screna.ui.result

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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.screna.R
import com.example.screna.domain.engine.AnswerExplanationItem
import com.example.screna.domain.engine.HybridRuleTrace
import com.example.screna.domain.engine.HybridScreeningResult
import com.example.screna.domain.engine.ScreeningPathwayCatalog
import com.example.screna.domain.model.CodeLabel
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.ui.common.FacilityMapsHelper
import com.example.screna.ui.common.FacilitySearchType
import com.example.screna.ui.common.NearbyFacilitySheet
import com.example.screna.ui.components.Body3DViewMode
import com.example.screna.ui.components.InteractiveBody3DView
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaPrimaryButton
import com.example.screna.ui.components.ScrenaSecondaryButton
import com.example.screna.ui.components.ScrenaTertiaryButton
import com.example.screna.ui.components.ScrenaTextField
import com.example.screna.ui.components.resolveAnatomySummary
import com.example.screna.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch

/**
 * S5 - Layar Peringatan Gawat Darurat memakai [ResultHeroScaffold] agar seragam dengan S6 dan S7.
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

    ResultHeroScaffold(
        triageCode = "T1",
        badgeIcon = Icons.Outlined.WarningAmber,
        headline = stringResource(R.string.s5_headline),
        timeframe = result.triage.timeframe,
        recommendation = result.triage.recommendation,
        primaryCtaText = stringResource(R.string.s5_call_119_local),
        primaryCtaIcon = Icons.Outlined.Call,
        onPrimaryCta = { dialNumber(context, "119") },
        topBarTitle = "Hasil Skrining",
        onBack = onExitToHome,
        liveRegionMode = LiveRegionMode.Assertive,
        bottomPadding = 44.dp,
    ) {
        // Aksi cepat darurat dalam 1 baris rapi
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ScrenaSecondaryButton(
                text = stringResource(R.string.s5_find_er),
                pill = true,
                leadingIcon = Icons.Outlined.LocalHospital,
                onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                modifier = Modifier.weight(1f),
            )
            ScrenaSecondaryButton(
                text = emergencyContactName?.take(12) ?: stringResource(R.string.s5_family_default),
                pill = true,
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

        ScrenaPrimaryButton(
            text = stringResource(if (exportingPdf) R.string.s5_pdf_generating else R.string.s5_pdf_btn),
            loading = exportingPdf,
            pill = true,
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
            SectionCard(stringResource(R.string.s5_rf_reported_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.triggeredRedFlagSymptoms.forEach {
                        GuidanceDotRow(
                            text = it.label,
                            dotColor = ScrenaTheme.colors.dangerSolid,
                            textColor = ScrenaTheme.colors.dangerFg,
                        )
                    }
                    result.redFlagReasons.forEach {
                        Text(
                            text = sanitizeClinicalText(it.explanation),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (result.suspectedWithCf.isNotEmpty()) {
            SectionCard(stringResource(R.string.s5_suspected_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    result.suspectedWithCf.forEachIndexed { idx, match ->
                        ResultConditionItem(
                            name = if (idx == 0) match.name else "${idx + 1}. ${match.name}",
                            matchPercent = match.cfPercent,
                            description = match.shortDescription,
                            isDanger = match.code == "P05",
                        )
                        if (idx < result.suspectedWithCf.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
                        }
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                donts.forEach {
                    GuidanceDotRow(
                        text = it,
                        dotColor = ScrenaTheme.colors.dangerSolid,
                        textColor = ScrenaTheme.colors.dangerFg,
                    )
                }
            }
        }

        if (result.triggers.isNotEmpty() || !result.lastMealTime.isNullOrBlank() || !result.painLocation.isNullOrBlank() || !result.allergyNote.isNullOrBlank()) {
            SectionCard(stringResource(R.string.s5_er_context_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.painLocation?.let { loc -> ContextKeyValueRow("Lokasi nyeri", loc) }
                    result.lastMealTime?.let { meal -> ContextKeyValueRow("Makan / minum terakhir", meal) }
                    if (!result.allergyNote.isNullOrBlank()) {
                        ContextKeyValueRow("Riwayat alergi", result.allergyNote)
                    } else if ("E11" in result.triggers) {
                        ContextKeyValueRow("Riwayat alergi", "Ya, pernah didiagnosis alergi makanan")
                    }
                    result.triggers.filter { it != "E11" }.sorted().forEach { code ->
                        ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title?.let { title ->
                            GuidanceDotRow(text = title, dotColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        HybridAnswerDisclosureCard(
            items = result.answerExplanations,
            triggers = result.triggers,
            skippedSymptoms = result.skippedSymptoms,
        )
        HybridTraceDisclosureCard(result.ruleTraces, kb)

        Text(
            text = sanitizeClinicalText(stringResource(R.string.s5_disclaimer_footer)),
            style = ScrenaTheme.textScale.caption2,
            color = ScrenaTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )

        ScrenaTertiaryButton(
            text = stringResource(R.string.s6_back_home),
            leadingIcon = Icons.Outlined.Home,
            onClick = onExitToHome,
            modifier = Modifier.fillMaxWidth(),
        )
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
 * S6 - Halaman Hasil Skrining memakai [ResultHeroScaffold] agar 100% serasi dengan S5 dan S7.
 */
@Composable
fun TriageResultScreen(
    result: HybridScreeningResult,
    kb: KnowledgeBase?,
    @Suppress("UNUSED_PARAMETER") savedServerId: Long?,
    syncedOnline: Boolean,
    syncNotice: String?,
    isSyncing: Boolean = false,
    onRetrySync: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onShareToDoctor: (Long) -> Unit,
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

    val isT2 = result.triageCode == "T2"
    val exportPdf: () -> Unit = {
        if (!exportingPdf) {
            exportingPdf = true
            scope.launch {
                val ok = ScreeningPdfExporter.exportAndShare(context, result)
                actionNote = if (ok) pdfOkMsg else pdfFailMsg
                exportingPdf = false
            }
        }
    }

    ResultHeroScaffold(
        triageCode = result.triageCode,
        badgeIcon = if (isT2) Icons.Rounded.LocalHospital else Icons.Rounded.CheckCircle,
        headline = result.triage.name,
        timeframe = result.triage.timeframe,
        recommendation = result.triage.recommendation,
        primaryCtaText = stringResource(if (exportingPdf) R.string.s6_pdf_making else R.string.action_download_pdf),
        primaryCtaIcon = Icons.Outlined.PictureAsPdf,
        primaryCtaLoading = exportingPdf,
        onPrimaryCta = exportPdf,
        topBarTitle = "Hasil Skrining",
        metaCaption = "Unduh laporan resmi untuk ditunjukkan ke dokter saat pemeriksaan.",
        onBack = onExitToHome,
        bottomPadding = 44.dp,
    ) {
        // 1 baris aksi cepat faskes / apotek yang ringkas (tanpa duplikasi kartu PDF)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ScrenaSecondaryButton(
                text = if (isT2) "Cari Klinik / RS" else "Cari Apotek",
                pill = true,
                leadingIcon = if (isT2) Icons.Outlined.LocalHospital else Icons.Outlined.LocalPharmacy,
                onClick = { onOpenFacilities(if (isT2) "T2" else "T3") },
                modifier = Modifier.weight(1f),
            )
            ScrenaSecondaryButton(
                text = "Buka di Maps",
                pill = true,
                leadingIcon = Icons.Outlined.LocationOn,
                onClick = {
                    if (isT2) showFacilitySheet = true
                    else FacilityMapsHelper.openNearby(context, FacilitySearchType.PHARMACY)
                },
                modifier = Modifier.weight(1f),
            )
        }

        if (needsNotifPermission) {
            ScrenaBanner(
                title = stringResource(R.string.s6_notif_title),
                message = stringResource(R.string.s6_notif_body, if (isT2) "12" else "24"),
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

        if (!syncedOnline || syncNotice != null) {
            ScrenaBanner(
                message = syncNotice ?: stringResource(R.string.s6_sync_offline_default),
                tone = if (syncedOnline) ScrenaBannerTone.SUCCESS else ScrenaBannerTone.WARNING,
                actionLabel = if (!syncedOnline && onRetrySync != null) {
                    stringResource(if (isSyncing) R.string.s6_syncing else R.string.action_sync)
                } else {
                    null
                },
                onAction = onRetrySync,
                actionEnabled = !isSyncing,
            )
        }

        actionNote?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.INFO) }

        SectionCard("Arah Dugaan Kondisi") {
            if (result.suspectedWithCf.isEmpty()) {
                Text(
                    text = stringResource(R.string.s6_ranking_empty),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    result.suspectedWithCf.forEachIndexed { idx, match ->
                        ResultConditionItem(
                            name = if (idx == 0) match.name else "${idx + 1}. ${match.name}",
                            matchPercent = match.cfPercent,
                            description = match.shortDescription,
                            matchedSymptoms = match.matchedSymptoms.map { it.label },
                        )
                        if (idx < result.suspectedWithCf.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
                        }
                    }
                }
            }
        }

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

        EducationTabsCard(
            education = result.primarySuspected?.education,
            triggerTips = result.triggerEducationTips,
        )

        HybridAnswerDisclosureCard(
            items = result.answerExplanations,
            triggers = result.triggers,
            skippedSymptoms = result.skippedSymptoms,
        )
        HybridTraceDisclosureCard(result.ruleTraces, kb)

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            ScrenaSecondaryButton(
                text = stringResource(R.string.s6_restart),
                pill = true,
                height = 50.dp,
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onRestart,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ScrenaPrimaryButton(
                text = "Ke Beranda",
                pill = true,
                height = 50.dp,
                leadingIcon = Icons.Outlined.Home,
                onClick = onExitToHome,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        Text(
            text = "Hasil ini adalah skrining awal untuk membantu persiapan konsultasi ke dokter, bukan diagnosis pasti dan tidak memuat rekomendasi obat.",
            style = ScrenaTheme.textScale.caption2.copy(lineHeight = 16.sp),
            color = ScrenaTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
        )
    }

    if (showFacilitySheet) {
        NearbyFacilitySheet(
            title = stringResource(R.string.s6_maps_sheet_title),
            subtitle = stringResource(
                if (isT2) R.string.s6_maps_sheet_sub_t2 else R.string.s6_maps_sheet_sub_t3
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
private fun ContextKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            text = value,
            style = ScrenaTheme.textScale.footnote.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f),
        )
    }
}

@Composable
private fun HybridAnswerDisclosureCard(
    items: List<AnswerExplanationItem>,
    triggers: Set<String> = emptySet(),
    skippedSymptoms: List<CodeLabel> = emptyList(),
) {
    if (items.isEmpty() && triggers.isEmpty() && skippedSymptoms.isEmpty()) return
    ResultDisclosureRowCard(
        title = stringResource(R.string.result_your_answers_title),
        badge = "${items.size}",
    ) {
        items.forEach { item ->
            val highlightBg = when {
                item.isRedFlag && item.cfUser > 0.0 -> ScrenaTheme.colors.dangerBg
                item.isTriggering -> ScrenaTheme.colors.surfaceTinted
                else -> Color.Transparent
            }
            Surface(
                color = highlightBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.label,
                        style = if (item.isTriggering) ScrenaTheme.textScale.subheadline else ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.rawAnswer,
                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                        color = if (item.isRedFlag && item.cfUser > 0.0) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (triggers.isNotEmpty()) {
            Text(
                text = stringResource(R.string.result_triggers_title),
                style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            triggers.sorted().forEach { code ->
                ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title?.let { title ->
                    GuidanceDotRow(text = title, dotColor = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (skippedSymptoms.isNotEmpty()) {
            Text(
                text = stringResource(R.string.result_skipped_answers_title),
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
            skippedSymptoms.forEach { sym ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
private fun HybridTraceDisclosureCard(traces: List<HybridRuleTrace>, kb: KnowledgeBase?) {
    if (traces.isEmpty()) return
    ResultDisclosureRowCard(
        title = "Dasar Pertimbangan Skrining",
        icon = Icons.Rounded.HealthAndSafety,
    ) {
        Text(
            text = "Urutan berikut menjelaskan faktor yang mengarahkan tingkat penanganan ini.",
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
