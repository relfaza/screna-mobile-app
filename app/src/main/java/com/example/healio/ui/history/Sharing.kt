package com.example.healio.ui.history

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.ui.result.Chip
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight

private fun statusColors(status: String): Pair<Color, Color> = when (status) {
    "AKTIF" -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
    "DICABUT" -> Color(0xFFFDECEA) to Color(0xFFC62828)
    else -> Color(0xFFEEF3F3) to Color(0xFF5B6B6B)
}

private fun statusLabel(status: String) = when (status) {
    "AKTIF" -> "Aktif"
    "DICABUT" -> "Dicabut"
    "KEDALUWARSA" -> "Kedaluwarsa"
    else -> status
}

fun describeSharedData(o: ShareOptionsDto): String = buildList {
    add("hasil triase & dugaan")
    if (o.jawaban) add("jawaban gejala")
    if (o.jejakAturan) add("jejak penalaran")
    if (o.konteks) add("durasi & kelompok rentan")
}.joinToString(", ")

fun copyAccessCode(context: Context, token: String) {
    val clip = ClipData.newPlainText("Kode akses Screna", token).apply {
        // SEC-04 (MASVS-PLATFORM): tandai token akses sebagai sensitif agar tidak tampil di pratinjau clipboard (API 33+).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
    }
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
    Toast.makeText(context, "Kode akses disalin", Toast.LENGTH_SHORT).show()
}

/**
 * Manajemen Izin & Catatan Dokter pada Detail Sesi S7 (Swimlane 4):
 * Menampilkan status aktif/kedaluwarsa/dicabut, riwayat dibuka dokter, kode akses HLO-… (K9),
 * catatan tindak lanjut dokter, serta tombol cabut akses seketika.
 */
@Composable
fun SharesManagementSection(
    shares: List<ShareInfoDto>,
    isBusy: Boolean,
    onOpenShareWizard: () -> Unit,
    onRequestRevoke: (Long) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Manajemen Izin & Catatan Dokter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Ahli pakar hanya dapat melihat hasil ini bila Anda membagikannya, selama waktu yang Anda tentukan. Akses dapat dicabut seketika kapan saja.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (shares.isEmpty()) {
                Text(
                    "Belum pernah dibagikan ke ahli pakar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                shares.forEach { share ->
                    ShareCard(share = share, isBusy = isBusy, onRevoke = { onRequestRevoke(share.id) })
                }
            }
            Button(
                onClick = onOpenShareWizard,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Bagikan ke Ahli Pakar") }
        }
    }
}

@Composable
private fun ShareCard(share: ShareInfoDto, isBusy: Boolean, onRevoke: () -> Unit) {
    val context = LocalContext.current
    val (bg, fg) = statusColors(share.status)
    Surface(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    share.doctorName ?: "Ahli Pakar (Kode Akses)",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Chip(statusLabel(share.status), container = bg, color = fg)
            }
            Text("Data: ${describeSharedData(share.options)}", style = MaterialTheme.typography.bodySmall)
            Text(
                when (share.status) {
                    "DICABUT" -> "Dicabut ${formatIso(share.revokedAt)}"
                    "KEDALUWARSA" -> "Berakhir ${formatIso(share.expiresAt)}"
                    else -> "Aktif hingga ${formatIso(share.expiresAt)} (${share.durasiHari} hari)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (share.openCount > 0) "Dibuka ahli pakar ${share.openCount} kali, terakhir ${formatIso(share.lastOpenedAt)}"
                else "Belum dibuka ahli pakar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (share.status == "AKTIF") {
                AccessCodeBox(share.token, onCopy = { copyAccessCode(context, share.token) })
            }
            share.doctorNote?.let { note ->
                Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Catatan tindak lanjut ahli pakar · ${formatIso(share.doctorNoteAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(note, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (share.status == "AKTIF") {
                OutlinedButton(
                    onClick = onRevoke,
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Cabut akses seketika") }
            }
        }
    }
}

@Composable
fun AccessCodeBox(token: String, onCopy: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Kode akses untuk ahli pakar", style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SelectionContainer(Modifier.weight(1f)) {
                Text(token, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onCopy) { Text("Salin") }
        }
    }
}
