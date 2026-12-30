package com.example.healio.ui.result

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
 * Generator dokumen resmi "Laporan Skrining Gejala Pencernaan" PDF 100% offline.
 * Menggunakan tata letak formal monokrom hitam murni (#000000) bergaya surat medis resmi,
 * dengan bahasa klinis yang bersih tanpa kode aturan internal dan tanpa rekomendasi obat.
 */
object ScreeningPdfExporter {
    private const val PAGE_WIDTH = 595   // A4 portrait @ 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f
    private const val MARGIN_TOP = 42f
    private const val FOOTER_Y = PAGE_HEIGHT - 44f
    private const val CONTENT_BOTTOM = FOOTER_Y - 18f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_H * 2

    // Palet monokrom formal hitam murni
    private val INK_BLACK = Color.BLACK
    private val BORDER_STRONG = Color.parseColor("#222222")
    private val BORDER_LIGHT = Color.parseColor("#BDBDBD")
    private val CELL_HEADER_BG = Color.parseColor("#EFEFEF")
    private val CELL_STRIPE_BG = Color.parseColor("#FAFAFA")
    private val BOX_TINT_BG = Color.parseColor("#F5F5F5")

    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    /** Menghapus seluruh berkas PDF cache lokal saat sesi berakhir (UU PDP). */
    fun clearCachedPdfs(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "pdfs")
            if (dir.exists()) dir.listFiles()?.forEach { it.delete() }
        }.onFailure { AppLogger.current.w("PdfExporter", "Gagal membersihkan cache PDF", it) }
    }

    /** Generasi PDF laporan gejala berjalan di Dispatchers.IO, lalu membuka viewer/share sheet. */
    suspend fun exportAndShare(context: Context, result: HybridScreeningResult): Boolean = runCatching {
        val pdfFile = withContext(Dispatchers.IO) { generatePdfFile(context, result) }
        withContext(Dispatchers.Main) {
            openOrSharePdf(context, pdfFile, "Laporan Gejala Screna - ${triageLabel(result.triageCode)}")
        }
        true
    }.onFailure {
        AppLogger.current.e("PdfExporter", "Gagal mengekspor PDF laporan gejala", it)
    }.getOrDefault(false)

    /** Ekspor PDF dokumen resmi dari detail riwayat skrining. */
    suspend fun exportSessionDetail(
        context: Context,
        detail: SessionDetailDto,
        @Suppress("UNUSED_PARAMETER") kb: KnowledgeBase?,
    ): Boolean = runCatching {
        val pdfFile = withContext(Dispatchers.IO) { generateDetailPdfFile(context, detail) }
        withContext(Dispatchers.Main) {
            openOrSharePdf(context, pdfFile, "Laporan Gejala Screna - ${triageLabel(detail.summary.triageCode)}")
        }
        true
    }.onFailure {
        AppLogger.current.e("PdfExporter", "Gagal mengekspor PDF riwayat gejala", it)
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
            context.startActivity(Intent.createChooser(shareIntent, "Buka atau kirim laporan gejala PDF"))
        }
    }

    private data class SymptomRow(val label: String, val value: String)

    private data class ReportData(
        val printedAt: String,
        val patientRows: List<Pair<String, String>>,
        val triageTitle: String,
        val timeframe: String,
        val recommendation: String,
        val redFlagLabels: List<String>,
        val symptomRows: List<SymptomRow>,
        val triggerLabels: List<String>,
        val contextFlags: List<Pair<String, String>>,
        val conditions: List<Triple<String, Int, String>>,
        val doGuidance: List<String>,
        val avoidGuidance: List<String>,
        val doctorGuidance: List<String>,
    )

    private fun cleanText(raw: String): String =
        sanitizeClinicalText(raw)

    private fun formatNow(): String =
        ZonedDateTime.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy, HH.mm z", idLocale))

    private fun formatDisplayDate(rawIso: String): String {
        val parsed = runCatching { ZonedDateTime.parse(rawIso) }.getOrNull()
        return if (parsed != null) {
            parsed.format(DateTimeFormatter.ofPattern("d MMMM yyyy, HH.mm", idLocale))
        } else {
            cleanText(rawIso.replace("T", " ").take(16))
        }
    }

    private fun generatePdfFile(context: Context, result: HybridScreeningResult): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val file = File(dir, "screna_laporan_gejala_${System.currentTimeMillis()}.pdf")

        val patientRows = mutableListOf<Pair<String, String>>()
        patientRows += "Subjek Pemeriksaan" to cleanText(result.subject.label)
        val ageGenderParts = buildList {
            result.subject.ageYears?.let { add("$it tahun") }
            result.subject.gender?.let { add(if (it == "L") "Laki-laki" else "Perempuan") }
        }
        if (ageGenderParts.isNotEmpty()) {
            patientRows += "Usia / Jenis Kelamin" to ageGenderParts.joinToString(" / ")
        }
        result.primaryCategory?.let { primary ->
            val extra = result.secondaryCategory?.let { " dan ${complaintLabel(it)}" }.orEmpty()
            patientRows += "Keluhan Utama" to "${complaintLabel(primary)}$extra"
        }
        result.painLocation?.takeIf { it.isNotBlank() }?.let {
            patientRows += "Lokasi Nyeri" to cleanText(it)
        }
        val durationDays = result.baseResult.contextSummary.durationDays
        patientRows += "Durasi Keluhan" to if (durationDays <= 0) "Kurang dari 1 hari" else "$durationDays hari"
        if (!result.allergyNote.isNullOrBlank()) {
            patientRows += "Riwayat Alergi" to cleanText(result.allergyNote)
        } else if ("E11" in result.triggers) {
            patientRows += "Riwayat Alergi" to "Memiliki riwayat alergi makanan atau intoleransi laktosa"
        }
        result.lastMealTime?.takeIf { it.isNotBlank() }?.let {
            patientRows += "Makan / Minum Terakhir" to cleanText(it)
        }

        val triggerLabels = result.triggers
            .filter { it != "E11" }
            .sorted()
            .mapNotNull { code -> ScreeningPathwayCatalog.ALL_TRIGGER_OPTIONS[code]?.title }
            .map(::cleanText)

        val ctx = result.baseResult.contextSummary
        val contextFlags = listOf(
            "Kelompok Rentan" to if (ctx.isVulnerable) "Ya" else "Tidak",
            "Tanda Waspada Tambahan" to if (ctx.hasAlarmSigns) "Ya" else "Tidak",
            "Riwayat Obat Pereda Nyeri" to if (result.hasDrugRiskFactor) "Ya" else "Tidak",
        )

        val symptomRows = result.answerExplanations.map { ans ->
            SymptomRow(label = cleanText(ans.label), value = cleanText(ans.rawAnswer))
        }

        val conditions = result.suspectedWithCf.map { match ->
            Triple(cleanText(match.name), match.cfPercent, cleanText(match.shortDescription))
        }

        val primaryEdu = result.primarySuspected?.education
        val report = ReportData(
            printedAt = formatNow(),
            patientRows = patientRows,
            triageTitle = cleanText(triageFullLabel(result.triageCode, result.triage.name)),
            timeframe = cleanText(result.triage.timeframe),
            recommendation = cleanText(result.triage.recommendation),
            redFlagLabels = result.triggeredRedFlagSymptoms.map { cleanText(it.label) },
            symptomRows = symptomRows,
            triggerLabels = triggerLabels,
            contextFlags = contextFlags,
            conditions = conditions,
            doGuidance = if (result.triageCode == "T1") emptyList() else (primaryEdu?.doList ?: emptyList()).map(::cleanText),
            avoidGuidance = if (result.triageCode == "T1") {
                (result.triage.dontList ?: emptyList()).map(::cleanText)
            } else {
                (primaryEdu?.avoidList ?: emptyList()).map(::cleanText)
            },
            doctorGuidance = if (result.triageCode == "T1") emptyList() else (primaryEdu?.seeDoctorList ?: emptyList()).map(::cleanText),
        )

        return renderReportDocument(file, report)
    }

    private fun generateDetailPdfFile(context: Context, detail: SessionDetailDto): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val file = File(dir, "screna_laporan_gejala_${System.currentTimeMillis()}.pdf")

        val r = detail.result
        val patientRows = mutableListOf<Pair<String, String>>()
        patientRows += "Tanggal Skrining" to formatDisplayDate(detail.summary.createdAt)
        patientRows += "Keluhan Utama" to cleanText(detail.summary.keluhanUtama)
        val durationDays = r.contextSummary.durationDays
        patientRows += "Durasi Keluhan" to if (durationDays <= 0) "Kurang dari 1 hari" else "$durationDays hari"

        val contextFlags = listOf(
            "Kelompok Rentan" to if (r.contextSummary.isVulnerable) "Ya" else "Tidak",
            "Tanda Waspada Tambahan" to if (r.contextSummary.hasAlarmSigns) "Ya" else "Tidak",
        )

        val symptomRows = detail.answers.map { ans ->
            SymptomRow(label = cleanText(ans.label), value = if (ans.answer) "Ya" else "Tidak")
        }

        val conditions = r.suspectedDiseases.map { d ->
            Triple(cleanText(d.name), d.matchPercentage, cleanText(d.shortDescription))
        }

        val primaryEdu = r.primarySuspected?.education
        val report = ReportData(
            printedAt = formatNow(),
            patientRows = patientRows,
            triageTitle = cleanText(triageFullLabel(r.triageCode, r.triage.name)),
            timeframe = cleanText(r.triage.timeframe),
            recommendation = cleanText(r.triage.recommendation),
            redFlagLabels = r.triggeredRedFlagSymptoms.map { cleanText(it.label) },
            symptomRows = symptomRows,
            triggerLabels = emptyList(),
            contextFlags = contextFlags,
            conditions = conditions,
            doGuidance = if (r.triageCode == "T1") emptyList() else (primaryEdu?.doList ?: emptyList()).map(::cleanText),
            avoidGuidance = if (r.triageCode == "T1") {
                (r.triage.dontList ?: emptyList()).map(::cleanText)
            } else {
                (primaryEdu?.avoidList ?: emptyList()).map(::cleanText)
            },
            doctorGuidance = if (r.triageCode == "T1") emptyList() else (primaryEdu?.seeDoctorList ?: emptyList()).map(::cleanText),
        )

        return renderReportDocument(file, report)
    }

    private fun roman(n: Int): String = when (n) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        4 -> "IV"
        5 -> "V"
        6 -> "VI"
        7 -> "VII"
        else -> n.toString()
    }

    private fun renderReportDocument(file: File, report: ReportData): File {
        val doc = PdfDocument()

        // Seluruh teks menggunakan warna hitam murni (#000000) dengan hierarki ukuran & ketebalan formal
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 20f
            color = INK_BLACK
        }
        val subtitleBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 9.5f
            color = INK_BLACK
            letterSpacing = 0.08f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10f
            color = INK_BLACK
            letterSpacing = 0.04f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 9.2f
            color = INK_BLACK
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 9.2f
            color = INK_BLACK
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 8.2f
            color = INK_BLACK
        }
        val rightSmallPaint = Paint(smallPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val rightBoldPaint = Paint(boldBodyPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val triageTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 12f
            color = INK_BLACK
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            color = BORDER_LIGHT
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun drawFooter(c: Canvas, currentPage: Int) {
            strokePaint.color = BORDER_STRONG
            strokePaint.strokeWidth = 0.7f
            c.drawLine(MARGIN_H, FOOTER_Y - 10f, PAGE_WIDTH - MARGIN_H, FOOTER_Y - 10f, strokePaint)
            c.drawText(
                "Dokumen skrining awal mandiri untuk membantu anamnesis tenaga medis. Bukan diagnosis pasti.",
                MARGIN_H,
                FOOTER_Y + 4f,
                smallPaint,
            )
            c.drawText("Halaman $currentPage", PAGE_WIDTH - MARGIN_H, FOOTER_Y + 4f, rightSmallPaint)
        }

        fun finishAndStartNewPage() {
            drawFooter(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = MARGIN_TOP
            canvas.drawText("SCRENA - Lanjutan Laporan Skrining Gejala Pencernaan", MARGIN_H, y, smallPaint)
            y += 6f
            strokePaint.color = BORDER_STRONG
            strokePaint.strokeWidth = 0.6f
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
            y += 18f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > CONTENT_BOTTOM) finishAndStartNewPage()
        }

        fun drawSectionHeading(number: Int, title: String) {
            ensureSpace(26f)
            canvas.drawText("${roman(number)}. ${title.uppercase(idLocale)}", MARGIN_H, y, sectionTitlePaint)
            y += 5f
            strokePaint.color = BORDER_STRONG
            strokePaint.strokeWidth = 0.9f
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
            y += 13f
        }

        fun drawKeyValueTable(rows: List<Pair<String, String>>) {
            if (rows.isEmpty()) return
            val labelColWidth = 160f
            val valueColWidth = CONTENT_WIDTH - labelColWidth
            rows.forEachIndexed { idx, (label, value) ->
                val valueLines = wrapByWidth(value.ifBlank { "-" }, bodyPaint, valueColWidth - 20f)
                val rowHeight = maxOf(21f, valueLines.size * 12.8f + 9f)
                ensureSpace(rowHeight + 1f)

                val top = y - 10f
                val bottom = top + rowHeight
                fillPaint.color = CELL_HEADER_BG
                canvas.drawRect(MARGIN_H, top, MARGIN_H + labelColWidth, bottom, fillPaint)
                fillPaint.color = if (idx % 2 == 0) Color.WHITE else CELL_STRIPE_BG
                canvas.drawRect(MARGIN_H + labelColWidth, top, PAGE_WIDTH - MARGIN_H, bottom, fillPaint)
                strokePaint.color = BORDER_LIGHT
                strokePaint.strokeWidth = 0.65f
                canvas.drawRect(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, bottom, strokePaint)
                canvas.drawLine(MARGIN_H + labelColWidth, top, MARGIN_H + labelColWidth, bottom, strokePaint)

                canvas.drawText(label, MARGIN_H + 10f, top + 14f, boldBodyPaint)
                valueLines.forEachIndexed { lineIdx, line ->
                    canvas.drawText(line, MARGIN_H + labelColWidth + 10f, top + 14f + lineIdx * 12.8f, bodyPaint)
                }
                y = bottom + 10f
            }
            y += 6f
        }

        fun drawBulletList(items: List<String>) {
            val textWidth = CONTENT_WIDTH - 16f
            items.forEach { item ->
                val lines = wrapByWidth(item, bodyPaint, textWidth)
                ensureSpace(lines.size * 13.2f + 4f)
                fillPaint.color = INK_BLACK
                canvas.drawCircle(MARGIN_H + 4f, y - 3f, 1.8f, fillPaint)
                lines.forEachIndexed { idx, line ->
                    canvas.drawText(line, MARGIN_H + 13f, y + idx * 13.2f, bodyPaint)
                }
                y += lines.size * 13.2f + 3f
            }
        }

        // Kop surat resmi dengan garis ganda hitam klasik
        canvas.drawText("SCRENA", MARGIN_H, y + 6f, brandPaint)
        canvas.drawText("LAPORAN SKRINING GEJALA PENCERNAAN", MARGIN_H, y + 21f, subtitleBrandPaint)
        canvas.drawText("Tanggal Cetak", PAGE_WIDTH - MARGIN_H, y + 1f, rightSmallPaint)
        canvas.drawText(report.printedAt, PAGE_WIDTH - MARGIN_H, y + 13f, rightSmallPaint)
        canvas.drawText("Dokumen Skrining Awal Mandiri", PAGE_WIDTH - MARGIN_H, y + 24f, rightSmallPaint)
        y += 33f

        strokePaint.color = INK_BLACK
        strokePaint.strokeWidth = 1.8f
        canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
        y += 3.2f
        strokePaint.strokeWidth = 0.6f
        canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, strokePaint)
        y += 18f

        var sec = 1

        // I. Informasi Pasien & Keluhan
        drawSectionHeading(sec++, "Informasi Pasien & Keluhan")
        drawKeyValueTable(report.patientRows)

        // II. Rekomendasi Penanganan Awal (kotak monokrom formal)
        drawSectionHeading(sec++, "Rekomendasi Penanganan Awal")
        val recLines = wrapByWidth(report.recommendation, bodyPaint, CONTENT_WIDTH - 28f)
        val boxHeight = 46f + recLines.size * 13.2f
        ensureSpace(boxHeight + 12f)
        val boxTop = y - 8f
        val boxRect = RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxHeight)
        fillPaint.color = BOX_TINT_BG
        canvas.drawRect(boxRect, fillPaint)
        fillPaint.color = INK_BLACK
        canvas.drawRect(MARGIN_H, boxTop, MARGIN_H + 3.5f, boxTop + boxHeight, fillPaint)
        strokePaint.color = BORDER_STRONG
        strokePaint.strokeWidth = 0.8f
        canvas.drawRect(boxRect, strokePaint)

        canvas.drawText(report.triageTitle, MARGIN_H + 14f, boxTop + 19f, triageTitlePaint)
        canvas.drawText("Anjuran waktu tindakan: ${report.timeframe}", MARGIN_H + 14f, boxTop + 34f, smallPaint)
        recLines.forEachIndexed { idx, line ->
            canvas.drawText(line, MARGIN_H + 14f, boxTop + 49f + idx * 13.2f, bodyPaint)
        }
        y = boxTop + boxHeight + 18f

        // III. Tanda Bahaya (hanya tampil bila dilaporkan)
        if (report.redFlagLabels.isNotEmpty()) {
            drawSectionHeading(sec++, "Tanda Bahaya yang Dilaporkan")
            drawBulletList(report.redFlagLabels)
            y += 8f
        }

        // Catatan Gejala yang Dilaporkan
        if (report.symptomRows.isNotEmpty()) {
            drawSectionHeading(sec++, "Catatan Gejala yang Dilaporkan")
            val labelW = CONTENT_WIDTH * 0.66f
            val valW = CONTENT_WIDTH - labelW

            ensureSpace(24f)
            val hTop = y - 10f
            fillPaint.color = CELL_HEADER_BG
            canvas.drawRect(MARGIN_H, hTop, PAGE_WIDTH - MARGIN_H, hTop + 20f, fillPaint)
            strokePaint.color = BORDER_STRONG
            strokePaint.strokeWidth = 0.75f
            canvas.drawRect(MARGIN_H, hTop, PAGE_WIDTH - MARGIN_H, hTop + 20f, strokePaint)
            canvas.drawLine(MARGIN_H + labelW, hTop, MARGIN_H + labelW, hTop + 20f, strokePaint)
            canvas.drawText("Gejala / Pertanyaan", MARGIN_H + 10f, hTop + 13.5f, boldBodyPaint)
            canvas.drawText("Keterangan Pasien", MARGIN_H + labelW + 10f, hTop + 13.5f, boldBodyPaint)
            y = hTop + 30f

            report.symptomRows.forEachIndexed { idx, row ->
                val lblLines = wrapByWidth(row.label, bodyPaint, labelW - 18f)
                val valLines = wrapByWidth(row.value, boldBodyPaint, valW - 18f)
                val maxLines = maxOf(lblLines.size, valLines.size)
                val rH = maxOf(20f, maxLines * 12.5f + 8f)
                ensureSpace(rH + 1f)

                val top = y - 10f
                val bottom = top + rH
                fillPaint.color = if (idx % 2 == 0) Color.WHITE else CELL_STRIPE_BG
                canvas.drawRect(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, bottom, fillPaint)
                strokePaint.color = BORDER_LIGHT
                strokePaint.strokeWidth = 0.6f
                canvas.drawRect(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, bottom, strokePaint)
                canvas.drawLine(MARGIN_H + labelW, top, MARGIN_H + labelW, bottom, strokePaint)

                lblLines.forEachIndexed { lIdx, line ->
                    canvas.drawText(line, MARGIN_H + 10f, top + 13.5f + lIdx * 12.5f, bodyPaint)
                }
                valLines.forEachIndexed { vIdx, line ->
                    canvas.drawText(line, MARGIN_H + labelW + 10f, top + 13.5f + vIdx * 12.5f, boldBodyPaint)
                }
                y = bottom + 10f
            }
            y += 6f
        }

        // Faktor Pemicu & Kondisi Penyerta
        if (report.triggerLabels.isNotEmpty() || report.contextFlags.isNotEmpty()) {
            drawSectionHeading(sec++, "Faktor Pemicu & Kondisi Penyerta")
            if (report.contextFlags.isNotEmpty()) drawKeyValueTable(report.contextFlags)
            if (report.triggerLabels.isNotEmpty()) {
                ensureSpace(18f)
                canvas.drawText("Faktor pemicu yang tercatat:", MARGIN_H, y, boldBodyPaint)
                y += 14f
                drawBulletList(report.triggerLabels)
                y += 8f
            }
        }

        // Arah Dugaan Kondisi (Bukan Diagnosis)
        drawSectionHeading(sec++, "Arah Dugaan Kondisi (Bukan Diagnosis)")
        if (report.conditions.isEmpty()) {
            val lines = wrapByWidth(
                "Keluhan yang dilaporkan belum mengarah spesifik pada salah satu dari 5 gangguan pencernaan yang dicakup aplikasi ini. Konsultasikan langsung ke tenaga medis bila keluhan menetap.",
                bodyPaint,
                CONTENT_WIDTH,
            )
            lines.forEach {
                ensureSpace(14f)
                canvas.drawText(it, MARGIN_H, y, bodyPaint)
                y += 14f
            }
            y += 6f
        } else {
            report.conditions.forEachIndexed { idx, (name, pct, desc) ->
                val descLines = wrapByWidth(desc, smallPaint, CONTENT_WIDTH - 22f)
                ensureSpace(22f + descLines.size * 12f)
                canvas.drawText("${idx + 1}. $name", MARGIN_H, y, boldBodyPaint)
                canvas.drawText("Kecocokan gejala $pct%", PAGE_WIDTH - MARGIN_H, y, rightBoldPaint)
                y += 13f
                descLines.forEach { line ->
                    canvas.drawText(line, MARGIN_H + 14f, y, smallPaint)
                    y += 12f
                }
                y += 6f
            }
        }

        // Panduan Awal Non-Obat
        val hasGuidance = report.doGuidance.isNotEmpty() || report.avoidGuidance.isNotEmpty() || report.doctorGuidance.isNotEmpty()
        if (hasGuidance) {
            drawSectionHeading(sec, "Panduan Awal Non-Obat")
            if (report.doGuidance.isNotEmpty()) {
                ensureSpace(16f)
                canvas.drawText("Hal yang dianjurkan:", MARGIN_H, y, boldBodyPaint)
                y += 13f
                drawBulletList(report.doGuidance.take(5))
                y += 5f
            }
            if (report.avoidGuidance.isNotEmpty()) {
                ensureSpace(16f)
                canvas.drawText("Hal yang sebaiknya dihindari:", MARGIN_H, y, boldBodyPaint)
                y += 13f
                drawBulletList(report.avoidGuidance.take(5))
                y += 5f
            }
            if (report.doctorGuidance.isNotEmpty()) {
                ensureSpace(16f)
                canvas.drawText("Segera periksakan ke dokter apabila:", MARGIN_H, y, boldBodyPaint)
                y += 13f
                drawBulletList(report.doctorGuidance.take(4))
            }
        }

        drawFooter(canvas, pageNum)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /** Membungkus teks berdasarkan lebar piksel sebenarnya agar tidak pernah meluber dari tabel. */
    private fun wrapByWidth(text: String, paint: Paint, maxWidth: Float): List<String> {
        val normalized = text.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        if (normalized.isEmpty()) return listOf("")
        val words = normalized.split(' ')
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                lines += current.toString()
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
