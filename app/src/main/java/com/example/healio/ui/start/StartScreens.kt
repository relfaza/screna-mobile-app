package com.example.healio.ui.start

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.healio.AppContainer
import com.example.healio.R
import com.example.healio.data.BootResult
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaCheckRow
import com.example.healio.ui.components.ScrenaObsidianButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_MIN_MS = 2_000L

const val FALLBACK_DISCLAIMER =
    "Screna adalah alat bantu skrining awal dan edukasi gangguan pencernaan, bukan alat diagnosis dan bukan " +
        "pengganti pemeriksaan tenaga medis. Dalam keadaan darurat segera ke IGD atau hubungi 119."

/** Ada jaringan yang mengaku tersambung ke internet (server lokal pengembangan juga lewat jaringan ini). */
fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/** S1 — Splash (±2 detik): cek koneksi, baca token di Secure Storage, segarkan bila perlu. */
@Composable
fun SplashScreen(container: AppContainer, onDone: (result: BootResult, online: Boolean) -> Unit) {
    val context = LocalContext.current
    val checkingNet = stringResource(R.string.splash_status_checking_net)
    val checkingSession = stringResource(R.string.splash_status_checking_session)
    val offlineSession = stringResource(R.string.splash_status_offline_session)
    var status by remember { mutableStateOf(checkingNet) }

    LaunchedEffect(Unit) {
        val started = SystemClock.elapsedRealtime()
        val online = isOnline(context)
        status = if (online) checkingSession else offlineSession
        val result = container.auth.bootstrap(online)
        val remaining = SPLASH_MIN_MS - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0) delay(remaining)
        onDone(result, online)
    }

    val heroBrush = Brush.linearGradient(
        colors = listOf(ScrenaTheme.colors.heroGradientStart, ScrenaTheme.colors.heroGradientEnd)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 360.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(ScrenaTheme.spacing.xxl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(heroBrush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MedicalServices,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(ScrenaTheme.iconSize.hero),
                )
            }
            Spacer(Modifier.height(ScrenaTheme.spacing.lg))
            Text(
                text = stringResource(R.string.app_name),
                style = ScrenaTheme.textScale.largeTitle,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
            Text(
                text = stringResource(R.string.splash_subtitle),
                style = ScrenaTheme.textScale.footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(44.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(ScrenaTheme.spacing.sm))
            Text(
                text = status,
                style = ScrenaTheme.textScale.caption1,
                color = ScrenaTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private data class SlideSpec(
    val icon: ImageVector,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

private val SLIDES = listOf(
    SlideSpec(Icons.Outlined.MedicalServices, R.string.onboarding_slide1_title, R.string.onboarding_slide1_body),
    SlideSpec(Icons.Outlined.VerifiedUser, R.string.onboarding_slide2_title, R.string.onboarding_slide2_body),
    SlideSpec(Icons.Outlined.Lock, R.string.onboarding_slide3_title, R.string.onboarding_slide3_body),
)

/**
 * Onboarding 3 slide bergaya editorial Sky Medical Blue (terinspirasi Chivo Ref 6 & 9):
 * kanvas biru langit cerah, tipografi editorial lega rata kiri, dan tombol kapsul Obsidian Ink.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val last = pager.currentPage == SLIDES.lastIndex
    val pageCd = stringResource(R.string.onboarding_cd_page, pager.currentPage + 1, SLIDES.size)

    val skyBrush = Brush.verticalGradient(
        colors = listOf(
            ScrenaTheme.colors.heroGradientStart,
            ScrenaTheme.colors.heroGradientEnd,
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(skyBrush)
            .padding(
                horizontal = ScrenaTheme.spacing.xl,
                vertical = ScrenaTheme.spacing.lg,
            ),
    ) {
        // Baris atas: indikator halaman kiri + tombol Lewati kapsul transparan kanan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = pageCd },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SLIDES.indices.forEach { i ->
                    val active = i == pager.currentPage
                    val width by animateDpAsState(
                        targetValue = if (active) 28.dp else 8.dp,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "dot_w_$i",
                    )
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.36f)),
                    )
                }
            }
            if (!last) {
                Surface(
                    onClick = onFinish,
                    shape = RoundedCornerShape(ScrenaTheme.radius.pill),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.32f)),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = ScrenaTheme.textScale.caption1,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            } else {
                Spacer(Modifier.height(34.dp))
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val slide = SLIDES[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = ScrenaTheme.spacing.xl),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                    Text(
                        text = stringResource(slide.titleRes),
                        style = ScrenaTheme.textScale.largeTitle,
                        color = Color.White,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(slide.bodyRes),
                        style = ScrenaTheme.textScale.callout,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = ScrenaTheme.spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(126.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                }
            }
        }

        ScrenaObsidianButton(
            text = stringResource(if (last) R.string.onboarding_cta_start else R.string.onboarding_cta_next),
            trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
            onClick = {
                if (last) onFinish()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
        )
    }
}

/** Disclaimer awal: wajib dicentang sebelum ke halaman masuk/daftar. */
@Composable
fun InitialDisclaimerScreen(container: AppContainer, onAccept: () -> Unit) {
    var agreed by remember { mutableStateOf(false) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        disclaimer = runCatching { container.knowledgeBase.current().disclaimer?.replace("Healio", "Screna") }.getOrNull()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 240.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ScrenaTheme.spacing.xl,
                    vertical = ScrenaTheme.spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
        ) {
            Spacer(Modifier.height(ScrenaTheme.spacing.md))
            Text(
                text = stringResource(R.string.initial_disclaimer_title),
                style = ScrenaTheme.textScale.largeTitle,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            ScrenaCard {
                Text(
                    text = disclaimer ?: FALLBACK_DISCLAIMER,
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScrenaBanner(
                title = stringResource(R.string.label_emergency_question),
                message = stringResource(R.string.msg_emergency_short),
                tone = ScrenaBannerTone.DANGER,
            )
            ScrenaCard(contentPadding = ScrenaTheme.spacing.sm) {
                ScrenaCheckRow(
                    checked = agreed,
                    onCheckedChange = { agreed = it },
                    title = stringResource(R.string.initial_disclaimer_check_title),
                    subtitle = stringResource(R.string.initial_disclaimer_check_desc),
                )
            }
            Spacer(Modifier.height(ScrenaTheme.spacing.xs))
            ScrenaObsidianButton(
                text = stringResource(R.string.action_continue),
                enabled = agreed,
                onClick = onAccept,
            )
        }
    }
}
