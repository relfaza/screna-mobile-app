package com.example.screna

import com.example.screna.data.repository.EducationItem
import com.example.screna.domain.education.DigestiveEducationCatalog
import com.example.screna.domain.model.EducationGuideDef
import com.example.screna.domain.model.GuideSectionDef
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.ui.common.FacilityMapsHelper
import com.example.screna.ui.common.FacilitySearchType
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DigestiveEducationCatalogTest {
    private val gson = Gson()
    private val kbDir = listOf(File("../../kb"), File("../kb"), File("kb"))
        .first { File(it, "knowledge_base.json").exists() }
    private val kb: KnowledgeBase = gson.fromJson(File(kbDir, "knowledge_base.json").readText(), KnowledgeBase::class.java)

    @Test
    fun allFiveDiseasesAreDeeplyEnrichedWithEvidenceAndMyths() {
        assertEquals(5, kb.diseases.size)
        kb.diseases.forEach { d ->
            val item = EducationItem(
                diseaseCode = d.code,
                title = d.name,
                shortDescription = d.shortDescription.orEmpty(),
                triageRange = d.triageRange.orEmpty(),
                doList = d.educationDo.orEmpty(),
                avoidList = d.educationAvoid.orEmpty(),
                seeDoctorList = d.educationSeeDoctor.orEmpty(),
                kbVersion = kb.version,
            )
            val rich = DigestiveEducationCatalog.enrichDisease(item, d)
            assertTrue("${d.code} wajib punya overview panjang", rich.overview.length > 150)
            assertTrue("${d.code} wajib punya gejala khas", rich.typicalSymptoms.size >= 4)
            assertTrue("${d.code} wajib punya penyebab/pemicu", rich.causesAndTriggers.size >= 3)
            assertTrue("${d.code} wajib punya daftar Lakukan", rich.doList.size >= 4)
            assertTrue("${d.code} wajib punya daftar Hindari", rich.avoidList.size >= 4)
            assertTrue("${d.code} wajib punya tanda IGD", rich.emergencySigns.isNotEmpty())
            assertTrue("${d.code} wajib punya Mitos vs Fakta", rich.mythsVsFacts.size >= 3)
            assertTrue("${d.code} wajib punya referensi pedoman klinis", rich.references.size >= 3)
        }
    }

    @Test
    fun fifteenPracticalGuidesArePresentWithUniqueCodesAndRichSections() {
        val guides = DigestiveEducationCatalog.guidesFor(kb)
        assertEquals(15, guides.size)
        assertEquals(15, guides.map { it.code }.toSet().size)
        guides.forEach { g ->
            assertTrue("${g.code} wajib punya sections", g.sections.size >= 2)
            assertTrue("${g.code} wajib punya referensi", g.references.isNotEmpty())
            assertNotNull(DigestiveEducationCatalog.findGuide(g.code, kb))
        }
    }

    @Test
    fun educationCatalogContainsNoDrugDosageRecommendations() {
        val forbiddenPatterns = listOf(
            Regex("\\b\\d+\\s?mg\\b", RegexOption.IGNORE_CASE),
            Regex("minum\\s+(omeprazol|lansoprazol|ranitidin|loperamid|bisakodil|dulcolax|antalgin)", RegexOption.IGNORE_CASE),
            Regex("konsumsi\\s+(omeprazol|loperamid|antibiotik\\s+dosis)", RegexOption.IGNORE_CASE),
        )
        val allArticles = kb.diseases.map { d ->
            DigestiveEducationCatalog.enrichDisease(
                EducationItem(
                    diseaseCode = d.code,
                    title = d.name,
                    shortDescription = d.shortDescription.orEmpty(),
                    triageRange = d.triageRange.orEmpty(),
                    doList = d.educationDo.orEmpty(),
                    avoidList = d.educationAvoid.orEmpty(),
                    seeDoctorList = d.educationSeeDoctor.orEmpty(),
                    kbVersion = kb.version,
                ),
                d,
            )
        } + DigestiveEducationCatalog.guidesFor(kb)

        allArticles.forEach { article ->
            val blob = buildString {
                appendLine(article.overview)
                article.doList.forEach(::appendLine)
                article.avoidList.forEach(::appendLine)
                article.seeDoctorList.forEach(::appendLine)
                article.sections.forEach { s ->
                    appendLine(s.summary.orEmpty())
                    s.points.forEach(::appendLine)
                }
                article.mythsVsFacts.forEach { appendLine(it.fact) }
            }
            for (pattern in forbiddenPatterns) {
                assertFalse(
                    "Artikel ${article.code} tidak boleh merekomendasikan obat/dosis (cocok: ${pattern.pattern})",
                    pattern.containsMatchIn(blob),
                )
            }
        }
    }

    @Test
    fun kbV2CustomGuidesOverrideAndExtendDefaults() {
        val customGuide = EducationGuideDef(
            code = "EDU01",
            category = "DISEASE",
            badgeLabel = "Baru dari Pakar",
            title = "Panduan Khusus Puasa untuk Penderita GERD",
            shortDescription = "Tips aman berpuasa dari Ahli Pakar.",
            readMinutes = 3,
            sections = listOf(GuideSectionDef("Saat Sahur", points = listOf("Jangan langsung tidur setelah sahur."))),
        )
        val kbV2 = kb.copy(version = 2, educationGuides = listOf(customGuide))
        val guides = DigestiveEducationCatalog.guidesFor(kbV2)
        assertEquals(16, guides.size)
        assertEquals("EDU01", guides.first().code)
        assertEquals(com.example.screna.domain.education.EducationCategory.DISEASE, guides.first().category)
        assertEquals(2, guides.first().kbVersion)
    }

    @Test
    fun facilityMapsHelperBuildsValidEncodedGeoAndHttpsFallbackUrls() {
        FacilitySearchType.entries.forEach { type ->
            val geo = FacilityMapsHelper.buildGeoUriString(type)
            val web = FacilityMapsHelper.buildWebMapsUrl(type)
            assertTrue("URI geo harus diawali geo:0,0?q=", geo.startsWith("geo:0,0?q="))
            assertTrue("Fallback web harus HTTPS Google Maps", web.startsWith("https://www.google.com/maps/search/?api=1&query="))
            assertFalse("URI tidak boleh mengandung spasi mentah", geo.contains(' '))
            assertFalse("URL fallback tidak boleh mengandung spasi mentah", web.contains(' '))
        }
        assertTrue(FacilityMapsHelper.buildGeoUriString(FacilitySearchType.ER).contains("IGD"))
        assertTrue(FacilityMapsHelper.buildGeoUriString(FacilitySearchType.PUSKESMAS).contains("puskesmas"))
        assertTrue(FacilityMapsHelper.buildGeoUriString(FacilitySearchType.PHARMACY).contains("apotek"))
    }
}
