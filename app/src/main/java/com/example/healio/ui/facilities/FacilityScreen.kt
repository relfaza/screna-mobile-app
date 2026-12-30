package com.example.healio.ui.facilities

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.healio.data.location.IndonesiaCityCatalog
import com.example.healio.data.location.IndonesianCity
import com.example.healio.ui.components.ScrenaBottomSheet
import com.example.healio.ui.components.ScrenaIosSegmentedControl
import com.example.healio.ui.components.ScrenaSegmentOption
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.R
import com.example.healio.data.location.LocationSource
import com.example.healio.data.location.OsmMapPreviewData
import com.example.healio.data.location.OsmMapTileLoader
import com.example.healio.data.location.ResolvedLocation
import com.example.healio.domain.location.OsmTileMath
import com.example.healio.ui.common.FacilityMapsHelper
import com.example.healio.ui.common.FacilitySearchType
import com.example.healio.ui.components.LocalBottomDockClearance
import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.ScrenaBanner
import com.example.healio.ui.components.ScrenaBannerTone
import com.example.healio.ui.components.ScrenaCard
import com.example.healio.ui.components.ScrenaFilterChip
import com.example.healio.ui.components.ScrenaInfoSubTile
import com.example.healio.ui.components.ScrenaObsidianButton
import com.example.healio.ui.components.ScrenaPillBadge
import com.example.healio.ui.components.ScrenaSecondaryButton
import com.example.healio.ui.components.ScrenaSkyBackdrop
import com.example.healio.ui.components.ScrenaTertiaryButton
import com.example.healio.ui.components.ScrenaTextField
import com.example.healio.ui.components.ScrenaTintedCard
import com.example.healio.ui.theme.ScrenaTheme

/**
 * Tab ke-5 — Lokasi & Fasilitas Kesehatan Terdekat (K14):
 * 1. Tentukan lokasi saat ini di perangkat (GPS atau ketik kecamatan/kota / chip cepat) — 100% lokal (UU PDP).
 * 2. Tampilkan pratinjau peta jalan OpenStreetMap + detail alamat/koordinat + kontrol zoom.
 * 3. Pilih kategori faskes (IGD, Puskesmas, Klinik, RS, Apotek) lalu arahkan langsung ke Google Maps
 *    dengan koordinat presisi untuk navigasi, jarak, dan jam buka real-time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacilityScreen(
    vm: FacilityViewModel,
    mapTileLoader: OsmMapTileLoader,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showChangeLocationForm by rememberSaveable { mutableStateOf(false) }

    // Tutup form ganti lokasi otomatis ketika lokasi baru berhasil ditemukan
    LaunchedEffect(state.resolvedLocation) {
        if (state.resolvedLocation != null) {
            showChangeLocationForm = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            vm.onEvent(FacilityEvent.LocateByGps)
        } else {
            vm.onEvent(FacilityEvent.PermissionDenied)
        }
    }

    fun requestGpsLocation() {
        keyboard?.hide()
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
    }

    val loc = state.resolvedLocation
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockClearance = LocalBottomDockClearance.current

    Box(modifier = Modifier.fillMaxSize()) {
        ScrenaSkyBackdrop(height = 240.dp)
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = ScrenaTheme.spacing.screenHorizontal,
                end = ScrenaTheme.spacing.screenHorizontal,
                top = topInset + 22.dp,
                bottom = ScrenaTheme.spacing.lg + dockClearance + bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.md),
            modifier = Modifier.fillMaxSize(),
        ) {
        // Header + Jaminan privasi lokasi on-device (UU PDP)
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
                Text(
                    text = stringResource(R.string.facilities_title),
                    style = ScrenaTheme.textScale.largeTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.xs),
                    )
                    Text(
                        text = stringResource(R.string.facilities_privacy_subtitle),
                        style = ScrenaTheme.textScale.footnote,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Banner konteks triase saat diarahkan dari hasil skrining S6 (T2 / T3)
        if (state.triageHint != null) {
            item(key = "triage_hint") {
                val hintMsg = if (state.triageHint == "T2") {
                    stringResource(R.string.facilities_triage_hint_t2)
                } else {
                    stringResource(R.string.facilities_triage_hint_t3)
                }
                ScrenaBanner(
                    title = stringResource(R.string.facilities_triage_hint_title),
                    message = hintMsg,
                    tone = ScrenaBannerTone.INFO,
                    actionLabel = stringResource(R.string.cd_close),
                    onAction = { vm.onEvent(FacilityEvent.SetTriageHint(null)) },
                )
            }
        }

        // Banner error lokasi (izin ditolak / GPS mati / kota tidak ditemukan)
        if (state.error != null) {
            item(key = "error") {
                ScrenaBanner(
                    message = state.error!!,
                    tone = ScrenaBannerTone.WARNING,
                    actionLabel = stringResource(R.string.cd_close),
                    onAction = { vm.onEvent(FacilityEvent.ClearError) },
                )
            }
        }

        // Langkah 1: Panel tentukan lokasi (tampil awal saat lokasi belum ditentukan atau saat user klik "Ganti Lokasi")
        item(key = "location_picker") {
            AnimatedVisibility(visible = loc == null || showChangeLocationForm) {
                LocationSetupCard(
                    manualQuery = state.manualQuery,
                    isLocating = state.isLocating,
                    hasExistingLocation = loc != null,
                    onLocateGps = ::requestGpsLocation,
                    onQueryChange = { vm.onEvent(FacilityEvent.ManualQueryChanged(it)) },
                    onSubmitManual = {
                        keyboard?.hide()
                        vm.onEvent(FacilityEvent.SubmitManualSearch)
                    },
                    onSelectQuickCity = { city ->
                        keyboard?.hide()
                        vm.onEvent(FacilityEvent.SelectQuickCity(city))
                    },
                    onCancelChange = { showChangeLocationForm = false },
                )
            }
        }

        // Langkah 2: Pratinjau Peta Visual OpenStreetMap + Kartu Detail Lokasi (muncul setelah lokasi ditentukan)
        if (loc != null) {
            item(key = "map_and_detail") {
                Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm)) {
                    OsmMapPreviewCard(
                        location = loc,
                        zoom = state.zoom,
                        isLocating = state.isLocating,
                        mapTileLoader = mapTileLoader,
                        onZoomIn = { vm.onEvent(FacilityEvent.ZoomIn) },
                        onZoomOut = { vm.onEvent(FacilityEvent.ZoomOut) },
                        onRefreshGps = ::requestGpsLocation,
                    )
                    ResolvedLocationDetailCard(
                        location = loc,
                        isChanging = showChangeLocationForm,
                        onToggleChange = { showChangeLocationForm = !showChangeLocationForm },
                    )
                }
            }
        }

        // Langkah 3: Daftar pilihan fasilitas kesehatan (adaptif terhadap triase T2/T3)
        item(key = "facilities_section_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(top = ScrenaTheme.spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.facilities_list_title),
                    style = ScrenaTheme.textScale.title3,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(
                        if (loc != null) R.string.facilities_list_sub_ready
                        else R.string.facilities_list_sub_no_loc
                    ),
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(state.orderedFacilities, key = { it.name }) { type ->
            FacilityOptionCard(
                type = type,
                recommended = state.isRecommended(type),
                hasPreciseLocation = loc != null,
                onClick = {
                    FacilityMapsHelper.openNearby(
                        context = context,
                        type = type,
                        lat = loc?.latitude,
                        lng = loc?.longitude,
                        areaLabel = loc?.areaName,
                    )
                },
            )
        }

        // Catatan keselamatan non-obat untuk Apotek
        item(key = "non_drug_note") {
            ScrenaBanner(
                message = stringResource(R.string.maps_pharmacy_safe_note),
                tone = ScrenaBannerTone.INFO,
            )
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun LocationSetupCard(
    manualQuery: String,
    isLocating: Boolean,
    hasExistingLocation: Boolean,
    onLocateGps: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitManual: () -> Unit,
    onSelectQuickCity: (String) -> Unit,
    onCancelChange: () -> Unit,
) {
    var showAllCitiesSheet by rememberSaveable { mutableStateOf(false) }
    ScrenaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ScrenaTheme.colors.cyanTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.facilities_step1_title),
                        style = ScrenaTheme.textScale.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.facilities_step1_sub),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (hasExistingLocation) {
                ScrenaTertiaryButton(
                    text = stringResource(R.string.cd_close),
                    onClick = onCancelChange,
                )
            }
        }

        ScrenaObsidianButton(
            text = stringResource(
                if (isLocating) R.string.facilities_locating_gps else R.string.facilities_btn_use_gps
            ),
            loading = isLocating,
            leadingIcon = Icons.Outlined.MyLocation,
            onClick = onLocateGps,
        )

        Spacer(Modifier.height(ScrenaTheme.spacing.xxs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
            verticalAlignment = Alignment.Bottom,
        ) {
            ScrenaTextField(
                value = manualQuery,
                onValueChange = onQueryChange,
                label = stringResource(R.string.facilities_manual_label),
                placeholder = stringResource(R.string.facilities_manual_placeholder),
                leadingIcon = Icons.Outlined.Search,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitManual() }),
                modifier = Modifier.weight(1f),
            )
            ScrenaSecondaryButton(
                text = stringResource(R.string.facilities_manual_search_btn),
                enabled = manualQuery.trim().length >= 2 && !isLocating,
                fullWidth = false,
                height = 54.dp,
                onClick = onSubmitManual,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs)) {
            Text(
                text = stringResource(R.string.facilities_quick_cities_label),
                style = ScrenaTheme.textScale.caption1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FacilityViewModel.QUICK_CITY_CHIPS.forEach { city ->
                    ScrenaFilterChip(
                        label = city,
                        selected = manualQuery.equals(city, ignoreCase = true),
                        onClick = { onSelectQuickCity(city) },
                    )
                }
            }
            ScrenaSecondaryButton(
                text = "Pilih dari Semua Kota Indonesia",
                pill = true,
                leadingIcon = Icons.Outlined.Public,
                onClick = { showAllCitiesSheet = true },
            )
        }
    }

    if (showAllCitiesSheet) {
        IndonesiaCityPickerSheet(
            selectedCityName = manualQuery,
            onSelectCity = { city ->
                showAllCitiesSheet = false
                onSelectQuickCity(city.name)
            },
            onDismiss = { showAllCitiesSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IndonesiaCityPickerSheet(
    selectedCityName: String,
    onSelectCity: (IndonesianCity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortModeIdx by rememberSaveable { mutableStateOf(0) } // 0=A-Z, 1=Provinsi, 2=Pulau
    var selectedRegion by rememberSaveable { mutableStateOf("Semua") }

    val filteredCities = remember(searchQuery, sortModeIdx, selectedRegion) {
        val q = searchQuery.trim().lowercase()
        val base = IndonesiaCityCatalog.ALL_CITIES.filter { city ->
            val matchRegion = selectedRegion == "Semua" || city.island == selectedRegion
            val matchQuery = q.isEmpty() ||
                city.name.lowercase().contains(q) ||
                city.province.lowercase().contains(q) ||
                city.island.lowercase().contains(q)
            matchRegion && matchQuery
        }
        when (sortModeIdx) {
            1 -> base.sortedWith(compareBy({ it.province }, { it.name }))
            2 -> base.sortedWith(compareBy({ it.island }, { it.province }, { it.name }))
            else -> base.sortedBy { it.name }
        }
    }

    ScrenaBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pilih Kota di Indonesia",
                    style = ScrenaTheme.textScale.title3,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${IndonesiaCityCatalog.ALL_CITIES.size} kota dari 38 provinsi tersedia offline",
                    style = ScrenaTheme.textScale.caption1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScrenaTertiaryButton(text = stringResource(R.string.cd_close), onClick = onDismiss)
        }

        ScrenaTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = "Cari kota atau provinsi",
            placeholder = "Misal: Makassar, Bali, Medan...",
            leadingIcon = Icons.Outlined.Search,
        )

        ScrenaIosSegmentedControl(
            options = listOf(
                ScrenaSegmentOption(label = "A - Z"),
                ScrenaSegmentOption(label = "Provinsi"),
                ScrenaSegmentOption(label = "Pulau"),
            ),
            selectedIndex = sortModeIdx,
            onSelect = { sortModeIdx = it },
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(IndonesiaCityCatalog.REGIONS, key = { it }) { region ->
                ScrenaFilterChip(
                    label = region,
                    selected = selectedRegion == region,
                    onClick = { selectedRegion = region },
                )
            }
        }

        if (filteredCities.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Kota tidak ditemukan untuk \"$searchQuery\".",
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                itemsIndexed(filteredCities, key = { _, it -> "${it.name}-${it.province}" }) { idx, city ->
                    val isSelected = selectedCityName.equals(city.name, ignoreCase = true)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelectCity(city) }
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = city.name,
                                    style = ScrenaTheme.textScale.subheadline,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${city.province} - ${city.island}",
                                    style = ScrenaTheme.textScale.caption1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (idx < filteredCities.lastIndex) {
                            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmMapPreviewCard(
    location: ResolvedLocation,
    zoom: Int,
    isLocating: Boolean,
    mapTileLoader: OsmMapTileLoader,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRefreshGps: () -> Unit,
) {
    var preview by remember { mutableStateOf<OsmMapPreviewData?>(null) }
    var loadingTiles by remember { mutableStateOf(true) }

    LaunchedEffect(location.latitude, location.longitude, zoom) {
        loadingTiles = true
        preview = mapTileLoader.loadPreview(location.latitude, location.longitude, zoom)
        loadingTiles = false
    }

    val pinPrimary = MaterialTheme.colorScheme.primary
    val pinGlow = ScrenaTheme.colors.accentGlow

    Surface(
        shape = RoundedCornerShape(ScrenaTheme.radius.heroCard),
        color = ScrenaTheme.colors.surfaceTinted,
        shadowElevation = if (ScrenaTheme.colors.isDark) 0.dp else ScrenaTheme.elevation.subtle,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.55f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val data = preview
            if (data != null) {
                Image(
                    bitmap = data.bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.facilities_cd_map_preview, location.areaName),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Pin lokasi Cyan dengan halo lembut tepat pada koordinat pengguna
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * data.pinFracX
                    val cy = size.height * data.pinFracY
                    drawCircle(color = pinPrimary.copy(alpha = 0.22f), radius = 28.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = pinGlow.copy(alpha = 0.35f), radius = 16.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = 10.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = pinPrimary, radius = 7.dp.toPx(), center = Offset(cx, cy))
                }
            } else {
                // Fallback offline elegan: grid koordinat + radar Cyan
                OfflineCoordinatePreview(
                    areaName = location.areaName,
                    isLoading = loadingTiles,
                    pinPrimary = pinPrimary,
                )
            }

            // Indikator loading tile tipis di tengah saat sedang mengunduh
            if (loadingTiles && data != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
            }

            // Tombol cepat perbarui GPS di kiri atas
            Surface(
                onClick = onRefreshGps,
                enabled = !isLocating,
                shape = RoundedCornerShape(ScrenaTheme.radius.pill),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(ScrenaTheme.spacing.sm),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.facilities_cd_refresh_gps),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.facilities_map_refresh_gps),
                        style = ScrenaTheme.textScale.caption1,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Kontrol zoom + / - di kanan atas (target sentuh ramah jari)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(ScrenaTheme.spacing.sm),
            ) {
                IconButton(
                    onClick = onZoomIn,
                    enabled = zoom < OsmTileMath.MAX_ZOOM,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.facilities_cd_zoom_in),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onZoomOut,
                    enabled = zoom > OsmTileMath.MIN_ZOOM,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.facilities_cd_zoom_out),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Atribusi resmi OpenStreetMap (wajib patuh lisensi ODbL OSM)
            Surface(
                shape = RoundedCornerShape(ScrenaTheme.radius.xs),
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(ScrenaTheme.spacing.xs),
            ) {
                Text(
                    text = if (data != null) {
                        stringResource(R.string.facilities_osm_attribution)
                    } else {
                        stringResource(R.string.facilities_map_offline_badge)
                    },
                    style = ScrenaTheme.textScale.caption2,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun OfflineCoordinatePreview(
    areaName: String,
    isLoading: Boolean,
    pinPrimary: Color,
) {
    val gridColor = pinPrimary.copy(alpha = 0.14f)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = pinPrimary.copy(alpha = 0.14f), radius = 64.dp.toPx(), center = center)
            drawCircle(color = pinPrimary.copy(alpha = 0.24f), radius = 38.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(color = Color.White, radius = 11.dp.toPx(), center = center)
            drawCircle(color = pinPrimary, radius = 8.dp.toPx(), center = center)
        }
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = 2.5.dp,
                color = pinPrimary,
                modifier = Modifier.size(26.dp),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp, start = 16.dp, end = 16.dp),
            ) {
                Text(
                    text = stringResource(R.string.facilities_map_offline_hint, areaName),
                    style = ScrenaTheme.textScale.caption1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ResolvedLocationDetailCard(
    location: ResolvedLocation,
    isChanging: Boolean,
    onToggleChange: () -> Unit,
) {
    val sourceLabel = when (location.source) {
        LocationSource.GPS -> stringResource(R.string.facilities_source_gps)
        LocationSource.MANUAL -> stringResource(R.string.facilities_source_manual)
    }

    ScrenaCard(contentPadding = ScrenaTheme.spacing.md) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScrenaPillBadge(
                text = sourceLabel,
                tone = if (location.source == LocationSource.GPS) ScrenaBadgeTone.SUCCESS else ScrenaBadgeTone.CYAN,
            )
            ScrenaTertiaryButton(
                text = stringResource(
                    if (isChanging) R.string.cd_close else R.string.facilities_change_location_btn
                ),
                leadingIcon = Icons.Outlined.EditLocationAlt,
                onClick = onToggleChange,
            )
        }
        Text(
            text = location.displayAddress,
            style = ScrenaTheme.textScale.headline,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            ScrenaInfoSubTile(
                icon = Icons.Outlined.LocationOn,
                label = stringResource(R.string.facilities_subtile_area),
                value = location.areaName,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ScrenaInfoSubTile(
                icon = Icons.Outlined.Public,
                label = stringResource(R.string.facilities_subtile_coords),
                value = OsmTileMath.formatCoordinates(location.latitude, location.longitude),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun FacilityOptionCard(
    type: FacilitySearchType,
    recommended: Boolean,
    hasPreciseLocation: Boolean,
    onClick: () -> Unit,
) {
    val isEmergency = type == FacilitySearchType.ER
    val (title, subtitle, icon) = facilityDisplaySpec(type)

    val cardContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isEmergency -> ScrenaTheme.colors.dangerSolid
                            recommended -> MaterialTheme.colorScheme.primary
                            else -> ScrenaTheme.colors.cyanTint
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isEmergency || recommended) Color.White else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScrenaTheme.iconSize.md),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = ScrenaTheme.textScale.headline,
                        color = if (isEmergency) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (recommended) {
                        ScrenaPillBadge(
                            text = stringResource(R.string.facilities_badge_recommended),
                            tone = ScrenaBadgeTone.CYAN,
                        )
                    } else if (hasPreciseLocation) {
                        ScrenaPillBadge(
                            text = "Terdekat",
                            tone = if (isEmergency) ScrenaBadgeTone.DANGER else ScrenaBadgeTone.NEUTRAL,
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.footnote,
                    color = if (isEmergency) ScrenaTheme.colors.dangerFg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = if (isEmergency) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(
                            if (hasPreciseLocation) R.string.facilities_open_maps_precise
                            else R.string.facilities_open_maps_general
                        ),
                        style = ScrenaTheme.textScale.caption1,
                        color = if (isEmergency) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(ScrenaTheme.radius.pill),
                color = if (isEmergency) ScrenaTheme.colors.dangerSolid else ScrenaTheme.colors.skyTint,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Rute",
                        style = ScrenaTheme.textScale.caption2,
                        color = if (isEmergency) Color.White else MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = if (isEmergency) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }

    when {
        isEmergency -> ScrenaCard(
            onClick = onClick,
            containerColor = ScrenaTheme.colors.dangerBg,
            shadowElevation = 0.dp,
            contentPadding = ScrenaTheme.spacing.md,
        ) { cardContent() }
        recommended -> ScrenaTintedCard(
            onClick = onClick,
            contentPadding = ScrenaTheme.spacing.md,
        ) { cardContent() }
        else -> ScrenaCard(
            onClick = onClick,
            contentPadding = ScrenaTheme.spacing.md,
        ) { cardContent() }
    }
}

@Composable
private fun facilityDisplaySpec(type: FacilitySearchType): Triple<String, String, ImageVector> = when (type) {
    FacilitySearchType.ER -> Triple(
        stringResource(R.string.maps_type_er_title),
        stringResource(R.string.maps_type_er_sub),
        Icons.Outlined.LocalHospital,
    )
    FacilitySearchType.PUSKESMAS -> Triple(
        stringResource(R.string.maps_type_puskesmas_title),
        stringResource(R.string.maps_type_puskesmas_sub),
        Icons.Outlined.MedicalServices,
    )
    FacilitySearchType.CLINIC -> Triple(
        stringResource(R.string.maps_type_clinic_title),
        stringResource(R.string.maps_type_clinic_sub),
        Icons.Outlined.Medication,
    )
    FacilitySearchType.HOSPITAL -> Triple(
        stringResource(R.string.maps_type_hospital_title),
        stringResource(R.string.maps_type_hospital_sub),
        Icons.Outlined.LocalHospital,
    )
    FacilitySearchType.PHARMACY -> Triple(
        stringResource(R.string.maps_type_pharmacy_title),
        stringResource(R.string.maps_type_pharmacy_sub),
        Icons.Outlined.LocalPharmacy,
    )
}
