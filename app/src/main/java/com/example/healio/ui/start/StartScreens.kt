package com.example.healio.ui.start

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.healio.ui.components.ScrenaPrimaryButton
import com.example.healio.ui.components.ScrenaTertiaryButton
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

    Column(
        modifier = Modifier.fillMaxSize().padding(ScrenaTheme.spacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(26.dp))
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

/** Onboarding 3 slide — hanya saat aplikasi pertama kali dibuka. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val last = pager.currentPage == SLIDES.lastIndex
    val pageCd = stringResource(R.string.onboarding_cd_page, pager.currentPage + 1, SLIDES.size)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = ScrenaTheme.spacing.xl,
                vertical = ScrenaTheme.spacing.lg,
            ),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!last) {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.onboarding_skip),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onFinish,
                )
            } else {
                Spacer(Modifier.height(ScrenaTheme.spacing.minTouchTarget))
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val slide = SLIDES[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.cyanTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp),
                    )
                }
                Spacer(Modifier.height(ScrenaTheme.spacing.xxl))
                Text(
                    text = stringResource(slide.titleRes),
                    style = ScrenaTheme.textScale.title1,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(ScrenaTheme.spacing.sm))
                Text(
                    text = stringResource(slide.bodyRes),
                    style = ScrenaTheme.textScale.callout,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ScrenaTheme.spacing.lg)
                .semantics { contentDescription = pageCd },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SLIDES.indices.forEach { i ->
                val active = i == pager.currentPage
                val width by animateDpAsState(
                    targetValue = if (active) 24.dp else 8.dp,
                    animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                    label = "dot_w_$i",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primary else ScrenaTheme.colors.hairline),
                )
            }
        }

        ScrenaPrimaryButton(
            text = stringResource(if (last) R.string.onboarding_cta_start else R.string.onboarding_cta_next),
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
        ScrenaPrimaryButton(
            text = stringResource(R.string.action_continue),
            enabled = agreed,
            onClick = onAccept,
        )
    }
}
