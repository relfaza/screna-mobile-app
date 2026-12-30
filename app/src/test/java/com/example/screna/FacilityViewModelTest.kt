package com.example.screna

import com.example.screna.data.location.FakeLocationGateway
import com.example.screna.data.location.LocationSource
import com.example.screna.data.location.ResolvedLocation
import com.example.screna.domain.location.OsmTileMath
import com.example.screna.ui.common.FacilityMapsHelper
import com.example.screna.ui.common.FacilitySearchType
import com.example.screna.ui.facilities.FacilityEvent
import com.example.screna.ui.facilities.FacilityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FacilityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun osmTileMathComputesValidIndonesianCoordinatesAndClampsBounds() {
        // Yogyakarta (-7.7956, 110.3695) pada zoom 15
        val jogja = OsmTileMath.latLngToTile(-7.7956, 110.3695, 15)
        val n = 1 shl 15
        assertEquals(15, jogja.zoom)
        assertTrue(jogja.tileX in 0 until n)
        assertTrue(jogja.tileY in 0 until n)
        assertTrue(jogja.fracX in 0f..1f)
        assertTrue(jogja.fracY in 0f..1f)
        assertEquals(
            "https://tile.openstreetmap.org/15/${jogja.tileX}/${jogja.tileY}.png",
            OsmTileMath.tileUrl(jogja.zoom, jogja.tileX, jogja.tileY),
        )

        // Wrap antimeridian & clamp Y kutub
        assertEquals(n - 1, OsmTileMath.wrapTileX(-1, 15))
        assertEquals(0, OsmTileMath.wrapTileX(n, 15))
        assertEquals(0, OsmTileMath.clampTileY(-5, 15))
        assertEquals(n - 1, OsmTileMath.clampTileY(n + 10, 15))

        // Zoom clamping Slippy Map (1..19)
        assertEquals(1, OsmTileMath.latLngToTile(-6.2, 106.8, 0).zoom)
        assertEquals(19, OsmTileMath.latLngToTile(-6.2, 106.8, 22).zoom)

        // Format koordinat ramah pengguna
        assertEquals("-7.7956°, 110.3695°", OsmTileMath.formatCoordinates(-7.7956, 110.3695))
        assertEquals("3.5952°, 98.6722°", OsmTileMath.formatCoordinates(3.5952, 98.6722))
    }

    @Test
    fun facilityMapsHelperBuildsPreciseCoordinateAndAreaUris() {
        val withCoords = FacilityMapsHelper.buildGeoUriString(
            type = FacilitySearchType.PUSKESMAS,
            lat = -7.7956,
            lng = 110.3695,
            areaLabel = "Yogyakarta",
        )
        assertTrue(withCoords.startsWith("geo:-7.795600,110.369500?q="))
        assertTrue(withCoords.contains("puskesmas"))

        val withAreaOnly = FacilityMapsHelper.buildGeoUriString(
            type = FacilitySearchType.PHARMACY,
            areaLabel = "Sleman",
        )
        assertTrue(withAreaOnly.startsWith("geo:0,0?q="))
        assertTrue(withAreaOnly.contains("Sleman"))

        val webWithArea = FacilityMapsHelper.buildWebMapsUrl(
            type = FacilitySearchType.CLINIC,
            lat = -7.7956,
            lng = 110.3695,
            areaLabel = "Yogyakarta",
        )
        assertTrue(webWithArea.startsWith("https://www.google.com/maps/search/?api=1&query="))
        assertTrue(webWithArea.contains("Yogyakarta"))
    }

    @Test
    fun gpsSuccessResolvesLocationAndClearsError() = runTest(testDispatcher) {
        val fakeLocation = ResolvedLocation(
            latitude = -7.7956,
            longitude = 110.3695,
            displayAddress = "Gondokusuman, Kota Yogyakarta",
            areaName = "Yogyakarta",
            source = LocationSource.GPS,
        )
        val vm = FacilityViewModel(FakeLocationGateway(nextGpsResult = Result.success(fakeLocation)))

        vm.onEvent(FacilityEvent.LocateByGps)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLocating)
        assertNull(state.error)
        assertEquals(fakeLocation, state.resolvedLocation)
    }

    @Test
    fun gpsFailureAndPermissionDeniedSurfaceFriendlyErrors() = runTest(testDispatcher) {
        val vm = FacilityViewModel(
            FakeLocationGateway(nextGpsResult = Result.failure(IllegalStateException("GPS nonaktif")))
        )

        vm.onEvent(FacilityEvent.LocateByGps)
        advanceUntilIdle()
        assertEquals("GPS nonaktif", vm.uiState.value.error)
        assertNull(vm.uiState.value.resolvedLocation)

        vm.onEvent(FacilityEvent.PermissionDenied)
        assertTrue(vm.uiState.value.error!!.contains("Izin lokasi ditolak"))

        vm.onEvent(FacilityEvent.ClearError)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun manualSearchValidatesInputAndSupportsQuickCityChips() = runTest(testDispatcher) {
        val jogja = ResolvedLocation(-7.7956, 110.3695, "Yogyakarta, DI Yogyakarta", "Yogyakarta", LocationSource.MANUAL)
        val gateway = FakeLocationGateway(nextSearchResult = Result.success(jogja))
        val vm = FacilityViewModel(gateway)

        // Input terlalu pendek ditolak tanpa memanggil gateway
        vm.onEvent(FacilityEvent.ManualQueryChanged("a"))
        vm.onEvent(FacilityEvent.SubmitManualSearch)
        assertNotNull(vm.uiState.value.error)
        assertNull(vm.uiState.value.resolvedLocation)
        assertEquals(0, gateway.searchCalls)

        // Chip kota cepat mengisi query dan langsung menyelesaikan lokasi
        vm.onEvent(FacilityEvent.SelectQuickCity("Yogyakarta"))
        advanceUntilIdle()
        assertEquals("Yogyakarta", vm.uiState.value.manualQuery)
        assertEquals("Yogyakarta", gateway.lastQuery)
        assertEquals(1, gateway.searchCalls)
        assertEquals(jogja, vm.uiState.value.resolvedLocation)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun zoomControlsClampWithinOsmBounds() = runTest(testDispatcher) {
        val vm = FacilityViewModel(FakeLocationGateway())

        repeat(10) { vm.onEvent(FacilityEvent.ZoomIn) }
        assertEquals(OsmTileMath.MAX_ZOOM, vm.uiState.value.zoom)

        repeat(10) { vm.onEvent(FacilityEvent.ZoomOut) }
        assertEquals(OsmTileMath.MIN_ZOOM, vm.uiState.value.zoom)
    }

    @Test
    fun triageHintAdaptsFacilityOrderAndRecommendationsSafely() = runTest(testDispatcher) {
        val vm = FacilityViewModel(FakeLocationGateway())

        // T2: Konsultasi Dokter → Puskesmas/Klinik/RS di atas
        vm.onEvent(FacilityEvent.SetTriageHint("T2"))
        val t2State = vm.uiState.value
        assertEquals(
            listOf(
                FacilitySearchType.PUSKESMAS,
                FacilitySearchType.CLINIC,
                FacilitySearchType.HOSPITAL,
                FacilitySearchType.ER,
                FacilitySearchType.PHARMACY,
            ),
            t2State.orderedFacilities,
        )
        assertTrue(t2State.isRecommended(FacilitySearchType.PUSKESMAS))
        assertTrue(t2State.isRecommended(FacilitySearchType.CLINIC))
        assertTrue(t2State.isRecommended(FacilitySearchType.HOSPITAL))
        assertFalse(t2State.isRecommended(FacilitySearchType.PHARMACY))

        // T3: Rawat Mandiri → Apotek di urutan teratas (Oralit/termometer/konsultasi apoteker)
        vm.onEvent(FacilityEvent.SetTriageHint("T3"))
        val t3State = vm.uiState.value
        assertEquals(FacilitySearchType.PHARMACY, t3State.orderedFacilities.first())
        assertTrue(t3State.isRecommended(FacilitySearchType.PHARMACY))
        assertFalse(t3State.isRecommended(FacilitySearchType.ER))

        // T1 tidak boleh masuk triageHint tab Faskes (S5 langsung 1-klik Google Maps IGD)
        vm.onEvent(FacilityEvent.SetTriageHint("T1"))
        assertNull(vm.uiState.value.triageHint)
        assertEquals(FacilitySearchType.ER, vm.uiState.value.orderedFacilities.first())
    }
}
