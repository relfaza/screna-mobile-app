package com.example.healio

import com.example.healio.ui.components.ScrenaBadgeTone
import com.example.healio.ui.components.triageFullLabel
import com.example.healio.ui.components.triageLabel
import com.example.healio.ui.components.triageRangeBadgeTone
import com.example.healio.ui.components.triageRangeLabel
import com.example.healio.ui.history.TriageFilter
import org.junit.Assert.assertEquals
import org.junit.Test

class TriageLabelsTest {

    @Test
    fun triageLabelMapsCodesToLaypersonIndonesian() {
        assertEquals("IGD", triageLabel("T1"))
        assertEquals("Konsultasi Dokter", triageLabel("T2"))
        assertEquals("Rawat Mandiri", triageLabel("T3"))
        assertEquals("IGD", triageLabel(" t1 "))
        assertEquals("LAINNYA", triageLabel("LAINNYA"))
    }

    @Test
    fun triageFullLabelFormatsWithoutRedundancy() {
        assertEquals("IGD — Gawat Darurat", triageFullLabel("T1", "Gawat Darurat"))
        assertEquals("Konsultasi Dokter", triageFullLabel("T2", "Perlu Konsultasi Dokter"))
        assertEquals("Rawat Mandiri & Pemantauan", triageFullLabel("T3", "Perawatan Mandiri & Pemantauan"))
        assertEquals("Khusus", triageFullLabel("X", "Khusus"))
    }

    @Test
    fun triageRangeLabelMapsKbRangesAndFallback() {
        assertEquals("Rawat Mandiri – Dokter", triageRangeLabel("T3 sampai T2"))
        assertEquals("Rawat Mandiri – IGD", triageRangeLabel("T3 sampai T1"))
        assertEquals("Segera IGD", triageRangeLabel("Selalu T1"))
        assertEquals("Dokter – IGD", triageRangeLabel("T2 sampai T1"))
        assertEquals("P01", triageRangeLabel("", fallback = "P01"))
        assertEquals("Rawat Mandiri atau IGD", triageRangeLabel("T3 atau T1"))
    }

    @Test
    fun triageRangeBadgeToneHighlightsEmergencyOnly() {
        assertEquals(ScrenaBadgeTone.DANGER, triageRangeBadgeTone("Selalu T1"))
        assertEquals(ScrenaBadgeTone.DANGER, triageRangeBadgeTone("T1"))
        assertEquals(ScrenaBadgeTone.CYAN, triageRangeBadgeTone("T3 sampai T2"))
        assertEquals(ScrenaBadgeTone.CYAN, triageRangeBadgeTone("T3 sampai T1"))
    }

    @Test
    fun historyTriageFiltersPreserveInternalCodesWithLaypersonLabels() {
        assertEquals("T1", TriageFilter.T1.code)
        assertEquals("IGD", TriageFilter.T1.label)
        assertEquals("T2", TriageFilter.T2.code)
        assertEquals("Konsultasi Dokter", TriageFilter.T2.label)
        assertEquals("T3", TriageFilter.T3.code)
        assertEquals("Rawat Mandiri", TriageFilter.T3.label)
    }
}
