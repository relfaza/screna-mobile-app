package com.example.healio.ui.result

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.domain.engine.ClinicalSupplement
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.model.Education
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningResult
import com.example.healio.domain.model.TriageInfo
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaProgressBar
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.triageLabel
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.triageBadgeColor
import com.example.healio.ui.theme.triageSurfaceColors

/** Label manusiawi untuk kode fakta pada jejak inferensi (awalan ¬ = premis negatif). */
fun factLabel(code: String, kb: KnowledgeBase?): String {
    if (code.startsWith("¬")) {
        val base = code.drop(1)
        return when (base) {
            "F02" -> "Bukan kelompok rentan"
            "F03" -> "Tanpa tanda waspada"
            "F04" -> "Tanpa faktor risiko obat"
            "E11" -> "Belum pernah didiagnosis alergi makanan"
            else -> "Tidak: ${factLabel(base, kb)}"
        }
    }
    return when (code) {
        "F01" -> "Durasi gejala"
        "F02" -> "Kelompok rentan"
        "F03" -> "Tanda waspada"
        "F04" -> "Faktor risiko obat (NSAID)"
        "G21" -> ClinicalSupplement.G21_CARDIAC.label
        "G22" -> ClinicalSupplement.G22_OBSTETRIC.label
        "G23" -> ClinicalSupplement.G23_ANAPHYLAXIS.label
        "NO_DIAGNOSIS" -> "Tidak ada dugaan spesifik"
        "NO_RED_FLAG" -> "Tidak ada tanda bahaya"
        else -> ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title
            ?: kb?.symptoms?.firstOrNull { it.code == code }?.label
            ?: kb?.diseases?.firstOrNull { it.code == code }?.name
            ?: kb?.triageLevels?.firstOrNull { it.code == code }?.name
            ?: code
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    ScrenaCard {
        Text(
            text = title,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

@Composable
fun Chip(
    text: String,
    container: Color = ScrenaTheme.colors.surfaceSubtle,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    ScrenaPillBadge(
        text = text,
        containerColor = container,
        contentColor = color,
    )
}

/**
 * Kartu ringkasan triase bersama untuk S6 dan S7 (CODE-01), tenang & adaptif Light/Dark.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageSummaryCard(
    triageCode: String,
    triage: TriageInfo,
    notADiagnosisLabel: String = stringResource(R.string.label_not_diagnosis),
    extraActions: (@Composable () -> Unit)? = null,
) {
    val (tBg, tColor) = triageSurfaceColors(triageCode, triage.colorHex, triage.bgHex)
    val badgeBg = triageBadgeColor(triageCode)

    ScrenaCard(
        containerColor = tBg,
        shadowElevation = 0.dp,
        radius = ScrenaTheme.radius.heroCard,
        contentPadding = ScrenaTheme.spacing.lg,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            ScrenaPillBadge(text = triageLabel(triageCode), containerColor = badgeBg, contentColor = Color.White)
            ScrenaPillBadge(
                text = notADiagnosisLabel,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = triage.name,
            style = ScrenaTheme.textScale.title1,
            color = tColor,
        )
        Text(
            text = stringResource(R.string.result_timeframe, triage.timeframe),
            style = ScrenaTheme.textScale.subheadline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = triage.recommendation,
            style = ScrenaTheme.textScale.callout,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        )
        extraActions?.invoke()
    }
}

/**
 * Tab Edukasi Non-Farmakologis bersama (Lakukan · Hindari · Ke Dokter) bergaya segmented pill ala Apple.
 */
@Composable
fun EducationTabsCard(
    education: Education?,
    title: String = stringResource(R.string.result_edu_title),
    triggerTips: List<String> = emptyList(),
) {
    var selectedEduTab by rememberSaveable(title) { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.result_edu_tab_do),
        stringResource(R.string.result_edu_tab_avoid),
        stringResource(R.string.result_edu_tab_doctor),
    )

    SectionCard(title) {
        ScrenaSegmentedTabs(
            tabs = tabs,
            selectedIndex = selectedEduTab,
            onSelect = { selectedEduTab = it },
        )
        if (selectedEduTab == 0 && triggerTips.isNotEmpty()) {
            Surface(
                color = ScrenaTheme.colors.surfaceTinted,
                shape = RoundedCornerShape(ScrenaTheme.radius.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(ScrenaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                ) {
                    ScrenaPillBadge(
                        text = stringResource(R.string.s6_trigger_edu_badge),
                        tone = ScrenaBadgeTone.CYAN,
                    )
                    triggerTips.forEach { tip ->
                        Text(
                            text = "•  $tip",
                            style = ScrenaTheme.textScale.callout,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        val bullets = when (selectedEduTab) {
            0 -> education?.doList ?: listOf(
                stringResource(R.string.result_edu_default_do_1),
                stringResource(R.string.result_edu_default_do_2),
                stringResource(R.string.result_edu_default_do_3),
            )
            1 -> education?.avoidList ?: listOf(
                stringResource(R.string.result_edu_default_avoid_1),
                stringResource(R.string.result_edu_default_avoid_2),
            )
            else -> education?.seeDoctorList ?: listOf(
                stringResource(R.string.result_edu_default_doctor_1),
                stringResource(R.string.result_edu_default_doctor_2),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            modifier = Modifier.padding(top = ScrenaTheme.spacing.xxs),
        ) {
            bullets.forEach {
                Text(
                    text = "•  $it",
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Segmented control pill halus ala Apple untuk 2–3 tab edukasi. */
@Composable
fun ScrenaSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ScrenaTheme.colors.surfaceSubtle,
        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { i, label ->
                val active = i == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(ScrenaTheme.radius.xs + 2.dp))
                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .semantics { selected = active }
                        .clickable(role = Role.Tab) { onSelect(i) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = ScrenaTheme.textScale.caption1,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Item jejak alasan tunggal untuk panel "Mengapa hasil ini?" bersama di S5, S6, dan S7 (tanpa kode teknis). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleTraceItem(
    step: Int,
    @Suppress("UNUSED_PARAMETER") code: String,
    @Suppress("UNUSED_PARAMETER") expression: String,
    conclusionLabel: String,
    explanation: String,
    matchedFacts: List<String>,
    kb: KnowledgeBase?,
    cfResult: Double? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs + 2.dp),
        modifier = Modifier.padding(top = ScrenaTheme.spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$step. $conclusionLabel",
                style = ScrenaTheme.textScale.subheadline,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            cfResult?.let {
                ScrenaPillBadge(
                    text = stringResource(R.string.result_cf_badge, (it * 100).toInt()),
                    tone = ScrenaBadgeTone.CYAN,
                )
            }
        }
        if (explanation.isNotBlank()) {
            Text(
                text = explanation,
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (matchedFacts.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                matchedFacts.forEach { Chip(factLabel(it, kb)) }
            }
        }
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs + 2.dp)) {
        items.forEach {
            Text(
                text = "•  $it",
                style = ScrenaTheme.textScale.callout,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultContent(result: ScreeningResult, kb: KnowledgeBase?, answers: Map<String, Boolean>? = null) {
    val context = LocalContext.current
    val yesLabel = stringResource(R.string.screening_answer_yes)
    val noLabel = stringResource(R.string.screening_answer_no)

    Column(
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        TriageSummaryCard(
            triageCode = result.triageCode,
            triage = result.triage,
            notADiagnosisLabel = result.notADiagnosisLabel,
            extraActions = if (result.triageCode == "T1") {
                {
                    ScrenaDestructiveButton(
                        text = stringResource(R.string.action_call_119),
                        solid = true,
                        leadingIcon = Icons.Outlined.Call,
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) } },
                    )
                    ScrenaSecondaryButton(
                        text = stringResource(R.string.action_find_er),
                        leadingIcon = Icons.Outlined.LocalHospital,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=IGD+terdekat")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                    )
                }
            } else {
                null
            },
        )

        if (result.hasRedFlag) {
            val rfLines = buildString {
                result.triggeredRedFlagSymptoms.forEach { appendLine("•  ${it.label}") }
                result.redFlagReasons.forEach { appendLine(it.explanation) }
            }.trim()
            ScrenaBanner(
                title = stringResource(R.string.result_red_flag_detected),
                message = rfLines,
                tone = ScrenaBannerTone.DANGER,
            )
        }

        result.triage.dontList?.takeIf { it.isNotEmpty() }?.let {
            SectionCard(stringResource(R.string.result_dont_title)) { Bullets(it) }
        }

        SectionCard(stringResource(R.string.result_suspected_title)) {
            if (result.suspectedDiseases.isEmpty()) {
                Text(
                    text = stringResource(
                        if (result.hasRedFlag) R.string.result_suspected_empty_rf
                        else R.string.result_suspected_empty_r20
                    ),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.suspectedDiseases.forEachIndexed { i, d ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                    modifier = Modifier.padding(top = if (i > 0) ScrenaTheme.spacing.xs else 0.dp),
                ) {
                    Text(
                        text = if (i == 0) stringResource(R.string.result_suspected_primary_prefix, d.name) else d.name,
                        style = ScrenaTheme.textScale.headline,
                    )
                    Text(
                        text = stringResource(R.string.result_suspected_match_pct, d.matchPercentage),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    ScrenaProgressBar(progress = d.matchPercentage / 100f)
                    Text(
                        text = d.shortDescription,
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        d.matchedSymptoms.forEach { Chip(it.label) }
                    }
                }
            }
        }

        if (result.triageCode != "T1") {
            EducationTabsCard(
                education = result.primarySuspected?.education,
                title = stringResource(R.string.result_edu_title),
            )
        }

        SectionCard(stringResource(R.string.result_context_title)) {
            val c = result.contextSummary
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Chip(
                    if (c.durationDays <= 0) stringResource(R.string.result_context_duration_lt1)
                    else stringResource(R.string.result_context_duration_days, c.durationDays)
                )
                Chip(stringResource(R.string.result_context_vulnerable, if (c.isVulnerable) yesLabel else noLabel))
                Chip(stringResource(R.string.result_context_alarm, if (c.hasAlarmSigns) yesLabel else noLabel))
            }
        }

        SectionCard(stringResource(R.string.result_why_title)) {
            Text(
                text = stringResource(R.string.result_why_intro_fc),
                style = ScrenaTheme.textScale.footnote,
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
            SectionCard(stringResource(R.string.result_answers_title)) {
                a.toSortedMap().forEach { (code, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(factLabel(code, kb), style = ScrenaTheme.textScale.footnote, modifier = Modifier.weight(1f))
                        Text(
                            text = if (value) yesLabel else noLabel,
                            style = ScrenaTheme.textScale.subheadline,
                            color = if (value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.result_kb_footer, result.kbVersion),
            style = ScrenaTheme.textScale.caption1,
            color = ScrenaTheme.colors.textTertiary,
        )
    }
}
