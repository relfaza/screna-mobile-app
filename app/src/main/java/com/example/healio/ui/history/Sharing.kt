package com.example.healio.ui.history

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.healio.R
import com.example.healio.data.remote.ShareInfoDto
import com.example.healio.data.remote.ShareOptionsDto
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.theme.ScrenaTheme

private fun statusTone(status: String): ScrenaBadgeTone = when (status) {
    "AKTIF" -> ScrenaBadgeTone.SUCCESS
    "DICABUT" -> ScrenaBadgeTone.DANGER
    else -> ScrenaBadgeTone.NEUTRAL
}

@Composable
private fun statusLabel(status: String): String = when (status) {
    "AKTIF" -> stringResource(R.string.share_status_active)
    "DICABUT" -> stringResource(R.string.share_status_revoked)
    "KEDALUWARSA" -> stringResource(R.string.share_status_expired)
    else -> status
}

fun describeSharedData(o: ShareOptionsDto): String = buildList {
    add("hasil triase & dugaan")
    if (o.jawaban) add("jawaban gejala")
    if (o.jejakAturan) add("jejak penalaran")
    if (o.konteks) add("durasi & kelompok rentan")
}.joinToString(", ")

fun copyAccessCode(context: Context, token: String) {
    val clip = ClipData.newPlainText(context.getString(R.string.share_code_label), token).apply {
        // SEC-04 (MASVS-PLATFORM): tandai token akses sebagai sensitif agar tidak tampil di pratinjau clipboard (API 33+).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
    }
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
    Toast.makeText(context, context.getString(R.string.share_code_copied_toast), Toast.LENGTH_SHORT).show()
}

/**
 * Manajemen Izin & Catatan Dokter pada Detail Sesi S7 (Swimlane 4).
 */
@Composable
fun SharesManagementSection(
    shares: List<ShareInfoDto>,
    isBusy: Boolean,
    onOpenShareWizard: () -> Unit,
    onRequestRevoke: (Long) -> Unit,
) {
    ScrenaCard {
        Text(
            text = stringResource(R.string.share_section_title),
            style = ScrenaTheme.textScale.headline,
        )
        Text(
            text = stringResource(R.string.share_section_desc),
            style = ScrenaTheme.textScale.footnote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (shares.isEmpty()) {
            Text(
                text = stringResource(R.string.share_section_empty),
                style = ScrenaTheme.textScale.footnote,
                color = ScrenaTheme.colors.textTertiary,
            )
        } else {
            shares.forEach { share ->
                ShareCard(share = share, isBusy = isBusy, onRevoke = { onRequestRevoke(share.id) })
            }
        }
        ScrenaPrimaryButton(
            text = stringResource(R.string.share_section_cta),
            leadingIcon = Icons.Outlined.Share,
            enabled = !isBusy,
            onClick = onOpenShareWizard,
        )
    }
}

@Composable
private fun ShareCard(share: ShareInfoDto, isBusy: Boolean, onRevoke: () -> Unit) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
        color = ScrenaTheme.colors.surfaceSubtle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(ScrenaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = share.doctorName ?: stringResource(R.string.share_card_default_doctor),
                    style = ScrenaTheme.textScale.subheadline,
                    modifier = Modifier.weight(1f),
                )
                ScrenaPillBadge(text = statusLabel(share.status), tone = statusTone(share.status))
            }
            Text(
                text = stringResource(R.string.share_card_data_prefix, describeSharedData(share.options)),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when (share.status) {
                    "DICABUT" -> stringResource(R.string.share_card_revoked_at, formatIso(share.revokedAt))
                    "KEDALUWARSA" -> stringResource(R.string.share_card_expired_at, formatIso(share.expiresAt))
                    else -> stringResource(R.string.share_card_active_until, formatIso(share.expiresAt), share.durasiHari)
                },
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (share.openCount > 0) {
                    stringResource(R.string.share_card_opened_count, share.openCount, formatIso(share.lastOpenedAt))
                } else {
                    stringResource(R.string.share_card_not_opened)
                },
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (share.status == "AKTIF") {
                AccessCodeBox(share.token, onCopy = { copyAccessCode(context, share.token) })
            }
            share.doctorNote?.let { note ->
                ScrenaTintedCard(contentPadding = ScrenaTheme.spacing.sm) {
                    Text(
                        text = stringResource(R.string.share_card_doctor_note_header, formatIso(share.doctorNoteAt)),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(text = note, style = ScrenaTheme.textScale.callout)
                }
            }
            if (share.status == "AKTIF") {
                ScrenaDestructiveButton(
                    text = stringResource(R.string.share_card_revoke_btn),
                    solid = false,
                    enabled = !isBusy,
                    height = ScrenaTheme.spacing.compactButtonHeight,
                    onClick = onRevoke,
                )
            }
        }
    }
}

@Composable
fun AccessCodeBox(token: String, onCopy: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(ScrenaTheme.radius.sm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.sm, vertical = ScrenaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs),
        ) {
            Text(
                text = stringResource(R.string.share_code_label),
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer(Modifier.weight(1f)) {
                    Text(
                        text = token,
                        style = ScrenaTheme.textScale.mono,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                ScrenaTertiaryButton(
                    text = stringResource(R.string.share_code_copy),
                    leadingIcon = Icons.Outlined.ContentCopy,
                    onClick = onCopy,
                )
            }
        }
    }
}
