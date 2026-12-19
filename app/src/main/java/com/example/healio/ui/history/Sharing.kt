package com.example.healio.ui.history

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.data.remote.ApiException
import com.example.healio.data.remote.DoctorDto
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.ui.result.Chip
import com.example.healio.ui.screening.CheckRow
import com.example.healio.ui.theme.DangerRed
import com.example.healio.ui.theme.HealioTealLight
import kotlinx.coroutines.launch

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

private fun sharedData(o: ShareOptionsDto): String = buildList {
    add("hasil triase & dugaan")
    if (o.jawaban) add("jawaban gejala")
    if (o.jejakAturan) add("jejak penalaran")
    if (o.konteks) add("durasi & kelompok rentan")
}.joinToString(", ")

private fun copyCode(context: Context, token: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Kode akses Healio", token))
    Toast.makeText(context, "Kode akses disalin", Toast.LENGTH_SHORT).show()
}

/** Daftar akses dokter untuk satu hasil skrining, termasuk catatan dokter dan tombol cabut. */
@Composable
fun SharesSection(
    container: AppContainer,
    shares: List<ShareInfoDto>,
    onShare: () -> Unit,
    onChanged: () -> Unit,
) {
    var revoking by remember { mutableStateOf<ShareInfoDto?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Berbagi ke dokter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Dokter hanya dapat melihat hasil ini bila Anda membagikannya, untuk waktu yang Anda tentukan. Akses dapat dicabut kapan saja.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            shares.forEach { share ->
                ShareCard(share, onRevoke = { revoking = share })
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Bagikan ke dokter") }
        }
    }

    revoking?.let { share ->
        AlertDialog(
            onDismissRequest = { if (!busy) revoking = null },
            title = { Text("Cabut akses dokter?") },
            text = {
                Text(
                    "${share.doctorName ?: "Dokter dengan kode akses ini"} tidak akan bisa membuka hasil skrining ini lagi. " +
                        "Catatan yang sudah ditulis dokter tetap tersimpan."
                )
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            container.screenings.revokeShare(share.id)
                            onChanged()
                        } catch (e: ApiException) {
                            error = e.message
                        } finally {
                            busy = false
                            revoking = null
                        }
                    }
                }) { Text(if (busy) "Mencabut…" else "Cabut akses", color = DangerRed) }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { revoking = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun ShareCard(share: ShareInfoDto, onRevoke: () -> Unit) {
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
                    share.doctorName ?: "Dokter dengan kode akses",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Chip(statusLabel(share.status), container = bg, color = fg)
            }
            Text("Data: ${sharedData(share.options)}", style = MaterialTheme.typography.bodySmall)
            Text(
                when (share.status) {
                    "DICABUT" -> "Dicabut ${formatIso(share.revokedAt)}"
                    "KEDALUWARSA" -> "Berakhir ${formatIso(share.expiresAt)}"
                    else -> "Berlaku sampai ${formatIso(share.expiresAt)} (${share.durasiHari} hari)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (share.openCount > 0) "Dibuka dokter ${share.openCount} kali, terakhir ${formatIso(share.lastOpenedAt)}"
                else "Belum dibuka dokter",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (share.status == "AKTIF") {
                AccessCode(share.token, onCopy = { copyCode(context, share.token) })
            }
            share.doctorNote?.let { note ->
                Surface(color = HealioTealLight, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Catatan dokter · ${formatIso(share.doctorNoteAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(note, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (share.status == "AKTIF") {
                OutlinedButton(
                    onClick = onRevoke,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Cabut akses") }
            }
        }
    }
}

@Composable
private fun AccessCode(token: String, onCopy: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Kode akses untuk dokter", style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SelectionContainer(Modifier.weight(1f)) {
                Text(token, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onCopy) { Text("Salin") }
        }
    }
}

/** Formulir berbagi: pilih dokter, data yang dibagikan, lama akses, lalu persetujuan eksplisit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareDialog(container: AppContainer, sessionId: Long, onDismiss: () -> Unit, onShared: () -> Unit) {
    val context = LocalContext.current
    var doctors by remember { mutableStateOf<Load<List<DoctorDto>>>(Load.Loading) }
    var doctorId by remember { mutableStateOf<Long?>(null) }
    var jawaban by remember { mutableStateOf(true) }
    var jejak by remember { mutableStateOf(true) }
    var konteks by remember { mutableStateOf(true) }
    var days by remember { mutableStateOf(3) }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var created by remember { mutableStateOf<ShareInfoDto?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        doctors = try {
            Load.Ok(container.screenings.doctors())
        } catch (e: ApiException) {
            Load.Failed(e.message ?: "Daftar dokter tidak dapat dimuat.")
        }
    }

    val done = created
    if (done != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Hasil sudah dibagikan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (done.doctorName != null) "${done.doctorName} kini dapat membuka hasil ini di kotak masuk web Healio selama ${done.durasiHari} hari."
                        else "Berikan kode akses berikut kepada dokter Anda. Kode berlaku ${done.durasiHari} hari dan hanya untuk satu dokter."
                    )
                    AccessCode(done.token, onCopy = { copyCode(context, done.token) })
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } },
        )
        return
    }

    val chosenName = (doctors as? Load.Ok)?.data?.firstOrNull { it.id == doctorId }?.nama
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Bagikan ke dokter") },
        text = {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Dokter tujuan", fontWeight = FontWeight.Bold)
                when (val d = doctors) {
                    Load.Loading -> CircularProgressIndicator()
                    is Load.Failed -> Text(d.message, color = MaterialTheme.colorScheme.error)
                    is Load.Ok -> {
                        d.data.forEach { doc ->
                            DoctorOption(
                                selected = doctorId == doc.id,
                                title = doc.nama,
                                desc = listOfNotNull(doc.spesialisasi, doc.instansi).joinToString(" · "),
                                onSelect = { doctorId = doc.id },
                            )
                        }
                        DoctorOption(
                            selected = doctorId == null,
                            title = "Dokter lain (pakai kode akses)",
                            desc = "Anda memberikan kode kepada dokter. Dokter pertama yang membukanya menjadi satu-satunya penerima.",
                            onSelect = { doctorId = null },
                        )
                    }
                }
                Text("Data yang dibagikan", fontWeight = FontWeight.Bold)
                Text(
                    "Hasil triase dan dugaan kondisi selalu dibagikan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CheckRow(jawaban, { jawaban = it }, "Jawaban gejala", "Daftar pertanyaan dan jawaban Ya/Tidak Anda.")
                CheckRow(jejak, { jejak = it }, "Jejak penalaran", "Aturan yang membentuk hasil skrining.")
                CheckRow(konteks, { konteks = it }, "Durasi & kelompok rentan", "Lama keluhan dan status kelompok rentan.")
                Text("Lama akses", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 7).forEach { d ->
                        FilterChip(selected = days == d, onClick = { days = d }, label = { Text("$d hari") })
                    }
                }
                CheckRow(
                    checked = consent,
                    onChange = { consent = it },
                    title = "Saya mengizinkan ${chosenName ?: "dokter penerima kode"} melihat data di atas selama $days hari",
                    desc = "Setiap kali dokter membuka hasil ini tercatat. Anda dapat mencabut akses kapan saja.",
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = consent && !busy && doctors is Load.Ok,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            created = container.screenings.share(
                                sessionId = sessionId,
                                doctorId = doctorId,
                                options = ShareOptionsDto(jawaban = jawaban, jejakAturan = jejak, konteks = konteks),
                                days = days,
                            )
                            onShared()
                        } catch (e: ApiException) {
                            error = e.message
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text(if (busy) "Membagikan…" else "Bagikan") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun DoctorOption(selected: Boolean, title: String, desc: String, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(12.dp))
        Column(Modifier.padding(top = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
