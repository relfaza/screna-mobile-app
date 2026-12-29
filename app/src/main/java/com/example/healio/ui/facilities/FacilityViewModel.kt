package com.example.healio.ui.facilities

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healio.data.location.LocationGateway
import com.example.healio.data.location.ResolvedLocation
import com.example.healio.domain.location.OsmTileMath
import com.example.healio.ui.common.FacilitySearchType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class FacilityUiState(
    val resolvedLocation: ResolvedLocation? = null,
    val manualQuery: String = "",
    val zoom: Int = OsmTileMath.DEFAULT_ZOOM,
    val isLocating: Boolean = false,
    val error: String? = null,
    /** Konteks triase opsional saat dibuka dari S6 ("T2" atau "T3") agar faskes yang tepat disorot di atas. */
    val triageHint: String? = null,
) {
    /** Daftar faskes diurutkan otomatis mengikuti konteks triase (T2 → Puskesmas/Klinik/RS; T3 → Apotek). */
    val orderedFacilities: List<FacilitySearchType>
        get() = when (triageHint) {
            "T2" -> listOf(
                FacilitySearchType.PUSKESMAS,
                FacilitySearchType.CLINIC,
                FacilitySearchType.HOSPITAL,
                FacilitySearchType.ER,
                FacilitySearchType.PHARMACY,
            )
            "T3" -> listOf(
                FacilitySearchType.PHARMACY,
                FacilitySearchType.PUSKESMAS,
                FacilitySearchType.CLINIC,
                FacilitySearchType.HOSPITAL,
                FacilitySearchType.ER,
            )
            else -> listOf(
                FacilitySearchType.ER,
                FacilitySearchType.PUSKESMAS,
                FacilitySearchType.CLINIC,
                FacilitySearchType.HOSPITAL,
                FacilitySearchType.PHARMACY,
            )
        }

    fun isRecommended(type: FacilitySearchType): Boolean = when (triageHint) {
        "T2" -> type in setOf(FacilitySearchType.PUSKESMAS, FacilitySearchType.CLINIC, FacilitySearchType.HOSPITAL)
        "T3" -> type == FacilitySearchType.PHARMACY
        else -> false
    }
}

sealed interface FacilityEvent {
    data object LocateByGps : FacilityEvent
    data object PermissionDenied : FacilityEvent
    data class ManualQueryChanged(val query: String) : FacilityEvent
    data object SubmitManualSearch : FacilityEvent
    data class SelectQuickCity(val cityName: String) : FacilityEvent
    data object ZoomIn : FacilityEvent
    data object ZoomOut : FacilityEvent
    data class SetTriageHint(val triageCode: String?) : FacilityEvent
    data object ClearLocation : FacilityEvent
    data object ClearError : FacilityEvent
}

/**
 * ViewModel Tab Faskes & Peta Lokasi (K14):
 * - 100% on-device (GPS / Geocoder / preset kota Indonesia), tidak pernah mengirim lokasi ke server (UU PDP).
 * - Adaptif terhadap hasil triase T2 (Puskesmas/Klinik/RS) dan T3 (Apotek untuk Oralit/konsultasi apoteker).
 */
class FacilityViewModel(
    private val locationGateway: LocationGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FacilityUiState())
    val uiState: StateFlow<FacilityUiState> = _uiState.asStateFlow()

    fun onEvent(event: FacilityEvent) {
        when (event) {
            FacilityEvent.LocateByGps -> locateByGps()
            FacilityEvent.PermissionDenied -> _uiState.update {
                it.copy(
                    isLocating = false,
                    error = "Izin lokasi ditolak. Anda tetap bisa mengetik nama kecamatan/kota secara manual di bawah ini.",
                )
            }
            is FacilityEvent.ManualQueryChanged -> _uiState.update {
                it.copy(manualQuery = event.query.take(80), error = null)
            }
            FacilityEvent.SubmitManualSearch -> searchManual(_uiState.value.manualQuery)
            is FacilityEvent.SelectQuickCity -> {
                _uiState.update { it.copy(manualQuery = event.cityName, error = null) }
                searchManual(event.cityName)
            }
            FacilityEvent.ZoomIn -> _uiState.update {
                it.copy(zoom = (it.zoom + 1).coerceAtMost(OsmTileMath.MAX_ZOOM))
            }
            FacilityEvent.ZoomOut -> _uiState.update {
                it.copy(zoom = (it.zoom - 1).coerceAtLeast(OsmTileMath.MIN_ZOOM))
            }
            is FacilityEvent.SetTriageHint -> _uiState.update {
                it.copy(triageHint = event.triageCode?.takeIf { c -> c == "T2" || c == "T3" })
            }
            FacilityEvent.ClearLocation -> _uiState.update {
                it.copy(resolvedLocation = null, error = null)
            }
            FacilityEvent.ClearError -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun locateByGps() {
        if (_uiState.value.isLocating) return
        _uiState.update { it.copy(isLocating = true, error = null) }
        viewModelScope.launch {
            val result = locationGateway.fetchCurrentGpsLocation()
            result.fold(
                onSuccess = { loc ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            resolvedLocation = loc,
                            error = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            error = err.message ?: "Gagal menentukan lokasi perangkat saat ini.",
                        )
                    }
                },
            )
        }
    }

    private fun searchManual(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.length < 2) {
            _uiState.update { it.copy(error = "Ketik minimal 2 huruf nama kecamatan atau kota Anda.") }
            return
        }
        if (_uiState.value.isLocating) return
        _uiState.update { it.copy(isLocating = true, error = null) }
        viewModelScope.launch {
            val result = locationGateway.searchAddress(clean)
            result.fold(
                onSuccess = { loc ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            resolvedLocation = loc,
                            error = null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            error = err.message ?: "Lokasi tidak ditemukan.",
                        )
                    }
                },
            )
        }
    }

    companion object {
        val QUICK_CITY_CHIPS = listOf("Jakarta", "Bandung", "Yogyakarta", "Surabaya", "Semarang", "Medan")
    }
}
