package com.example.screna

import com.example.screna.data.repository.EducationItem
import com.example.screna.domain.education.DigestiveEducationCatalog
import com.example.screna.domain.model.DiseaseInfo
import com.example.screna.domain.model.EducationGuideDef
import com.example.screna.domain.model.GuideSectionDef
import com.example.screna.domain.model.KnowledgeBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EducationSyncTest {

    private fun emptyKb(
        version: Int = 2,
        diseases: List<DiseaseInfo> = emptyList(),
        guides: List<EducationGuideDef>? = null,
    ) = KnowledgeBase(
        version = version,
        updatedAt = "2026-12-30T00:00:00Z",
        status = "PUBLISHED",
        disclaimer = "Bukan diagnosis.",
        contextFacts = emptyList(),
        triageLevels = emptyList(),
        diseases = diseases,
        symptoms = emptyList(),
        rules = emptyList(),
        educationGuides = guides,
    )

    @Test
    fun guidesForUsesServerGuidesAuthoritativelyWhenPresent() {
        val serverGuides = listOf(
            EducationGuideDef(
                code = "GUIDE_RED_FLAGS",
                category = "SAFETY",
                badgeLabel = "Darurat IGD",
                title = "Panduan Tanda Bahaya Versi Dokter",
                shortDescription = "Ringkasan terbaru dari portal dokter.",
                overview = "Pengantar khusus terbaru dari server.",
                readMinutes = 4,
                sections = listOf(
                    GuideSectionDef(
                        heading = "Bagian Utama",
                        points = listOf("Segera ke IGD jika ada perdarahan."),
                    ),
                ),
            ),
        )
        val kb = emptyKb(version = 3, guides = serverGuides)

        val list = DigestiveEducationCatalog.guidesFor(kb)
        assertEquals(1, list.size)
        assertEquals("Panduan Tanda Bahaya Versi Dokter", list.first().title)
        assertEquals("Pengantar khusus terbaru dari server.", list.first().overview)
        assertEquals(3, list.first().kbVersion)
        assertNull(DigestiveEducationCatalog.findGuide("GUIDE_BRISTOL", kb))
    }

    @Test
    fun guidesForFallsBackToAll15BuiltInGuidesWhenKbHasNone() {
        val kb = emptyKb(version = 1, guides = null)
        val list = DigestiveEducationCatalog.guidesFor(kb)
        assertEquals(15, list.size)
        assertTrue(list.any { it.code == "GUIDE_RED_FLAGS" })
        assertTrue(list.any { it.code == "GUIDE_HAND_HYGIENE" })
    }

    @Test
    fun enrichDiseaseRespectsServerEditedListsWithoutMergingRemovedDefaults() {
        val serverDisease = DiseaseInfo(
            code = "P01",
            name = "GERD",
            shortDescription = "Refluks asam lambung.",
            triageRange = "T2-T3",
            relatedSymptoms = listOf("G01"),
            educationDo = listOf("Hanya satu poin pilihan dokter."),
            educationAvoid = emptyList(),
            educationSeeDoctor = listOf("Periksa ke klinik terdekat bila menetap."),
            overview = "Penjelasan GERD terbaru tervalidasi dokter.",
        )
        val item = EducationItem(
            diseaseCode = "P01",
            title = "GERD",
            shortDescription = "Refluks asam lambung.",
            triageRange = "T2-T3",
            doList = listOf("Poin lama"),
            avoidList = listOf("Hindari lama"),
            seeDoctorList = listOf("Dokter lama"),
            kbVersion = 3,
        )
        val enriched = DigestiveEducationCatalog.enrichDisease(item, serverDisease)
        assertEquals(listOf("Hanya satu poin pilihan dokter."), enriched.doList)
        assertEquals(emptyList<String>(), enriched.avoidList)
        assertEquals(listOf("Periksa ke klinik terdekat bila menetap."), enriched.seeDoctorList)
        assertEquals("Penjelasan GERD terbaru tervalidasi dokter.", enriched.overview)
    }
}
