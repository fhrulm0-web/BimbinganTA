package com.bimbinganta.android.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import java.io.ByteArrayOutputStream
import java.io.File

interface LocalPdfGenerator {
    fun generateControlCardPdf(
        student: StudentDto,
        project: ThesisProjectDto,
        advisor: AdvisorDto?,
        sessions: List<SupervisionSessionDto>,
        fromDate: String?,
        toDate: String?,
    ): ByteArray
}

class AndroidLocalPdfGenerator : LocalPdfGenerator {

    override fun generateControlCardPdf(
        student: StudentDto,
        project: ThesisProjectDto,
        advisor: AdvisorDto?,
        sessions: List<SupervisionSessionDto>,
        fromDate: String?,
        toDate: String?,
    ): ByteArray {
        val document = PdfDocument()
        val pageWidth = 595 // A4 in points (72 dpi)
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 43, 88) // OxfordNavy (#1E2B58)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9f
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }
        val headerFillPaint = Paint().apply {
            color = Color.rgb(227, 232, 246) // OxfordNavyContainer (#E3E8F6)
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 12f

        fun drawHeader() {
            canvas.drawText("KARTU KENDALI BIMBINGAN TUGAS AKHIR / SKRIPSI", pageWidth / 2f, y, titlePaint)
            y += 14f
            canvas.drawText(
                "Dicetak melalui BimbinganTA — Pengesahan Resmi Menggunakan Tanda Tangan Basah",
                pageWidth / 2f,
                y,
                subtitlePaint,
            )
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
        }

        fun drawMetaRow(label: String, value: String) {
            canvas.drawText(label, margin, y, boldPaint)
            canvas.drawText(":", margin + 110f, y, boldPaint)
            val lines = wrapText(value, bodyPaint, contentWidth - 122f)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, margin + 118f, y + idx * 12f, bodyPaint)
            }
            y += maxOf(1, lines.size) * 12f + 3f
        }

        val colWidths = floatArrayOf(26f, 78f, 235f, 94f, 90f) // sum = 523
        val colHeaders = listOf("No", "Tanggal", "Bab / Topik & Ringkasan Revisi", "Status Online", "TTD Basah")

        fun drawTableHeader() {
            val rowHeight = 22f
            canvas.drawRect(margin, y, margin + colWidths.sum(), y + rowHeight, headerFillPaint)
            canvas.drawRect(margin, y, margin + colWidths.sum(), y + rowHeight, linePaint)
            var x = margin
            colHeaders.forEachIndexed { idx, header ->
                canvas.drawText(header, x + 4f, y + 14f, boldPaint)
                x += colWidths[idx]
                if (idx < colWidths.lastIndex) {
                    canvas.drawLine(x, y, x, y + rowHeight, linePaint)
                }
            }
            y += rowHeight
        }

        fun ensureSpace(neededHeight: Float, redrawTableHeader: Boolean = true) {
            if (y + neededHeight > pageHeight - margin - 20f) {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 12f
                if (redrawTableHeader) drawTableHeader()
            }
        }

        drawHeader()
        drawMetaRow("Nama Mahasiswa", student.fullName)
        drawMetaRow("NIM / Prodi", "${student.nim} — ${student.studyProgram}")
        drawMetaRow("Tahun Akademik", project.academicYear)
        drawMetaRow("Judul Skripsi / TA", project.title)
        val advisorLabel = if (advisor != null) {
            val nipPart = advisor.nidnNip?.takeIf { it.isNotBlank() }?.let { " (NIP/NIDN: $it)" } ?: ""
            "${advisor.name} — ${advisor.role}$nipPart"
        } else {
            "Semua Pembimbing"
        }
        drawMetaRow("Dosen Pembimbing", advisorLabel)
        if (!fromDate.isNullOrBlank() || !toDate.isNullOrBlank()) {
            val range = "${fromDate?.takeIf {
                it.isNotBlank()
            } ?: "Awal"} s.d. ${toDate?.takeIf { it.isNotBlank() } ?: "Sekarang"}"
            drawMetaRow("Rentang Tanggal", range)
        }
        y += 6f

        drawTableHeader()

        if (sessions.isEmpty()) {
            val emptyHeight = 28f
            canvas.drawRect(margin, y, margin + colWidths.sum(), y + emptyHeight, linePaint)
            canvas.drawText("Belum ada sesi bimbingan yang sesuai filter.", margin + 8f, y + 17f, bodyPaint)
            y += emptyHeight
        } else {
            sessions.sortedBy { it.sessionDate }.forEachIndexed { index, session ->
                val dateLines = listOf(
                    FormatUtils.formatDateId(session.sessionDate, shortMonth = true),
                    "(${session.method.label})",
                )
                val summaryBuilder = buildString {
                    append(session.chapterFocus)
                    if (advisor == null && session.advisorName.isNotBlank()) {
                        append(" — ${session.advisorName}")
                    }
                    if (session.summaryNotes.isNotBlank()) {
                        append("\n${session.summaryNotes}")
                    }
                    if (session.revisions.isNotEmpty()) {
                        append("\nRevisi:")
                        session.revisions.forEach { rev ->
                            append("\n• [${rev.status.label}] ${rev.description}")
                        }
                    }
                }
                val summaryLines = wrapText(summaryBuilder, bodyPaint, colWidths[2] - 8f)
                val statusLines = wrapText(session.approvalStatus.label, bodyPaint, colWidths[3] - 8f)
                val maxLines = maxOf(dateLines.size, summaryLines.size, statusLines.size, 3)
                val rowHeight = maxLines * 11.5f + 10f

                ensureSpace(rowHeight, redrawTableHeader = true)

                canvas.drawRect(margin, y, margin + colWidths.sum(), y + rowHeight, linePaint)
                var x = margin
                canvas.drawText("${index + 1}", x + 6f, y + 14f, bodyPaint)
                x += colWidths[0]
                canvas.drawLine(x, y, x, y + rowHeight, linePaint)

                dateLines.forEachIndexed { i, line ->
                    canvas.drawText(line, x + 4f, y + 14f + i * 11.5f, bodyPaint)
                }
                x += colWidths[1]
                canvas.drawLine(x, y, x, y + rowHeight, linePaint)

                summaryLines.forEachIndexed { i, line ->
                    canvas.drawText(line, x + 4f, y + 14f + i * 11.5f, bodyPaint)
                }
                x += colWidths[2]
                canvas.drawLine(x, y, x, y + rowHeight, linePaint)

                statusLines.forEachIndexed { i, line ->
                    canvas.drawText(line, x + 4f, y + 14f + i * 11.5f, bodyPaint)
                }
                x += colWidths[3]
                canvas.drawLine(x, y, x, y + rowHeight, linePaint)

                // Kolom Tanda Tangan Fisik (Basah) kosong untuk paraf dosen
                canvas.drawText("(Paraf)", x + 22f, y + rowHeight - 6f, smallMutedPaint)

                y += rowHeight
            }
        }

        // Blok pengesahan tanda tangan fisik (basah) + disclaimer
        ensureSpace(140f, redrawTableHeader = false)
        y += 18f
        val disclaimerLines =
            wrapText("Catatan: ${BimbinganConstants.APPROVAL_DISCLAIMER}", smallMutedPaint, contentWidth)
        disclaimerLines.forEach { line ->
            canvas.drawText(line, margin, y, smallMutedPaint)
            y += 10.5f
        }
        y += 16f

        val leftColX = margin + 10f
        val rightColX = pageWidth / 2f + 24f
        canvas.drawText("Mahasiswa,", leftColX, y, bodyPaint)
        canvas.drawText("Mengetahui / Mengesahkan,", rightColX, y, bodyPaint)
        y += 12f
        canvas.drawText("", leftColX, y, bodyPaint)
        canvas.drawText(advisor?.role ?: "Dosen Pembimbing", rightColX, y, boldPaint)
        y += 52f
        canvas.drawLine(leftColX, y, leftColX + 180f, y, linePaint)
        canvas.drawLine(rightColX, y, rightColX + 200f, y, linePaint)
        y += 13f
        canvas.drawText(student.fullName, leftColX, y, boldPaint)
        canvas.drawText(advisor?.name ?: "........................................", rightColX, y, boldPaint)
        y += 12f
        canvas.drawText("NIM: ${student.nim}", leftColX, y, smallMutedPaint)
        val nipText =
            advisor?.nidnNip?.takeIf { it.isNotBlank() }?.let { "NIP/NIDN: $it" }
                ?: "NIP/NIDN: ........................"
        canvas.drawText(nipText, rightColX, y, smallMutedPaint)

        document.finishPage(page)
        val outputStream = ByteArrayOutputStream()
        document.writeTo(outputStream)
        document.close()
        return outputStream.toByteArray()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split("\n").forEach { paragraph ->
            if (paragraph.isBlank()) {
                result.add("")
                return@forEach
            }
            var current = ""
            paragraph.split(Regex("\\s+")).forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) result.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) result.add(current)
        }
        return result.ifEmpty { listOf("") }
    }
}

object PdfFileExporter {

    fun savePdfToCache(context: Context, fileName: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = if (fileName.endsWith(".pdf")) fileName else "$fileName.pdf"
        val file = File(dir, safeName)
        file.writeBytes(bytes)
        return file
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Kartu Kendali Bimbingan TA")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, "Bagikan Kartu Kendali PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    fun openPdf(context: Context, file: File): Boolean {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            sharePdf(context, file)
            false
        }
    }
}
