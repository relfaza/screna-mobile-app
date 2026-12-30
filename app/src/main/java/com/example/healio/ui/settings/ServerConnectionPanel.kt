package com.example.healio.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.BuildConfig
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch

private const val PRESET_USB = "http://127.0.0.1:3000/"
private const val PRESET_EMULATOR = "http://10.0.2.2:3000/"

/**
 * Panel pengaturan koneksi server Screna (Kabel USB, Emulator, atau Wi-Fi LAN / HTTPS Tunnel).
 * Mode sunting hanya aktif pada build debug agar build release tetap terkunci pada HTTPS produksi.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerConnectionPanel(
    container: AppContainer,
    onSyncedKbVersion: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val currentUrl = settings?.serverUrl ?: return
    val scope = rememberCoroutineScope()

    var draftUrl by rememberSaveable(currentUrl) { mutableStateOf(currentUrl) }
    var testing by remember { mutableStateOf(false) }
    var statusOk by remember { mutableStateOf<Boolean?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
    ) {
        if (BuildConfig.DEBUG) {
            Text(
                text = "Pilih Mode Koneksi Server",
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            ) {
                ScrenaFilterChip(
                    label = "Kabel USB",
                    selected = draftUrl.trim().equals(PRESET_USB, ignoreCase = true) ||
                        draftUrl.trim().equals("http://localhost:3000/", ignoreCase = true),
                    onClick = {
                        draftUrl = PRESET_USB
                        statusMessage = null
                    },
                )
                ScrenaFilterChip(
                    label = "Emulator",
                    selected = draftUrl.trim().equals(PRESET_EMULATOR, ignoreCase = true),
                    onClick = {
                        draftUrl = PRESET_EMULATOR
                        statusMessage = null
                    },
                )
                ScrenaFilterChip(
                    label = "Wi-Fi / Custom",
                    selected = !draftUrl.trim().equals(PRESET_USB, ignoreCase = true) &&
                        !draftUrl.trim().equals(PRESET_EMULATOR, ignoreCase = true),
                    onClick = {
                        if (draftUrl == PRESET_USB || draftUrl == PRESET_EMULATOR) {
                            draftUrl = "http://192.168."
                        }
                        statusMessage = null
                    },
                )
            }

            ScrenaTextField(
                value = draftUrl,
                onValueChange = {
                    draftUrl = it
                    statusMessage = null
                },
                label = "Alamat server Screna",
                placeholder = "http://192.168.1.10:3000/",
                supportingText = "Kabel USB: jalankan scripts/jalankan-hp.ps1 lalu pakai 127.0.0.1:3000. Wi-Fi: isi IP laptop atau URL HTTPS tunnel.",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )

            statusMessage?.let { msg ->
                ScrenaBanner(
                    message = msg,
                    tone = if (statusOk == true) ScrenaBannerTone.SUCCESS else ScrenaBannerTone.DANGER,
                )
            }

            ScrenaSecondaryButton(
                text = if (testing) "Menguji & Menyinkronkan..." else "Simpan & Tes Koneksi",
                loading = testing,
                enabled = draftUrl.isNotBlank() && !testing,
                height = ScrenaTheme.spacing.compactButtonHeight,
                onClick = {
                    testing = true
                    statusMessage = null
                    scope.launch {
                        val cleaned = draftUrl.trim().let {
                            if (it.endsWith("/")) it else "$it/"
                        }
                        val check = container.testServerConnection(cleaned)
                        if (check.ok) {
                            container.settings.setServerUrl(cleaned)
                            draftUrl = cleaned
                            container.syncKnowledgeBase(force = true)
                            onSyncedKbVersion?.invoke(container.knowledgeBase.current().version)
                            statusOk = true
                            statusMessage = check.message
                        } else {
                            statusOk = false
                            statusMessage = check.message
                        }
                        testing = false
                    }
                },
            )
        } else {
            Text(
                text = "Server aktif: $currentUrl",
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
            )
        }
    }
}
