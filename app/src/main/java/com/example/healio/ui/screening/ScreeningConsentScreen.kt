package com.example.healio.ui.screening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaObsidianButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTopBar
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.ScrenaTheme

/**
 * S4 — Informed Consent Skrining (UU PDP No. 27/2022) sebelum pertanyaan skrining dimulai.
 * Bila pasien menolak, kembali ke Beranda (sesuai diagram Beranda → S4 & PRD F-4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreeningConsentScreen(
    disclaimer: String?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 180.dp)
        Column(modifier = Modifier.fillMaxSize()) {
            ScrenaTopBar(
                title = stringResource(R.string.screening_consent_title),
                onBack = onDecline,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = ScrenaTheme.spacing.screenHorizontal,
                        vertical = ScrenaTheme.spacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
            ) {
            ScrenaCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                            .background(ScrenaTheme.colors.cyanTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ScrenaTheme.iconSize.md),
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_not_diagnosis),
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = disclaimer?.replace("Healio", "Screna") ?: FALLBACK_DISCLAIMER,
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ScrenaBanner(
                title = stringResource(R.string.screening_consent_danger_title),
                message = stringResource(R.string.screening_consent_danger_body),
                tone = ScrenaBannerTone.DANGER,
            )

            ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
                ScrenaCheckRow(
                    checked = agreed,
                    onCheckedChange = { agreed = it },
                    title = stringResource(R.string.screening_consent_check_title),
                    subtitle = stringResource(R.string.screening_consent_check_desc),
                )
            }

            Spacer(Modifier.height(ScrenaTheme.spacing.xs))

            ScrenaObsidianButton(
                text = stringResource(R.string.screening_consent_agree),
                enabled = agreed,
                onClick = onAgree,
            )

            ScrenaTertiaryButton(
                text = stringResource(R.string.screening_consent_decline),
                onClick = onDecline,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            }
        }
    }
}
