package com.example.healio.ui.start

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.healio.AppContainer
import com.example.healio.R
import com.example.healio.data.BootResult
import com.example.healio.ui.components.ScrenaStatusBarIcons
import com.example.healio.ui.screening.AestheticGlassCheckRow
import com.example.healio.ui.screening.AestheticGlassInfoBanner
import com.example.healio.ui.screening.AestheticGlassSectionCard
import com.example.healio.ui.screening.AestheticStepHeading
import com.example.healio.ui.screening.AestheticWhitePillButton
import com.example.healio.ui.screening.screeningCanvasColor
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

/** S1 - Splash & Loading Sesi bergaya flat biru langit + Apple Liquid Glass dengan logo lambung kustom Screna. */
@Composable
fun SplashScreen(container: AppContainer, onDone: (result: BootResult, online: Boolean) -> Unit) {
    val context = LocalContext.current
    val isDark = ScrenaTheme.colors.isDark
    val canvasBg = screeningCanvasColor(isDark)
    val reducedMotion = rememberReducedMotion()
    val checkingNet = stringResource(R.string.splash_status_checking_net)
    val checkingSession = stringResource(R.string.splash_status_checking_session)
    val offlineSession = stringResource(R.string.splash_status_offline_session)
    var status by remember { mutableStateOf(checkingNet) }

    ScrenaStatusBarIcons(lightIcons = true)

    LaunchedEffect(Unit) {
        val started = SystemClock.elapsedRealtime()
        val online = isOnline(context)
        if (online) {
            status = checkingNet
            container.autoDiscoverLocalServerIfDebug()
        }
        status = if (online) checkingSession else offlineSession
        val result = container.auth.bootstrap(online)
        val remaining = SPLASH_MIN_MS - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0) delay(remaining)
        onDone(result, online)
    }

    val breatheScale = if (reducedMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "splash_breathe")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "splash_ring_scale",
        )
        anim
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Pusat: Medallion Liquid Glass + logo lambung Screna kustom
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Concentric Circle-in-Circle Apple Liquid Glass medallion (margin merata di semua sudut)
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .graphicsLayer {
                            scaleX = breatheScale
                            scaleY = breatheScale
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(104.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.screna_brand_logo),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = ScrenaTheme.textScale.largeTitle.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = ScrenaTheme.textScale.footnote.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    color = Color.White.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bawah: Kapsul loading sesi Apple Liquid Glass
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "splash_status_fade",
                ) { text ->
                    Text(
                        text = text,
                        style = ScrenaTheme.textScale.caption1.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private data class SlideSpec(
    val icon: ImageVector?,
    val useBrandLogo: Boolean,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

private val SLIDES = listOf(
    SlideSpec(null, true, R.string.onboarding_slide1_title, R.string.onboarding_slide1_body),
    SlideSpec(Icons.Outlined.VerifiedUser, false, R.string.onboarding_slide2_title, R.string.onboarding_slide2_body),
    SlideSpec(Icons.Outlined.Lock, false, R.string.onboarding_slide3_title, R.string.onboarding_slide3_body),
)

/**
 * S2 - Onboarding 3 slide flat biru langit + Apple Liquid Glass dengan logo kustom Screna.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val isDark = ScrenaTheme.colors.isDark
    val canvasBg = screeningCanvasColor(isDark)
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val last = pager.currentPage == SLIDES.lastIndex
    val pageCd = stringResource(R.string.onboarding_cd_page, pager.currentPage + 1, SLIDES.size)

    ScrenaStatusBarIcons(lightIcons = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(
                start = ScrenaTheme.spacing.xl,
                end = ScrenaTheme.spacing.xl,
                top = 18.dp,
                bottom = 24.dp,
            ),
    ) {
        // Baris atas: indikator halaman kapsul kiri + tombol Lewati kaca kanan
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
                            .height(7.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.34f)),
                    )
                }
            }
            if (!last) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(0.9.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onFinish,
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip),
                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            } else {
                Spacer(Modifier.height(32.dp))
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val slide = SLIDES[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Medallion visual tengah bergaya Apple Liquid Glass (geometri konsentris per slide)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (slide.useBrandLogo) {
                        // Konsentris Squircle-in-Squircle ala Apple App Icon: outerRadius (38) == innerRadius (24) + inset (14)
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .clip(RoundedCornerShape(38.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(38.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(124.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(R.drawable.screna_brand_logo),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(78.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        // Konsentris Circle-in-Circle untuk slide ikon fitur
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = slide.icon ?: Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(52.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    Text(
                        text = stringResource(slide.titleRes)
                            .replace('\u2014', '-')
                            .replace('\u2013', '-'),
                        style = ScrenaTheme.textScale.largeTitle.copy(
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(slide.bodyRes)
                            .replace('\u2014', '-')
                            .replace('\u2013', '-'),
                        style = ScrenaTheme.textScale.callout.copy(lineHeight = 22.sp),
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        AestheticWhitePillButton(
            text = stringResource(if (last) R.string.onboarding_cta_start else R.string.onboarding_cta_next),
            leadingIcon = if (last) null else Icons.AutoMirrored.Outlined.ArrowForward,
            onClick = {
                if (last) onFinish()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
        )
    }
}

/** S3 - Disclaimer awal selaras penuh dengan Persetujuan Skrining (Apple Liquid Glass di atas biru solid). */
@Composable
fun InitialDisclaimerScreen(container: AppContainer, onAccept: () -> Unit) {
    val isDark = ScrenaTheme.colors.isDark
    val canvasBg = screeningCanvasColor(isDark)
    var agreed by remember { mutableStateOf(false) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        disclaimer = runCatching {
            container.knowledgeBase.current().disclaimer
                ?.replace("Healio", "Screna")
                ?.replace('\u2014', '-')
                ?.replace('\u2013', '-')
        }.getOrNull()
    }

    ScrenaStatusBarIcons(lightIcons = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = ScrenaTheme.spacing.screenHorizontal,
                end = ScrenaTheme.spacing.screenHorizontal,
                top = 24.dp,
                bottom = 32.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Konsentris Squircle-in-Squircle: outerRadius (24) == innerRadius (16) + inset (8)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(24.dp)),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                modifier = Modifier.size(60.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.screna_brand_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        AestheticStepHeading(
            title = stringResource(R.string.initial_disclaimer_title),
            subtitle = "Pahami batas skrining awal sebelum masuk atau membuat akun.",
        )

        AestheticGlassSectionCard(
            title = "Penting Sebelum Menggunakan",
            subtitle = "Ringkasan batas skrining awal Screna",
            icon = Icons.Outlined.Shield,
        ) {
            Text(
                text = (disclaimer ?: FALLBACK_DISCLAIMER)
                    .replace('\u2014', '-')
                    .replace('\u2013', '-'),
                style = ScrenaTheme.textScale.callout.copy(lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.90f),
            )
        }

        AestheticGlassInfoBanner(
            title = stringResource(R.string.label_emergency_question),
            message = stringResource(R.string.msg_emergency_short)
                .replace('\u2014', '-')
                .replace('\u2013', '-'),
            isDanger = true,
        )

        AestheticGlassSectionCard {
            AestheticGlassCheckRow(
                checked = agreed,
                onCheckedChange = { agreed = it },
                title = stringResource(R.string.initial_disclaimer_check_title),
                subtitle = stringResource(R.string.initial_disclaimer_check_desc),
            )
        }

        Spacer(Modifier.height(4.dp))

        AestheticWhitePillButton(
            text = stringResource(R.string.action_continue),
            enabled = agreed,
            onClick = onAccept,
        )
    }
}
