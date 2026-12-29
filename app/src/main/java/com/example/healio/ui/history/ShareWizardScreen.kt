package com.example.healio.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaProgressBar
import com.example.healio.ui.components.ScrenaSearchBar
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.components.ScrenaTopBar
import com.example.healio.ui.result.ScreeningPdfExporter
import com.example.healio.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch

/**
 * S8 — Wizard Berbagi ke Ahli Pakar 3 Langkah (UU PDP).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ShareWizardScreen(
    vm: ShareWizardViewModel,
    kb: KnowledgeBase?,
    onCancel: () -> Unit,
    onCompleted: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }

    BackHandler(enabled = state.step in setOf(ShareWizardStep.STEP2_SCOPE_TTL, ShareWizardStep.STEP3_CONSENT)) {
        vm.onEvent(ShareWizardEvent.Back)
    }

    Box(Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 170.dp)
        Column(Modifier.fillMaxSize()) {
            ScrenaTopBar(
                title = stringResource(R.string.wizard_title),
            onBack = {
                when (state.step) {
                    ShareWizardStep.STEP2_SCOPE_TTL, ShareWizardStep.STEP3_CONSENT -> vm.onEvent(ShareWizardEvent.Back)
                    ShareWizardStep.SUCCESS -> onCompleted()
                    else -> onCancel()
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScrenaTheme.spacing.screenHorizontal,
                    vertical = ScrenaTheme.spacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            val stepProgress = when (state.step) {
                ShareWizardStep.STEP1_DOCTOR -> 1f / 3f
                ShareWizardStep.STEP2_SCOPE_TTL -> 2f / 3f
                ShareWizardStep.STEP3_CONSENT, ShareWizardStep.SUCCESS -> 1f
                else -> 0f
            }
            if (stepProgress > 0f) {
                ScrenaProgressBar(progress = stepProgress)
            }

            when (state.step) {
                ShareWizardStep.CHECKING -> {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = state.statusMessage,
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                ShareWizardStep.OFFLINE_BLOCKED -> {
                    ScrenaBanner(
                        title = stringResource(R.string.wizard_offline_title),
                        message = state.error ?: stringResource(R.string.wizard_offline_default),
                        tone = ScrenaBannerTone.WARNING,
                        icon = Icons.Outlined.CloudOff,
                    )
                    state.cachedDetailForPdf?.let { detail ->
                        ScrenaPrimaryButton(
                            text = stringResource(if (exportingPdf) R.string.s5_pdf_generating else R.string.wizard_offline_pdf_btn),
                            loading = exportingPdf,
                            leadingIcon = Icons.Outlined.PictureAsPdf,
                            onClick = {
                                exportingPdf = true
                                scope.launch {
                                    ScreeningPdfExporter.exportSessionDetail(context, detail, kb)
                                    exportingPdf = false
                                }
                            },
                        )
                    }
                    ScrenaSecondaryButton(
                        text = stringResource(R.string.action_retry),
                        onClick = { vm.onEvent(ShareWizardEvent.RetryCheck) },
                    )
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.wizard_offline_back),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ShareWizardStep.STEP1_DOCTOR -> {
                    Text(
                        text = stringResource(R.string.wizard_step1_title),
                        style = ScrenaTheme.textScale.headline,
                    )
                    ScrenaSearchBar(
                        query = state.searchQuery,
                        onQueryChange = { vm.onEvent(ShareWizardEvent.SearchQueryChanged(it)) },
                        placeholder = stringResource(R.string.wizard_step1_search_placeholder),
                    )
                    ScrenaCard(contentPadding = ScrenaTheme.spacing.xs) {
                        if (state.filteredDoctors.isEmpty()) {
                            Text(
                                text = stringResource(R.string.wizard_step1_empty_doctors),
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(ScrenaTheme.spacing.sm),
                            )
                        } else {
                            state.filteredDoctors.forEach { doc ->
                                DoctorRadioRow(
                                    selected = state.selectedDoctorId == doc.id,
                                    title = doc.nama,
                                    desc = listOfNotNull(doc.spesialisasi, doc.instansi).joinToString(" · "),
                                    onSelect = { vm.onEvent(ShareWizardEvent.SelectDoctor(doc.id)) },
                                )
                            }
                        }
                        DoctorRadioRow(
                            selected = state.selectedDoctorId == null,
                            title = stringResource(R.string.wizard_step1_code_option_title),
                            desc = stringResource(R.string.wizard_step1_code_option_desc),
                            onSelect = { vm.onEvent(ShareWizardEvent.SelectDoctor(null)) },
                        )
                    }
                    ScrenaPrimaryButton(
                        text = stringResource(R.string.wizard_step1_next),
                        onClick = { vm.onEvent(ShareWizardEvent.NextFromStep1) },
                    )
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.action_cancel),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ShareWizardStep.STEP2_SCOPE_TTL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
                        Text(
                            text = stringResource(R.string.wizard_step2_title),
                            style = ScrenaTheme.textScale.headline,
                        )
                        Text(
                            text = stringResource(R.string.wizard_step2_desc),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
                        ScrenaCheckRow(
                            checked = state.shareAnswers,
                            onCheckedChange = { vm.onEvent(ShareWizardEvent.ToggleAnswers(it)) },
                            title = stringResource(R.string.wizard_step2_opt_answers_title),
                            subtitle = stringResource(R.string.wizard_step2_opt_answers_desc),
                        )
                        ScrenaCheckRow(
                            checked = state.shareRuleTrace,
                            onCheckedChange = { vm.onEvent(ShareWizardEvent.ToggleRuleTrace(it)) },
                            title = stringResource(R.string.wizard_step2_opt_trace_title),
                            subtitle = stringResource(R.string.wizard_step2_opt_trace_desc),
                        )
                        ScrenaCheckRow(
                            checked = state.shareContext,
                            onCheckedChange = { vm.onEvent(ShareWizardEvent.ToggleContext(it)) },
                            title = stringResource(R.string.wizard_step2_opt_context_title),
                            subtitle = stringResource(R.string.wizard_step2_opt_context_desc),
                        )
                    }

                    ScrenaCard {
                        Text(
                            text = stringResource(R.string.wizard_step2_ttl_label),
                            style = ScrenaTheme.textScale.subheadline,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                            listOf(1, 3, 7).forEach { days ->
                                ScrenaFilterChip(
                                    label = stringResource(R.string.wizard_step2_ttl_days, days),
                                    selected = state.ttlDays == days,
                                    onClick = { vm.onEvent(ShareWizardEvent.SelectTtlDays(days)) },
                                )
                            }
                        }
                    }

                    ScrenaPrimaryButton(
                        text = stringResource(R.string.wizard_step2_next),
                        onClick = { vm.onEvent(ShareWizardEvent.NextFromStep2) },
                    )
                }

                ShareWizardStep.STEP3_CONSENT -> {
                    Text(
                        text = stringResource(R.string.wizard_step3_title),
                        style = ScrenaTheme.textScale.headline,
                    )
                    val summaryOptions = ShareOptionsDto(state.shareAnswers, state.shareRuleTrace, state.shareContext)
                    ScrenaTintedCard {
                        Text(
                            text = stringResource(R.string.wizard_step3_summary_title),
                            style = ScrenaTheme.textScale.headline,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                R.string.wizard_step3_recipient,
                                state.selectedDoctorName ?: stringResource(R.string.wizard_step3_recipient_code),
                            ),
                            style = ScrenaTheme.textScale.callout,
                        )
                        Text(
                            text = stringResource(R.string.wizard_step3_scope, describeSharedData(summaryOptions)),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.wizard_step3_ttl, state.ttlDays),
                            style = ScrenaTheme.textScale.footnote,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
                        ScrenaCheckRow(
                            checked = state.explicitConsent,
                            onCheckedChange = { vm.onEvent(ShareWizardEvent.ToggleExplicitConsent(it)) },
                            title = stringResource(R.string.wizard_step3_consent_title),
                            subtitle = stringResource(R.string.wizard_step3_consent_desc),
                        )
                    }

                    state.error?.let { ScrenaBanner(message = it, tone = ScrenaBannerTone.DANGER) }

                    ScrenaPrimaryButton(
                        text = stringResource(if (state.isSubmitting) R.string.wizard_step3_submitting else R.string.wizard_step3_submit),
                        loading = state.isSubmitting,
                        enabled = state.explicitConsent,
                        onClick = { vm.onEvent(ShareWizardEvent.SubmitShare) },
                    )

                    ScrenaTertiaryButton(
                        text = stringResource(R.string.action_cancel),
                        enabled = !state.isSubmitting,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ShareWizardStep.SUCCESS -> {
                    val created = state.createdShare
                    ScrenaTintedCard(contentPadding = ScrenaTheme.spacing.lg) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = ScrenaTheme.colors.successFg,
                                modifier = Modifier.size(ScrenaTheme.iconSize.md),
                            )
                            Text(
                                text = stringResource(R.string.wizard_success_title),
                                style = ScrenaTheme.textScale.title3,
                            )
                        }
                        if (created != null) {
                            Text(
                                text = if (created.doctorName != null) {
                                    stringResource(R.string.wizard_success_doctor_body, created.doctorName, created.durasiHari)
                                } else {
                                    stringResource(R.string.wizard_success_code_body, created.durasiHari)
                                },
                                style = ScrenaTheme.textScale.callout,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AccessCodeBox(created.token, onCopy = { copyAccessCode(context, created.token) })
                        }
                    }
                    ScrenaPrimaryButton(
                        text = stringResource(R.string.wizard_success_done),
                        onClick = onCompleted,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun DoctorRadioRow(
    selected: Boolean,
    title: String,
    desc: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
            .background(if (selected) ScrenaTheme.colors.surfaceTinted else Color.Transparent)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = ScrenaTheme.spacing.xs, vertical = ScrenaTheme.spacing.xs),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.padding(ScrenaTheme.spacing.xs),
        )
        Column(
            modifier = Modifier.padding(top = 6.dp, end = ScrenaTheme.spacing.sm, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = title, style = ScrenaTheme.textScale.subheadline)
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
