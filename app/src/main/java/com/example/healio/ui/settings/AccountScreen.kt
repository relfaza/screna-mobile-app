package com.example.healio.ui.settings

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.AppContainer
import com.example.healio.BuildConfig
import com.example.healio.R
import com.example.healio.data.AuthState
import com.example.healio.data.ProfilePhotoStorage
import com.example.healio.data.SyncResult
import com.example.healio.data.ThemeMode
import com.example.healio.domain.isVulnerableByAge
import com.example.healio.ui.components.LocalBottomDockClearance
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaBottomSheet
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaDestructiveButton
import com.example.healio.ui.components.ScrenaDialog
import com.example.healio.ui.components.ScrenaGroupedSection
import com.example.healio.ui.components.ScrenaIosSegmentedControl
import com.example.healio.ui.components.ScrenaListRow
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaScrollStatusBlurCap
import com.example.healio.ui.components.ScrenaSegmentOption
import com.example.healio.ui.components.ScrenaStatusBarIcons
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.history.formatIso
import com.example.healio.ui.history.formatTime
import com.example.healio.ui.screening.screeningCanvasColor
import com.example.healio.ui.theme.ScrenaTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PROFILE_DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

/**
 * Tab Profil Pasien standar industri bergaya Apple Health Medical ID + Liquid Glass.
 * Tanpa kode teknis dokumen, tanpa UI berbagi ke dokter, dan pengaturan developer hanya tampil di build debug.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    container: AppContainer,
    vm: ProfileViewModel,
    onOpenEditProfile: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenEmergencyContact: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenActiveShares: () -> Unit,
    onOpenPolicy: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
) {
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val user = (auth as? AuthState.SignedIn)?.session?.user ?: return
    val s = settings ?: return
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isDark = ScrenaTheme.colors.isDark
    val heroBg = screeningCanvasColor(isDark)
    val density = LocalDensity.current
    val statusBarPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
    var heroHeightPx by remember { mutableIntStateOf(0) }

    var syncingGuide by remember { mutableStateOf(false) }
    var guideStatusMsg by remember { mutableStateOf<String?>(null) }
    var showDevServer by rememberSaveable { mutableStateOf(false) }
    var showPhotoSheet by rememberSaveable { mutableStateOf(false) }
    var profileBitmap by remember(user.id) { mutableStateOf<Bitmap?>(null) }
    var kbVersion by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(user.id) {
        kbVersion = container.knowledgeBase.current().version
        profileBitmap = ProfilePhotoStorage.loadBitmap(context, user.id)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ProfilePhotoStorage.saveFromUri(context, user.id, uri)
                if (saved != null) profileBitmap = saved
            }
        }
    }
    val launchPhotoPicker: () -> Unit = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val parsedBirthDate = remember(user.tanggalLahir) {
        user.tanggalLahir?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val ageYears = remember(parsedBirthDate, user.tahunLahir) {
        when {
            parsedBirthDate != null -> Period.between(parsedBirthDate, LocalDate.now()).years.takeIf { it in 0..125 }
            user.tahunLahir != null && user.tahunLahir > 1900 -> (LocalDate.now().year - user.tahunLahir).takeIf { it in 0..125 }
            else -> null
        }
    }
    val notFilled = stringResource(R.string.profile_not_filled)
    val genderText = when (user.jenisKelamin) {
        "L" -> stringResource(R.string.screening_subject_gender_m)
        "P" -> stringResource(R.string.screening_subject_gender_f)
        else -> null
    }
    val ageGenderValue = when {
        ageYears != null && genderText != null -> "$ageYears thn, $genderText"
        ageYears != null -> "$ageYears tahun"
        genderText != null -> genderText
        parsedBirthDate != null -> parsedBirthDate.format(PROFILE_DATE_FMT)
        else -> notFilled
    }
    val isVulnerable = user.kelompokRentanManual || isVulnerableByAge(user.tahunLahir)

    // Persentase kelengkapan Identitas Medis (6 data inti pasien)
    val completenessFilled = listOf(
        user.nama.isNotBlank(),
        !user.noHp.isNullOrBlank(),
        parsedBirthDate != null || user.tahunLahir != null,
        genderText != null,
        !user.riwayatAlergi.isNullOrBlank(),
        !s.emergencyContactPhone.isNullOrBlank(),
    ).count { it }
    val completenessPct = ((completenessFilled / 6f) * 100).toInt()
    val completenessText = if (completenessPct >= 100) {
        "Identitas Medis Lengkap"
    } else {
        "Identitas Medis $completenessPct% Lengkap"
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockClearance = LocalBottomDockClearance.current

    val scrollState = rememberScrollState()
    val isOverSheet = heroHeightPx > 0 && scrollState.value >= (heroHeightPx - statusBarPx - 8).coerceAtLeast(1)
    val profileBackdropLayer = rememberGraphicsLayer()
    var profileOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    ScrenaStatusBarIcons(lightIcons = !isOverSheet || isDark)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> profileOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    profileBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(profileBackdropLayer)
                },
        ) {
        // Latar biru flat di belakang area atas agar overscroll tetap mulus
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(heroBg),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            // 1. Hero Identitas Pasien Flat Solid Biru Apple + Elemen Liquid Glass
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBg)
                    .onSizeChanged { size -> heroHeightPx = size.height },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            start = ScrenaTheme.spacing.screenHorizontal,
                            end = ScrenaTheme.spacing.screenHorizontal,
                            top = 14.dp,
                            bottom = 24.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Profil",
                            style = ScrenaTheme.textScale.title1.copy(
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.semantics { heading() },
                        )
                        Surface(
                            onClick = onOpenEditProfile,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Edit",
                                    style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Avatar Liquid Glass dengan dukungan tambah / ganti foto profil lokal
                        ProfileLiquidGlassAvatar(
                            name = user.nama,
                            bitmap = profileBitmap,
                            size = 74.dp,
                            onSkyHero = true,
                            showCameraBadge = true,
                            onClick = {
                                if (profileBitmap != null) showPhotoSheet = true
                                else launchPhotoPicker()
                            },
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = user.nama,
                                style = ScrenaTheme.textScale.title2.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = user.email,
                                style = ScrenaTheme.textScale.footnote,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (completenessPct >= 100) Icons.Rounded.CheckCircle else Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = completenessText,
                                        style = ScrenaTheme.textScale.caption2.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Seamless Curved Content Sheet (strip biru 40dp hanya di belakang sudut atas, 0 garis batas!)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(heroBg),
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = ScrenaTheme.spacing.screenHorizontal,
                                end = ScrenaTheme.spacing.screenHorizontal,
                                top = 10.dp,
                                bottom = 24.dp + dockClearance + bottomInset,
                            ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        // Grabber ala iOS Sheet
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ScrenaTheme.colors.hairline),
                        )

                        // A. Kartu Identitas Medis ala Apple Health
                        ScrenaCard(contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ScrenaTheme.colors.dangerBg),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MedicalInformation,
                                            contentDescription = null,
                                            tint = ScrenaTheme.colors.dangerFg,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Identitas Medis",
                                            style = ScrenaTheme.textScale.headline.copy(fontSize = 15.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Dipakai otomatis saat skrining & PDF",
                                            style = ScrenaTheme.textScale.caption2,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = ScrenaTheme.colors.skyTint,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onOpenEditProfile,
                                        ),
                                ) {
                                    Text(
                                        text = "Ubah",
                                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            // Grid 2x2 Informasi Inti Pasien (tinggi simetris)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MedicalIdTile(
                                        icon = Icons.Outlined.Cake,
                                        label = "Usia & Gender",
                                        value = ageGenderValue,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                    MedicalIdTile(
                                        icon = Icons.Outlined.Phone,
                                        label = "Nomor Telepon",
                                        value = user.noHp?.takeIf { it.isNotBlank() } ?: notFilled,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MedicalIdTile(
                                        icon = Icons.Outlined.HealthAndSafety,
                                        label = "Status Kesehatan",
                                        value = if (isVulnerable) "Kelompok Rentan" else "Standar",
                                        accent = isVulnerable,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                    MedicalIdTile(
                                        icon = Icons.Outlined.WarningAmber,
                                        label = "Riwayat Alergi",
                                        value = user.riwayatAlergi?.takeIf { it.isNotBlank() } ?: "Tidak ada catatan",
                                        accent = !user.riwayatAlergi.isNullOrBlank(),
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 0.7.dp, color = ScrenaTheme.colors.hairline)

                            // Baris Kontak Darurat Keluarga (ICE) dengan panggilan cepat 1 ketuk
                            val emergencyPhone = s.emergencyContactPhone?.takeIf { it.isNotBlank() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        role = Role.Button,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onOpenEmergencyContact,
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(ScrenaTheme.colors.skyTint),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContactPhone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Kontak Darurat Keluarga",
                                        style = ScrenaTheme.textScale.caption1.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (emergencyPhone != null) {
                                            "${s.emergencyContactName ?: "Keluarga"} - $emergencyPhone"
                                        } else {
                                            "Belum diatur, ketuk untuk menambahkan"
                                        },
                                        style = ScrenaTheme.textScale.caption2,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (emergencyPhone != null) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$emergencyPhone")))
                                            }
                                        },
                                        shape = CircleShape,
                                        color = ScrenaTheme.colors.dangerBg,
                                        border = BorderStroke(0.8.dp, ScrenaTheme.colors.dangerSolid.copy(alpha = 0.25f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Call,
                                                contentDescription = "Hubungi kontak darurat",
                                                tint = ScrenaTheme.colors.dangerFg,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "Hubungi",
                                                style = ScrenaTheme.textScale.caption2.copy(fontWeight = FontWeight.SemiBold),
                                                color = ScrenaTheme.colors.dangerFg,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // B. Strip Ringkasan Status 3 Kolom (tinggi simetris)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ProfileStatTile(
                                icon = if (state.pendingSyncCount > 0) Icons.Outlined.CloudUpload else Icons.Outlined.CloudDone,
                                label = "Sinkronisasi",
                                value = if (state.pendingSyncCount > 0) "${state.pendingSyncCount} Tertunda" else "Tersinkron",
                                isWarning = state.pendingSyncCount > 0,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            ProfileStatTile(
                                icon = Icons.Outlined.Notifications,
                                label = "Pengingat",
                                value = if (user.pengingatAktif) "Aktif" else "Nonaktif",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            ProfileStatTile(
                                icon = Icons.Outlined.Shield,
                                label = "Panduan",
                                value = "Siap Offline",
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }

                        // C. Pengaturan Aplikasi (iOS Grouped Inset List)
                        ScrenaGroupedSection(title = stringResource(R.string.profile_sec_app)) {
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.Notifications,
                                title = stringResource(R.string.profile_menu_notif_title),
                                subtitle = stringResource(R.string.profile_menu_notif_sub),
                                showDividerBelow = true,
                                onClick = onOpenNotificationSettings,
                            )
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.Lock,
                                title = stringResource(R.string.profile_menu_password_title),
                                subtitle = stringResource(R.string.profile_menu_password_sub),
                                showDividerBelow = true,
                                onClick = onOpenChangePassword,
                            )
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.ContactPhone,
                                title = stringResource(R.string.profile_menu_emergency_title),
                                subtitle = s.emergencyContactPhone?.takeIf { it.isNotBlank() }?.let {
                                    "${s.emergencyContactName ?: stringResource(R.string.s5_family_default)} - $it"
                                } ?: stringResource(R.string.profile_menu_emergency_unset),
                                showDividerBelow = true,
                                onClick = onOpenEmergencyContact,
                            )
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = ScrenaTheme.spacing.md,
                                    vertical = ScrenaTheme.spacing.sm,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ScrenaTheme.colors.skyTint),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DarkMode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = stringResource(R.string.profile_menu_theme_title),
                                            style = ScrenaTheme.textScale.subheadline.copy(fontWeight = FontWeight.Medium),
                                        )
                                        Text(
                                            text = stringResource(R.string.profile_menu_theme_sub),
                                            style = ScrenaTheme.textScale.caption1,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                ScrenaIosSegmentedControl(
                                    options = ThemeMode.entries.map { mode ->
                                        ScrenaSegmentOption(label = mode.label)
                                    },
                                    selectedIndex = ThemeMode.entries.indexOf(s.themeMode).coerceAtLeast(0),
                                    onSelect = { idx ->
                                        scope.launch { container.settings.setThemeMode(ThemeMode.entries[idx]) }
                                    },
                                )
                            }
                        }

                        // D. Privasi, Data & Panduan Klinis
                        ScrenaGroupedSection(title = stringResource(R.string.profile_sec_privacy)) {
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.Description,
                                title = stringResource(R.string.profile_menu_policy_title),
                                subtitle = stringResource(
                                    R.string.profile_consent_time,
                                    user.disclaimerWaktu?.let { formatIso(it) }
                                        ?: stringResource(R.string.profile_consent_in_account),
                                ),
                                showDividerBelow = true,
                                onClick = onOpenPolicy,
                            )
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.Sync,
                                title = "Panduan Klinis Offline",
                                subtitle = when {
                                    syncingGuide -> "Memeriksa pembaruan panduan..."
                                    guideStatusMsg != null -> guideStatusMsg!!
                                    s.lastSyncAt != null -> "Diperbarui ${formatTime(s.lastSyncAt)}"
                                    else -> "Siap dipakai tanpa koneksi internet"
                                },
                                trailing = {
                                    ScrenaPillBadge(
                                        text = if (syncingGuide) "Cek..." else "Perbarui",
                                        tone = ScrenaBadgeTone.CYAN,
                                    )
                                },
                                showDividerBelow = true,
                                onClick = {
                                    if (!syncingGuide) {
                                        syncingGuide = true
                                        guideStatusMsg = null
                                        scope.launch {
                                            val result = container.syncKnowledgeBase(force = true)
                                            when (result) {
                                                is SyncResult.Updated -> {
                                                    kbVersion = container.knowledgeBase.current().version
                                                    guideStatusMsg = "Panduan berhasil diperbarui"
                                                }
                                                is SyncResult.UpToDate -> {
                                                    guideStatusMsg = "Panduan sudah paling mutakhir"
                                                }
                                                else -> {
                                                    guideStatusMsg = "Belum dapat terhubung ke server"
                                                }
                                            }
                                            syncingGuide = false
                                        }
                                    }
                                },
                            )
                            ScrenaListRow(
                                leadingIcon = Icons.Outlined.DeleteForever,
                                title = stringResource(R.string.profile_menu_delete_title),
                                subtitle = stringResource(R.string.profile_menu_delete_sub),
                                destructive = true,
                                onClick = onOpenDeleteAccount,
                            )
                        }

                        // E. Pengaturan Pengembang (hanya muncul di build debug dan tertutup secara default)
                        if (BuildConfig.DEBUG) {
                            ScrenaCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(
                                            role = Role.Button,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { showDevServer = !showDevServer }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeveloperMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pengaturan Server Pengembang",
                                            style = ScrenaTheme.textScale.footnote.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Mode debug saja (tidak tampil di rilis publik)",
                                            style = ScrenaTheme.textScale.caption2,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showDevServer) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                AnimatedVisibility(visible = showDevServer) {
                                    Box(modifier = Modifier.padding(top = 10.dp)) {
                                        ServerConnectionPanel(
                                            container = container,
                                            onSyncedKbVersion = { kbVersion = it },
                                        )
                                    }
                                }
                            }
                        }

                        if (state.pendingSyncCount > 0) {
                            ScrenaBanner(
                                message = stringResource(R.string.profile_pending_sync_warn, state.pendingSyncCount),
                                tone = ScrenaBannerTone.WARNING,
                            )
                        }

                        ScrenaDestructiveButton(
                            text = stringResource(if (state.busy) R.string.history_detail_processing else R.string.profile_logout_btn),
                            solid = false,
                            loading = state.busy,
                            leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                            onClick = { vm.onEvent(ProfileEvent.RequestLogout) },
                        )

                        Text(
                            text = "Screna - Skrining Awal Gangguan Pencernaan" +
                                (if (BuildConfig.DEBUG && kbVersion != null) " (panduan rilis $kbVersion)" else ""),
                            style = ScrenaTheme.textScale.caption2,
                            color = ScrenaTheme.colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        )
                    }
                }
            }
        }
        }

        ScrenaScrollStatusBlurCap(
            backdropLayer = profileBackdropLayer,
            backdropOriginInRoot = profileOriginInRoot,
            tintColor = Color.Unspecified,
            isScrolled = isOverSheet,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (showPhotoSheet) {
        ScrenaBottomSheet(onDismissRequest = { showPhotoSheet = false }) {
            Text(
                text = "Foto Profil",
                style = ScrenaTheme.textScale.title3,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.PhotoCamera,
                title = "Ganti Foto Profil",
                subtitle = "Pilih foto dari galeri perangkat Anda",
                showDividerBelow = true,
                onClick = {
                    showPhotoSheet = false
                    launchPhotoPicker()
                },
            )
            ScrenaListRow(
                leadingIcon = Icons.Outlined.DeleteOutline,
                title = "Hapus Foto Profil",
                subtitle = "Kembali menampilkan inisial nama",
                destructive = true,
                onClick = {
                    showPhotoSheet = false
                    scope.launch {
                        if (ProfilePhotoStorage.deletePhoto(context, user.id)) {
                            profileBitmap = null
                        }
                    }
                },
            )
        }
    }

    // Dialog Logout - Cek Pending Sync
    when (state.logoutDialog) {
        LogoutDialogMode.NONE -> Unit
        LogoutDialogMode.PENDING_SYNC_WARNING -> {
            AlertDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(stringResource(R.string.profile_logout_pending_title), style = ScrenaTheme.textScale.title3) },
                text = {
                    Text(
                        text = stringResource(R.string.profile_logout_pending_body, state.pendingSyncCount),
                        style = ScrenaTheme.textScale.callout,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    ScrenaTertiaryButton(
                        text = stringResource(R.string.profile_logout_sync_btn),
                        onClick = { vm.onEvent(ProfileEvent.SyncAndLogout) },
                    )
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
                        ScrenaTertiaryButton(
                            text = stringResource(R.string.action_cancel),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                        )
                        ScrenaTertiaryButton(
                            text = stringResource(R.string.profile_logout_force_btn),
                            contentColor = ScrenaTheme.colors.dangerFg,
                            onClick = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) },
                        )
                    }
                },
            )
        }
        LogoutDialogMode.STANDARD_CONFIRM -> {
            ScrenaDialog(
                onDismissRequest = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                title = stringResource(R.string.profile_logout_confirm_title),
                message = stringResource(R.string.profile_logout_confirm_body),
                confirmLabel = stringResource(R.string.auth_consent_signout),
                onConfirm = { vm.onEvent(ProfileEvent.ConfirmLogoutNow) },
                dismissLabel = stringResource(R.string.action_cancel),
                onDismiss = { vm.onEvent(ProfileEvent.DismissLogoutDialog) },
                destructiveConfirm = true,
            )
        }
    }
}

@Composable
private fun MedicalIdTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (accent) ScrenaTheme.colors.skyTint else ScrenaTheme.colors.surfaceSubTile,
        border = BorderStroke(
            width = 0.8.dp,
            color = if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else ScrenaTheme.colors.hairline,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = ScrenaTheme.textScale.caption2.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ScrenaTheme.colors.hairline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isWarning) ScrenaTheme.colors.warnFg else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = value,
                style = ScrenaTheme.textScale.caption1.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (isWarning) ScrenaTheme.colors.warnFg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = ScrenaTheme.textScale.caption2.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable () -> Unit) {
    ScrenaCard {
        Text(
            text = title,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}
