package com.example.screna.ui.screening

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screna.R
import com.example.screna.ui.components.ScrenaLiquidGlassPage
import com.example.screna.ui.start.FALLBACK_DISCLAIMER
import com.example.screna.ui.theme.ScrenaTheme

/**
 * S4 - Informed Consent Skrining (UU PDP No. 27/2022) dengan estetika Apple Liquid Glass
 * di atas kanvas biru langit solid (selaras penuh dengan Beranda & alur Skrining).
 */
@Composable
fun ScreeningConsentScreen(
    disclaimer: String?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(false) }
    val isDark = ScrenaTheme.colors.isDark
    val canvasBg = screeningCanvasColor(isDark)
    val scroll = rememberScrollState()

    ScrenaLiquidGlassPage(
        title = stringResource(R.string.screening_consent_title),
        onBack = onDecline,
        onColoredCanvas = canvasBg,
        isScrolled = scroll.value > 2,
    ) { topClearance ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(
                    start = ScrenaTheme.spacing.screenHorizontal,
                    end = ScrenaTheme.spacing.screenHorizontal,
                    top = topClearance + 16.dp,
                    bottom = 36.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Emblem kaca Liquid Glass melingkar ala Apple
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(0.9.dp, Color.White.copy(alpha = 0.36f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            AestheticStepHeading(
                title = stringResource(R.string.label_not_diagnosis),
                subtitle = "Pahami batas skrining awal dan perlindungan data Anda sebelum memulai.",
            )

            // Kartu Liquid Glass berisi teks disclaimer & 3 poin ringkas
            AestheticGlassSectionCard(
                title = stringResource(R.string.screening_consent_title),
                subtitle = "Panduan singkat sebelum menjawab pertanyaan",
                icon = Icons.Outlined.Shield,
            ) {
                Text(
                    text = (disclaimer?.replace("Healio", "Screna") ?: FALLBACK_DISCLAIMER)
                        .replace('\u2014', '-')
                        .replace('\u2013', '-'),
                    style = ScrenaTheme.textScale.callout.copy(lineHeight = 21.sp),
                    color = Color.White.copy(alpha = 0.90f),
                )

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = Color.White.copy(alpha = 0.22f),
                )

                ConsentHighlightRow(
                    icon = Icons.Outlined.MedicalServices,
                    title = "Skrining awal non-obat",
                    detail = "Tidak memberikan resep, dosis, atau diagnosis medis pasti.",
                )
                ConsentHighlightRow(
                    icon = Icons.Outlined.VerifiedUser,
                    title = "Bukan pengganti dokter",
                    detail = "Bila keluhan berat atau ragu, segera kunjungi fasilitas kesehatan terdekat.",
                )
                ConsentHighlightRow(
                    icon = Icons.Outlined.Lock,
                    title = "Perlindungan data pribadi",
                    detail = "Jawaban diproses aman dan hanya untuk riwayat skrining Anda (UU PDP No. 27/2022).",
                )
            }

            // Callout bahaya darurat bernuansa ruby kaca transparan
            AestheticGlassInfoBanner(
                title = stringResource(R.string.screening_consent_danger_title),
                message = stringResource(R.string.screening_consent_danger_body)
                    .replace('\u2014', '-')
                    .replace('\u2013', '-'),
                isDanger = true,
            )

            // Baris persetujuan interaktif Apple Liquid Glass
            AestheticGlassSectionCard {
                AestheticGlassCheckRow(
                    checked = agreed,
                    onCheckedChange = { agreed = it },
                    title = stringResource(R.string.screening_consent_check_title),
                    subtitle = stringResource(R.string.screening_consent_check_desc),
                )
            }

            Spacer(Modifier.height(4.dp))

            AestheticWhitePillButton(
                text = stringResource(R.string.screening_consent_agree),
                enabled = agreed,
                onClick = onAgree,
            )
        }
    }
}

@Composable
private fun ConsentHighlightRow(
    icon: ImageVector,
    title: String,
    detail: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
            )
            Text(
                text = detail,
                style = ScrenaTheme.textScale.caption2.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                ),
                color = Color.White.copy(alpha = 0.80f),
            )
        }
    }
}
