package com.example.healio

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.data.ThemeMode
import com.example.healio.ui.HealioApp
import com.example.healio.ui.theme.HealioTheme

class MainActivity : ComponentActivity() {
    private var openSessionId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // SEC-04: Proteksi screenshot & Recents thumbnail hanya di build release (dapat dimatikan via properti demo).
        if (BuildConfig.ENABLE_SCREEN_PROTECTION) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }

        enableEdgeToEdge()
        openSessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L).takeIf { it > 0 }

        // UX-02: Izin POST_NOTIFICATIONS tidak lagi diminta pada cold-start; diminta secara kontekstual
        // saat hasil T2/T3 menjadwalkan pengingat atau ketika pengguna mengaktifkan notifikasi di Pengaturan.
        val container = (application as HealioApplication).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings?.themeMode ?: ThemeMode.SYSTEM) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            HealioTheme(darkTheme = darkTheme) {
                HealioApp(container, openSessionId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openSessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L).takeIf { it > 0 }
    }

    companion object {
        const val EXTRA_SESSION_ID = "healio.session_id"
    }
}
