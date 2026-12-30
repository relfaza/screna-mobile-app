package com.example.screna.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.screna.R
import com.example.screna.data.observability.AppLogger
import com.example.screna.ui.components.ScrenaBanner
import com.example.screna.ui.components.ScrenaBannerTone
import com.example.screna.ui.components.ScrenaBottomSheet
import com.example.screna.ui.components.ScrenaGroupedSection
import com.example.screna.ui.components.ScrenaListRow
import com.example.screna.ui.components.ScrenaTertiaryButton
import com.example.screna.ui.theme.ScrenaTheme
import java.net.URLEncoder
import java.util.Locale

/**
 * Jenis fasilitas kesehatan yang dapat dicari di aplikasi peta perangkat (0 API key, 0 pelacakan GPS ke server).
 */
enum class FacilitySearchType(val searchQuery: String) {
    ER("IGD rumah sakit terdekat"),
    PUSKESMAS("puskesmas terdekat"),
    CLINIC("klinik dokter terdekat"),
    HOSPITAL("rumah sakit terdekat"),
    PHARMACY("apotek terdekat"),
}

/**
 * Helper terpusat pencarian fasilitas kesehatan terdekat via Deep-Link Peta Native:
 * 1) Coba Google Maps app (`com.google.android.apps.maps`) dengan skema `geo:0,0?q=...`.
 * 2) Fallback ke aplikasi peta generik perangkat.
 * 3) Fallback HTTPS Google Maps di browser agar tidak pernah gagal diam-diam.
 */
object FacilityMapsHelper {
    private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    /** Membangun URI `geo:` presisi dengan koordinat GPS atau nama area (pure JVM, mudah diuji unit test). */
    fun buildGeoUriString(
        type: FacilitySearchType,
        lat: Double? = null,
        lng: Double? = null,
        areaLabel: String? = null,
    ): String {
        val hasCoords = lat != null && lng != null
        val anchor = if (hasCoords) {
            String.format(Locale.US, "%.6f,%.6f", lat, lng)
        } else {
            "0,0"
        }
        val rawQuery = if (!hasCoords && !areaLabel.isNullOrBlank()) {
            "${type.searchQuery} di ${areaLabel.trim()}"
        } else {
            type.searchQuery
        }
        val encoded = URLEncoder.encode(rawQuery, Charsets.UTF_8.name())
        return "geo:$anchor?q=$encoded"
    }

    /** Membangun URL fallback HTTPS Google Maps bila perangkat tidak memasang aplikasi peta. */
    fun buildWebMapsUrl(
        type: FacilitySearchType,
        lat: Double? = null,
        lng: Double? = null,
        areaLabel: String? = null,
    ): String {
        val rawQuery = when {
            !areaLabel.isNullOrBlank() -> "${type.searchQuery} ${areaLabel.trim()}"
            lat != null && lng != null -> String.format(Locale.US, "%s %.5f,%.5f", type.searchQuery, lat, lng)
            else -> type.searchQuery
        }
        val encoded = URLEncoder.encode(rawQuery, Charsets.UTF_8.name())
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun openNearby(
        context: Context,
        type: FacilitySearchType,
        lat: Double? = null,
        lng: Double? = null,
        areaLabel: String? = null,
    ): Boolean {
        val geoUri = Uri.parse(buildGeoUriString(type, lat, lng, areaLabel))
        val googleMapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(googleMapsIntent) }.isSuccess) return true

        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(genericGeoIntent) }.isSuccess) return true

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildWebMapsUrl(type, lat, lng, areaLabel))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(webIntent) }
            .onFailure { AppLogger.current.w("FacilityMaps", "Tidak dapat membuka peta untuk ${type.name}", it) }
            .isSuccess
    }
}

/**
 * Bottom sheet pemilih fasilitas kesehatan terdekat yang adaptif sesuai konteks triase (T2 / T3 / Beranda).
 * Apotek hanya ditampilkan pada konteks non-darurat dengan keterangan aman (Oralit / termometer / konsultasi apoteker).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyFacilitySheet(
    title: String,
    subtitle: String,
    facilities: List<FacilitySearchType>,
    onSelect: (FacilitySearchType) -> Unit,
    onDismiss: () -> Unit,
    showNonDrugNote: Boolean = false,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ScrenaBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(ScrenaTheme.iconSize.lg),
            )
            Column(verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xxs)) {
                Text(
                    text = title,
                    style = ScrenaTheme.textScale.title3,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = ScrenaTheme.textScale.footnote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ScrenaGroupedSection {
            facilities.forEachIndexed { idx, type ->
                val (label, desc, icon, destructive) = facilityRowSpec(type)
                ScrenaListRow(
                    leadingIcon = icon,
                    title = label,
                    subtitle = desc,
                    destructive = destructive,
                    showDividerBelow = idx < facilities.lastIndex,
                    onClick = {
                        onDismiss()
                        onSelect(type)
                    },
                )
            }
        }

        if (showNonDrugNote) {
            ScrenaBanner(
                message = stringResource(R.string.maps_pharmacy_safe_note),
                tone = ScrenaBannerTone.INFO,
            )
        }

        Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
        ScrenaTertiaryButton(
            text = stringResource(R.string.cd_close),
            onClick = onDismiss,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private data class FacilityRowSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val destructive: Boolean,
)

@Composable
private fun facilityRowSpec(type: FacilitySearchType): FacilityRowSpec = when (type) {
    FacilitySearchType.ER -> FacilityRowSpec(
        title = stringResource(R.string.maps_type_er_title),
        subtitle = stringResource(R.string.maps_type_er_sub),
        icon = Icons.Outlined.LocalHospital,
        destructive = true,
    )
    FacilitySearchType.PUSKESMAS -> FacilityRowSpec(
        title = stringResource(R.string.maps_type_puskesmas_title),
        subtitle = stringResource(R.string.maps_type_puskesmas_sub),
        icon = Icons.Outlined.MedicalServices,
        destructive = false,
    )
    FacilitySearchType.CLINIC -> FacilityRowSpec(
        title = stringResource(R.string.maps_type_clinic_title),
        subtitle = stringResource(R.string.maps_type_clinic_sub),
        icon = Icons.Outlined.Medication,
        destructive = false,
    )
    FacilitySearchType.HOSPITAL -> FacilityRowSpec(
        title = stringResource(R.string.maps_type_hospital_title),
        subtitle = stringResource(R.string.maps_type_hospital_sub),
        icon = Icons.Outlined.LocalHospital,
        destructive = false,
    )
    FacilitySearchType.PHARMACY -> FacilityRowSpec(
        title = stringResource(R.string.maps_type_pharmacy_title),
        subtitle = stringResource(R.string.maps_type_pharmacy_sub),
        icon = Icons.Outlined.LocalPharmacy,
        destructive = false,
    )
}
