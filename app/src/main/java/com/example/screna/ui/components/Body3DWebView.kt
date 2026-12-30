package com.example.screna.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.screna.ui.theme.ScrenaTheme
import com.google.gson.Gson

private const val ASSET_VIRTUAL_HOST = "appassets.androidplatform.net"
private const val ASSET_VIEWER_URL = "https://$ASSET_VIRTUAL_HOST/assets/body3d/viewer.html"

/**
 * WebView khusus viewer anatomi 3D agar gestur putar 360 derajat (OrbitControls) tidak direbut
 * oleh container scroll vertikal induk saat pengguna menyentuh model 3D.
 */
@SuppressLint("ViewConstructor")
private class Anatomy3DWebView(context: Context) : WebView(context) {
    var allowOrbitTouch: Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (allowOrbitTouch) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE,
                -> parent?.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL,
                -> parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return super.onTouchEvent(event)
    }
}

private class Body3DJsBridge(
    private val onSelectCategory: (String) -> Unit,
    private val onSelectPain: (String) -> Unit,
    private val onReady: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onSelectCategory(code: String) {
        mainHandler.post { onSelectCategory.invoke(code) }
    }

    @JavascriptInterface
    fun onSelectPain(code: String) {
        mainHandler.post { onSelectPain.invoke(code) }
    }

    @JavascriptInterface
    fun onReady() {
        mainHandler.post { onReady.invoke() }
    }
}

private data class Body3DConfigPayload(
    val mode: String,
    val selectedCategories: List<String>,
    val selectedPain: String?,
    val isDark: Boolean,
    val onColoredCanvas: Boolean,
    val compact: Boolean,
)

private fun guessMimeType(assetPath: String): String = when {
    assetPath.endsWith(".html", ignoreCase = true) -> "text/html"
    assetPath.endsWith(".js", ignoreCase = true) || assetPath.endsWith(".mjs", ignoreCase = true) -> "application/javascript"
    assetPath.endsWith(".glb", ignoreCase = true) -> "model/gltf-binary"
    assetPath.endsWith(".gltf", ignoreCase = true) -> "model/gltf+json"
    assetPath.endsWith(".css", ignoreCase = true) -> "text/css"
    assetPath.endsWith(".png", ignoreCase = true) -> "image/png"
    assetPath.endsWith(".jpg", ignoreCase = true) || assetPath.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
    else -> "application/octet-stream"
}

/**
 * Viewport Three.js WebGL2 100% offline untuk menampilkan model 3D tubuh manusia asli (`human_body.glb`).
 * Seluruh file dimuat dari `assets/body3d/` via domain virtual HTTPS sehingga bebas masalah CORS.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Body3DWebViewCanvas(
    mode: Body3DViewMode,
    selectedCategories: Set<String>,
    selectedPain: String?,
    isDark: Boolean,
    onColoredCanvas: Boolean,
    compact: Boolean,
    resetSignal: Int,
    onSelectCategory: (String) -> Unit,
    onSelectPain: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stageBg = when {
        onColoredCanvas && isDark -> Color(0xFF0D1E36)
        onColoredCanvas -> Color(0xFF0F2D52)
        isDark -> Color(0xFF162231)
        else -> Color(0xFFEDF3F8)
    }

    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(stageBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Pratinjau 3D Tubuh",
                style = ScrenaTheme.textScale.caption1,
                color = if (onColoredCanvas || isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF475569),
            )
        }
        return
    }

    val gson = remember { Gson() }
    val latestOnSelectCategory = remember { mutableStateOf(onSelectCategory) }.also { it.value = onSelectCategory }
    val latestOnSelectPain = remember { mutableStateOf(onSelectPain) }.also { it.value = onSelectPain }
    val configJson = remember(mode, selectedCategories, selectedPain, isDark, onColoredCanvas, compact) {
        gson.toJson(
            Body3DConfigPayload(
                mode = mode.name,
                selectedCategories = selectedCategories.toList().sorted(),
                selectedPain = selectedPain,
                isDark = isDark,
                onColoredCanvas = onColoredCanvas,
                compact = compact,
            )
        )
    }

    val latestConfigJson = remember { mutableStateOf(configJson) }.also { it.value = configJson }
    var isReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<Anatomy3DWebView?>(null) }

    LaunchedEffect(webViewRef, isReady, configJson) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isReady) {
            wv.evaluateJavascript("window.screna3D && window.screna3D.configure($configJson);", null)
        }
    }

    LaunchedEffect(webViewRef, isReady, resetSignal) {
        if (resetSignal > 0 && isReady) {
            webViewRef?.evaluateJavascript("window.screna3D && window.screna3D.resetView();", null)
        }
    }

    Box(modifier = modifier.background(stageBg)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val bgInt = when {
                    onColoredCanvas && isDark -> AndroidColor.parseColor("#0D1E36")
                    onColoredCanvas -> AndroidColor.parseColor("#0F2D52")
                    isDark -> AndroidColor.parseColor("#162231")
                    else -> AndroidColor.parseColor("#EDF3F8")
                }

                Anatomy3DWebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(bgInt)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        mediaPlaybackRequiresUserGesture = true
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse? {
                            val uri = request.url
                            if (uri.host != ASSET_VIRTUAL_HOST) return null
                            val path = uri.path ?: return null
                            if (!path.startsWith("/assets/")) return null
                            val assetPath = path.removePrefix("/assets/").trimStart('/')
                            return runCatching {
                                val stream = ctx.assets.open(assetPath)
                                WebResourceResponse(
                                    guessMimeType(assetPath),
                                    if (assetPath.endsWith(".glb", true) || assetPath.endsWith(".png", true) || assetPath.endsWith(".jpg", true)) null else "UTF-8",
                                    200,
                                    "OK",
                                    mapOf(
                                        "Access-Control-Allow-Origin" to "*",
                                        "Cache-Control" to "no-store",
                                    ),
                                    stream,
                                )
                            }.getOrNull()
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(
                                "window.screna3D && window.screna3D.configure(${latestConfigJson.value});",
                                null,
                            )
                        }
                    }

                    addJavascriptInterface(
                        Body3DJsBridge(
                            onSelectCategory = { code -> latestOnSelectCategory.value(code) },
                            onSelectPain = { code -> latestOnSelectPain.value(code) },
                            onReady = {
                                isReady = true
                                post {
                                    evaluateJavascript(
                                        "window.screna3D && window.screna3D.configure(${latestConfigJson.value});",
                                        null,
                                    )
                                }
                            },
                        ),
                        "Screna3DBridge",
                    )

                    loadUrl(ASSET_VIEWER_URL)
                    webViewRef = this
                }
            },
            update = { wv ->
                wv.allowOrbitTouch = true
            },
            onRelease = { wv ->
                webViewRef = null
                wv.stopLoading()
                wv.removeJavascriptInterface("Screna3DBridge")
                wv.destroy()
            },
        )

        AnimatedVisibility(
            visible = !isReady,
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(stageBg),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        color = if (onColoredCanvas || isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(if (compact) 22.dp else 28.dp),
                    )
                    if (!compact) {
                        Text(
                            text = "Memuat model 3D...",
                            style = ScrenaTheme.textScale.caption2.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = if (onColoredCanvas || isDark) {
                                Color.White.copy(alpha = 0.78f)
                            } else {
                                Color(0xFF475569)
                            },
                        )
                    }
                }
            }
        }
    }
}
