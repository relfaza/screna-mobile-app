package com.example.healio.ui.result

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.healio.data.observability.AppLogger
import com.example.healio.data.remote.SessionDetailDto
import com.example.healio.domain.complaintLabel
import com.example.healio.domain.engine.HybridScreeningResult
import com.example.healio.domain.engine.ScreeningPathwayCatalog
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.ui.components.triageFullLabel
import com.example.healio.ui.components.triageLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Generator Ringkasan Cepat PDF 100% offline memakai [PdfDocument] native Android + [FileProvider] (T13).
 * Berkas disimpan di cache internal aplikasi (cacheDir/pdfs) tanpa membutuhkan izin penyimpanan eksternal.
 */
object ScreeningPdfExporter {
    private const val PAGE_WIDTH = 595   // A4 portrait @ 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val MAX_LINE_CHARS = 76

    /** Menghapus seluruh berkas PDF cache lokal saat sesi berakhir (SEC-04 / UU PDP). */
    fun clearCachedPdfs(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "pdfs")
            if (dir.exists()) dir.listFiles()?.forEach { it.delete() }
        }.onFailure { AppLogger.current.w("PdfExporter", "Gagal membersihkan cache PDF", it) }
    }

    /** PERF-01: generasi PDF berjalan di Dispatchers.IO, lalu membuka Intent di Dispatchers.Main. */
    suspend fun exportAndShare(context: Context, result: HybridScreeningResult): Boolean = runCatching {
        val pdfFile = withContext(Dispatchers.IO) { generatePdfFile(context, result) }
        withContext(Dispatchers.Main) {
            openOrSharePdf(context, pdfFile, "Ringkasan Skrining Screna (${triageLabel(result.triageCode)})")
        }
        true
    }.onFailure {
        AppLogger.current.e("PdfExporter", "Gagal mengekspor PDF skrining", it)
    }.getOrDefault(false)

    /** Ekspor PDF 100% lokal dari detail riwayat (S7) atau fallback offline saat berbagi (S8). */
    suspend fun exportSessionDetail(context: Context, detail: SessionDetailDto, kb: KnowledgeBase?): Boolean = runCatching {
        val pdfFile = withContext(Dispatchers.IO) { generateDetailPdfFile(context, detail, kb) }
        withContext(Dispatchers.Main) {
            openOrSharePdf(context, pdfFile, "Ringkasan Riwayat Screna (${triageLabel(detail.summary.triageCode)})")
        }
        true
    }.onFailure {
        AppLogger.current.e("PdfExporter", "Gagal mengekspor PDF riwayat", it)
    }.getOrDefault(false)

    private fun openOrSharePdf(context: Context, pdfFile: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val opened = runCatching { context.startActivity(viewIntent) }.isSuccess
        if (!opened) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Buka atau bagikan ringkasan PDF"))
        }
    }

    private fun generatePdfFile(context: Context, result: HybridScreeningResult): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        // Bersihkan berkas PDF lama di cache agar tidak menumpuk.
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val file = File(dir, "screna_ringkasan_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
            color = Color.parseColor("#0891B2")
        }
        val sectionPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13f
            color = Color.parseColor("#1F2933")
        }
        val bodyPaint = Paint().apply {
            textSize = 11f
            color = Color.parseColor("#1F2933")
        }
        val dangerPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            color = Color.parseColor("#C62828")
        }
        val mutedPaint = Paint().apply {
            textSize = 9.5f
            color = Color.parseColor("#616E7C")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 15f) {
            for (line in wrapText(text, MAX_LINE_CHARS)) {
                ensureSpace(lineHeight)
                canvas.drawText(line, MARGIN, y, paint)
                y += lineHeight
            }
        }

        val timestamp = ZonedDateTime.now()
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm z", Locale.forLanguageTag("id-ID")))

        canvas.drawText("SCRENA — Ringkasan Skrining Awal", MARGIN, y, titlePaint)
        y += 20f
        drawWrapped("Dicetak: $timestamp · Basis Pengetahuan v${result.kbVersion}", mutedPaint, 14f)
        drawWrapped(
            "Subjek: ${result.subject.label}" +
                (result.subject.ageYears?.let { " · Usia $it tahun" } ?: "") +
                (result.subject.gender?.let { if (it == "L") " · Laki-laki" else " · Perempuan" } ?: ""),
            bodyPaint,
        )
        result.primaryCategory?.let { primary ->
            val extra = result.secondaryCategory?.let { " + ${complaintLabel(it)}" }.orEmpty()
            drawWrapped("Keluhan: ${complaintLabel(primary)}$extra", bodyPaint)
        }
        result.painLocation?.let { loc -> drawWrapped("Lokasi nyeri: $loc", bodyPaint) }
        result.lastMealTime?.let { meal -> drawWrapped("Jam terakhir makan/minum (E09): $meal", bodyPaint) }
        if (!result.allergyNote.isNullOrBlank()) {
            drawWrapped("Riwayat alergi (profil / E11): ${result.allergyNote}", bodyPaint)
        } else if ("E11" in result.triggers) {
            drawWrapped("Riwayat alergi makanan / intoleransi laktosa (E11): Ya", bodyPaint)
        }
        y += 8f

        // Tingkat triase
        drawWrapped("TRIASE: ${triageFullLabel(result.triageCode, result.triage.name)}", if (result.triageCode == "T1") dangerPaint else sectionPaint, 18f)
        drawWrapped("Waktu tindakan: ${result.triage.timeframe}", bodyPaint)
        drawWrapped(result.triage.recommendation, bodyPaint)
        y += 8f

        // Red flag
        if (result.hasRedFlag) {
            drawWrapped("TANDA BAHAYA TERDETEKSI:", dangerPaint, 16f)
            result.triggeredRedFlagSymptoms.forEach { drawWrapped("• [${it.code}] ${it.label}", bodyPaint) }
            y += 6f
        }

        // Faktor pemicu (K10, T37)
        val nonAllergyTriggers = result.triggers.filter { it != "E11" }.sorted()
        if (nonAllergyTriggers.isNotEmpty()) {
            drawWrapped("FAKTOR PEMICU TERCATAT (3 HARI TERAKHIR / ANTIBIOTIK 3 BULAN):", sectionPaint, 16f)
            nonAllergyTriggers.forEach { code ->
                val title = ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title ?: code
                drawWrapped("• [$code] $title", bodyPaint)
            }
            y += 6f
        }

        // Dugaan + CF
        drawWrapped("DUGAAN KONDISI (CERTAINTY FACTOR — BUKAN DIAGNOSIS):", sectionPaint, 16f)
        if (result.suspectedWithCf.isEmpty()) {
            drawWrapped("Tidak mengarah spesifik pada 5 kondisi dalam cakupan Screna.", bodyPaint)
        } else {
            result.suspectedWithCf.forEachIndexed { i, d ->
                drawWrapped("${i + 1}. ${d.name} — keyakinan ${d.cfPercent}%", bodyPaint)
            }
        }
        y += 6f

        // Konteks
        val ctx = result.baseResult.contextSummary
        drawWrapped("FAKTOR KONTEKSTUAL:", sectionPaint, 16f)
        drawWrapped(
            "Durasi: ${ctx.durationDays} hari · Kelompok rentan: ${if (ctx.isVulnerable) "Ya" else "Tidak"} · " +
                "Tanda waspada: ${if (ctx.hasAlarmSigns) "Ya" else "Tidak"} · Risiko NSAID (F04): ${if (result.hasDrugRiskFactor) "Ya" else "Tidak"}",
            bodyPaint,
        )
        y += 6f

        // Jawaban Anda
        drawWrapped("JAWABAN PASIEN:", sectionPaint, 16f)
        result.answerExplanations.forEach { ans ->
            val tag = if (ans.triggeringRules.isNotEmpty()) " [memicu ${ans.triggeringRules.joinToString()}]" else ""
            drawWrapped("• ${ans.code} (${ans.label}): ${ans.rawAnswer}$tag", bodyPaint)
        }
        y += 6f

        // Jejak aturan
        drawWrapped("JEJAK ATURAN INFERENSI:", sectionPaint, 16f)
        result.ruleTraces.forEach { t ->
            val cfTxt = t.cfResult?.let { " (CF ${(it * 100).toInt()}%)" } ?: ""
            drawWrapped("${t.step}. ${t.code} [${t.expression}] → ${t.conclusionLabel}$cfTxt", bodyPaint)
        }
        y += 10f

        drawWrapped(
            "PENTING: Dokumen ini adalah ringkasan skrining awal untuk membantu anamnesis tenaga medis, BUKAN diagnosis pasti, dan tidak berisi rekomendasi obat.",
            mutedPaint,
            13f,
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun generateDetailPdfFile(context: Context, detail: SessionDetailDto, kb: KnowledgeBase?): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val file = File(dir, "screna_riwayat_${detail.summary.id}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
            color = Color.parseColor("#0891B2")
        }
        val sectionPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13f
            color = Color.parseColor("#1F2933")
        }
        val bodyPaint = Paint().apply {
            textSize = 11f
            color = Color.parseColor("#1F2933")
        }
        val dangerPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            color = Color.parseColor("#C62828")
        }
        val mutedPaint = Paint().apply {
            textSize = 9.5f
            color = Color.parseColor("#616E7C")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 15f) {
            for (line in wrapText(text, MAX_LINE_CHARS)) {
                ensureSpace(lineHeight)
                canvas.drawText(line, MARGIN, y, paint)
                y += lineHeight
            }
        }

        val r = detail.result
        canvas.drawText("SCRENA — Ringkasan Riwayat Skrining", MARGIN, y, titlePaint)
        y += 20f
        drawWrapped("ID Sesi: #${detail.summary.id} · Tanggal: ${detail.summary.createdAt} · KB v${detail.summary.kbVersion}", mutedPaint, 14f)
        drawWrapped("Keluhan Utama: ${detail.summary.keluhanUtama}", bodyPaint)
        y += 8f

        drawWrapped("TRIASE: ${triageFullLabel(r.triageCode, r.triage.name)}", if (r.triageCode == "T1") dangerPaint else sectionPaint, 18f)
        drawWrapped("Waktu tindakan: ${r.triage.timeframe}", bodyPaint)
        drawWrapped(r.triage.recommendation, bodyPaint)
        y += 8f

        if (r.hasRedFlag) {
            drawWrapped("TANDA BAHAYA TERDETEKSI:", dangerPaint, 16f)
            r.triggeredRedFlagSymptoms.forEach { drawWrapped("• [${it.code}] ${it.label}", bodyPaint) }
            y += 6f
        }

        drawWrapped("DUGAAN KONDISI (BUKAN DIAGNOSIS):", sectionPaint, 16f)
        if (r.suspectedDiseases.isEmpty()) {
            drawWrapped("Tidak mengarah spesifik pada 5 kondisi dalam cakupan Screna.", bodyPaint)
        } else {
            r.suspectedDiseases.forEachIndexed { i, d ->
                drawWrapped("${i + 1}. ${d.name} (${d.matchPercentage}%)", bodyPaint)
            }
        }
        y += 6f

        val notes = detail.shares.mapNotNull { s ->
            s.doctorNote?.let { note -> (s.doctorName ?: "Ahli Pakar") to note }
        }
        if (notes.isNotEmpty()) {
            drawWrapped("CATATAN TINDAK LANJUT AHLI PAKAR:", sectionPaint, 16f)
            notes.forEach { (docName, note) -> drawWrapped("• $docName: $note", bodyPaint) }
            y += 6f
        }

        if (detail.answers.isNotEmpty()) {
            drawWrapped("JAWABAN SKRINING:", sectionPaint, 16f)
            detail.answers.forEach { ans ->
                drawWrapped("• ${ans.code} (${ans.label}): ${if (ans.answer) "Ya" else "Tidak"}", bodyPaint)
            }
            y += 6f
        }

        drawWrapped("JEJAK ATURAN INFERENSI:", sectionPaint, 16f)
        r.firedRules.forEach { f ->
            val facts = f.matchedFacts.joinToString(", ") { factLabel(it, kb) }
            drawWrapped("${f.step}. ${f.code} [${f.expression}] → ${f.conclusionLabel} ($facts)", bodyPaint)
        }
        y += 10f

        drawWrapped(
            "PENTING: Ringkasan ini adalah alat bantu skrining awal & edukasi, BUKAN diagnosis medis pasti, dan tidak berisi rekomendasi obat.",
            mutedPaint,
            13f,
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val lines = mutableListOf<String>()
        val words = text.split(' ')
        val current = StringBuilder()
        for (word in words) {
            if (current.isNotEmpty() && current.length + 1 + word.length > maxChars) {
                lines.add(current.toString())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
