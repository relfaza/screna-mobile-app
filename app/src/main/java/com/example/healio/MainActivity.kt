package com.example.healio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.healio.ui.HealioApp
import com.example.healio.ui.theme.HealioTheme

class MainActivity : ComponentActivity() {
    private var openSessionId by mutableStateOf<Long?>(null)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* pengingat bersifat opsional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openSessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L).takeIf { it > 0 }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val container = (application as HealioApplication).container
        setContent {
            HealioTheme {
                HealioApp(container, openSessionId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openSessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L).takeIf { it > 0 }
    }

    /**
     * Normalisasi O(1) event ACTION_SCROLL dari mouse wheel / touchpad (terutama Android Emulator Windows)
     * yang sering datang sebagai SOURCE_TOUCHSCREEN / TOOL_TYPE_FINGER atau SOURCE_ROTARY_ENCODER
     * sehingga Jetpack Compose meneruskannya mulus ke LazyColumn & verticalScroll di seluruh layar.
     */
    override fun dispatchGenericMotionEvent(ev: MotionEvent?): Boolean {
        if (ev != null && ev.actionMasked == MotionEvent.ACTION_SCROLL && ev.pointerCount > 0) {
            val isAlreadyMouse = ev.isFromSource(InputDevice.SOURCE_MOUSE) &&
                ev.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE
            val vScroll = ev.getAxisValue(MotionEvent.AXIS_VSCROLL)
            val hScroll = ev.getAxisValue(MotionEvent.AXIS_HSCROLL)
            val rotaryScroll = ev.getAxisValue(MotionEvent.AXIS_SCROLL)
            val needsNormalization = !isAlreadyMouse ||
                (vScroll == 0f && hScroll == 0f && rotaryScroll != 0f) ||
                (ev.x == 0f && ev.y == 0f)

            if (needsNormalization) {
                val normalized = normalizeScrollEvent(ev, vScroll, rotaryScroll)
                if (normalized != null) {
                    return try {
                        super.dispatchGenericMotionEvent(normalized)
                    } finally {
                        normalized.recycle()
                    }
                }
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    private fun normalizeScrollEvent(ev: MotionEvent, vScroll: Float, rotaryScroll: Float): MotionEvent? {
        val count = ev.pointerCount
        val properties = Array(count) { i ->
            MotionEvent.PointerProperties().also {
                ev.getPointerProperties(i, it)
                it.toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        }
        val fallbackX = window.decorView.width / 2f
        val fallbackY = window.decorView.height / 2f
        val coords = Array(count) { i ->
            MotionEvent.PointerCoords().also {
                ev.getPointerCoords(i, it)
                if (it.x == 0f && it.y == 0f && fallbackX > 0f && fallbackY > 0f) {
                    it.x = fallbackX
                    it.y = fallbackY
                }
                if (vScroll == 0f && rotaryScroll != 0f) {
                    it.setAxisValue(MotionEvent.AXIS_VSCROLL, rotaryScroll)
                }
            }
        }
        return MotionEvent.obtain(
            ev.downTime,
            ev.eventTime,
            ev.action,
            count,
            properties,
            coords,
            ev.metaState,
            ev.buttonState,
            ev.xPrecision,
            ev.yPrecision,
            ev.deviceId,
            ev.edgeFlags,
            InputDevice.SOURCE_MOUSE,
            ev.flags,
        )
    }

    companion object {
        const val EXTRA_SESSION_ID = "healio.session_id"
    }
}
