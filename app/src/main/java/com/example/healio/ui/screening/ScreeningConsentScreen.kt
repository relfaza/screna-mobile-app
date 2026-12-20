package com.example.healio.ui.screening

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.ui.start.FALLBACK_DISCLAIMER
import com.example.healio.ui.theme.DangerBg
import com.example.healio.ui.theme.DangerText

/**
 * S4 — Informed Consent Skrining (UU PDP No. 27/2022) sebelum pertanyaan skrining dimulai.
 * Bila pasien menolak, kembali ke Beranda (sesuai diagram Beranda → S4 & PRD F-4).
 */
@Composable
fun ScreeningConsentScreen(
    disclaimer: String?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecline) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali ke Beranda")
            }
            Text(
                "Persetujuan Skrining",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }

        Text(
            disclaimer?.replace("Healio", "Screna") ?: FALLBACK_DISCLAIMER,
            style = MaterialTheme.typography.bodyMedium,
        )

        Surface(color = DangerBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tanda bahaya?", color = DangerText, fontWeight = FontWeight.Bold)
                Text(
                    "Bila mengalami muntah darah, BAB hitam, nyeri perut hebat, atau sesak napas, jangan menunda — segera ke IGD atau hubungi 119.",
                    color = DangerText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        CheckRow(
            checked = agreed,
            onChange = { agreed = it },
            title = "Saya menyetujui pemrosesan jawaban skrining ini",
            desc = "Saya memahami Screna hanya memberi skrining awal & edukasi (bukan diagnosis), dan tidak merekomendasikan obat.",
        )

        Button(
            onClick = onAgree,
            enabled = agreed,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Setuju dan Lanjutkan")
        }

        OutlinedButton(
            onClick = onDecline,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Kembali ke Beranda")
        }
    }
}
