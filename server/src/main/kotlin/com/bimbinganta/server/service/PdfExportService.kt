package com.bimbinganta.server.service

import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import org.openpdf.text.Chunk
import org.openpdf.text.Document
import org.openpdf.text.Element
import org.openpdf.text.Font
import org.openpdf.text.PageSize
import org.openpdf.text.Paragraph
import org.openpdf.text.Phrase
import org.openpdf.text.Rectangle
import org.openpdf.text.pdf.PdfPCell
import org.openpdf.text.pdf.PdfPTable
import org.openpdf.text.pdf.PdfWriter
import java.awt.Color
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PdfExportService {

    private val fontTitle = Font(Font.HELVETICA, 14f, Font.BOLD, Color(15, 23, 42))
    private val fontSubtitle = Font(Font.HELVETICA, 9.5f, Font.NORMAL, Color(71, 85, 105))
    private val fontLabel = Font(Font.HELVETICA, 9.5f, Font.BOLD, Color(30, 41, 59))
    private val fontValue = Font(Font.HELVETICA, 9.5f, Font.NORMAL, Color(15, 23, 42))
    private val fontTableHeader = Font(Font.HELVETICA, 9f, Font.BOLD, Color.WHITE)
    private val fontCell = Font(Font.HELVETICA, 8.5f, Font.NORMAL, Color(15, 23, 42))
    private val fontCellBold = Font(Font.HELVETICA, 8.5f, Font.BOLD, Color(15, 23, 42))
    private val fontCellMuted = Font(Font.HELVETICA, 8f, Font.ITALIC, Color(71, 85, 105))
    private val fontDisclaimer = Font(Font.HELVETICA, 8f, Font.ITALIC, Color(120, 53, 15))

    private val headerBg = Color(30, 58, 138) // Scholarly Indigo
    private val stripeBg = Color(248, 250, 252)
    private val borderColor = Color(203, 213, 225)
    private val disclaimerBg = Color(254, 243, 199)

    fun generateControlCardPdf(
        student: StudentDto,
        project: ThesisProjectDto,
        selectedAdvisor: AdvisorDto?,
        allAdvisors: List<AdvisorDto>,
        sessions: List<SupervisionSessionDto>,
        fromDate: String?,
        toDate: String?,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val document = Document(PageSize.A4, 36f, 36f, 36f, 36f)
        PdfWriter.getInstance(document, out)
        document.open()

        try {
            // Document Title
            val title = Paragraph("KARTU KENDALI BIMBINGAN TUGAS AKHIR / SKRIPSI", fontTitle).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 3f
            }
            document.add(title)

            val dateStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val subtitleText = buildString {
                append("BimbinganTA — Rekap Administratif Bimbingan | Dicetak: $dateStr")
                if (!fromDate.isNullOrBlank() || !toDate.isNullOrBlank()) {
                    append(" | Periode: ${fromDate ?: "Awal"} s.d. ${toDate ?: "Sekarang"}")
                }
            }
            val subtitle = Paragraph(subtitleText, fontSubtitle).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 14f
            }
            document.add(subtitle)

            // Student & Thesis Metadata Table
            val metaTable = PdfPTable(floatArrayOf(24f, 76f)).apply {
                widthPercentage = 100f
                setSpacingAfter(12f)
            }

            addMetaRow(metaTable, "Nama Mahasiswa", student.fullName)
            addMetaRow(metaTable, "NIM", student.nim)
            addMetaRow(metaTable, "Program Studi", student.studyProgram)
            addMetaRow(metaTable, "Tahun Akademik", project.academicYear)
            addMetaRow(metaTable, "Judul Tugas Akhir", project.title)

            val advisorsToDisplay = if (selectedAdvisor != null) listOf(selectedAdvisor) else allAdvisors
            if (advisorsToDisplay.isEmpty()) {
                addMetaRow(metaTable, "Dosen Pembimbing", "-")
            } else {
                advisorsToDisplay.forEach { adv ->
                    val advDisplay = buildString {
                        append(adv.name)
                        if (!adv.nidnNip.isNullOrBlank()) {
                            append(" (NIP/NIDN: ${adv.nidnNip})")
                        }
                    }
                    addMetaRow(metaTable, adv.role, advDisplay)
                }
            }
            document.add(metaTable)

            // Chronological Supervision Table
            val table = PdfPTable(floatArrayOf(6f, 14f, 44f, 20f, 16f)).apply {
                widthPercentage = 100f
                headerRows = 1
                setSpacingAfter(14f)
            }

            listOf(
                "No",
                "Tanggal",
                "Bab / Topik & Ringkasan Revisi",
                "Status Konfirmasi Progres Online",
                "TTD Fisik (Basah)",
            ).forEach { colTitle ->
                val cell = PdfPCell(Phrase(colTitle, fontTableHeader)).apply {
                    backgroundColor = headerBg
                    horizontalAlignment = Element.ALIGN_CENTER
                    verticalAlignment = Element.ALIGN_MIDDLE
                    setPadding(6f)
                    borderColor = this@PdfExportService.borderColor
                }
                table.addCell(cell)
            }

            if (sessions.isEmpty()) {
                val emptyCell = PdfPCell(
                    Phrase("Belum ada riwayat sesi bimbingan pada filter yang dipilih.", fontCellMuted),
                ).apply {
                    colspan = 5
                    horizontalAlignment = Element.ALIGN_CENTER
                    setPadding(14f)
                    borderColor = this@PdfExportService.borderColor
                }
                table.addCell(emptyCell)
            } else {
                sessions.forEachIndexed { idx, session ->
                    val rowBg = if (idx % 2 == 1) stripeBg else Color.WHITE

                    table.addCell(
                        PdfPCell(Phrase("${idx + 1}", fontCell)).apply {
                            backgroundColor = rowBg
                            horizontalAlignment = Element.ALIGN_CENTER
                            verticalAlignment = Element.ALIGN_TOP
                            setPadding(6f)
                            borderColor = this@PdfExportService.borderColor
                        },
                    )

                    val datePara = Paragraph().apply {
                        add(Chunk(session.sessionDate, fontCellBold))
                        add(Chunk("\n(${session.method.label})", fontCellMuted))
                        if (selectedAdvisor == null) {
                            add(Chunk("\n${session.advisorRole}: ${session.advisorName}", fontCellMuted))
                        }
                    }
                    table.addCell(
                        PdfPCell(datePara).apply {
                            backgroundColor = rowBg
                            verticalAlignment = Element.ALIGN_TOP
                            setPadding(6f)
                            borderColor = this@PdfExportService.borderColor
                        },
                    )

                    val contentPara = Paragraph().apply {
                        add(Chunk(session.chapterFocus, fontCellBold))
                        if (session.summaryNotes.isNotBlank()) {
                            add(Chunk("\n${session.summaryNotes}", fontCell))
                        }
                        if (session.revisions.isNotEmpty()) {
                            add(Chunk("\nButir Revisi:", fontCellBold))
                            session.revisions.forEach { rev ->
                                add(Chunk("\n• [${rev.status.label}] ${rev.description}", fontCell))
                                if (!rev.studentProgressNote.isNullOrBlank()) {
                                    add(Chunk(" — Respon: ${rev.studentProgressNote}", fontCellMuted))
                                }
                                if (rev.references.isNotEmpty()) {
                                    val dois = rev.references.mapNotNull { it.doi?.let { d -> "DOI:$d" } ?: it.title }
                                    add(Chunk(" (Ref: ${dois.joinToString("; ")})", fontCellMuted))
                                }
                            }
                        }
                    }
                    table.addCell(
                        PdfPCell(contentPara).apply {
                            backgroundColor = rowBg
                            verticalAlignment = Element.ALIGN_TOP
                            setPadding(6f)
                            borderColor = this@PdfExportService.borderColor
                        },
                    )

                    val statusPara = Paragraph().apply {
                        add(Chunk(session.approvalStatus.label, fontCellBold))
                        session.latestApproval?.let { log ->
                            add(Chunk("\nKeputusan: ${log.decision.label}", fontCellMuted))
                            if (!log.advisorNote.isNullOrBlank()) {
                                add(Chunk("\nCatatan: ${log.advisorNote}", fontCellMuted))
                            }
                            add(Chunk("\n(${log.decidedAt.take(10)})", fontCellMuted))
                        }
                    }
                    table.addCell(
                        PdfPCell(statusPara).apply {
                            backgroundColor = rowBg
                            verticalAlignment = Element.ALIGN_TOP
                            setPadding(6f)
                            borderColor = this@PdfExportService.borderColor
                        },
                    )

                    // Physical wet signature space per row
                    table.addCell(
                        PdfPCell(Phrase("\n\n", fontCell)).apply {
                            backgroundColor = rowBg
                            minimumHeight = 42f
                            borderColor = this@PdfExportService.borderColor
                        },
                    )
                }
            }
            document.add(table)

            // Disclaimer Box
            val disclaimerTable = PdfPTable(1).apply {
                widthPercentage = 100f
                setSpacingAfter(18f)
            }
            val disclaimerCell = PdfPCell(
                Phrase(
                    "Catatan Administratif: ${BimbinganConstants.APPROVAL_DISCLAIMER}",
                    fontDisclaimer,
                ),
            ).apply {
                backgroundColor = disclaimerBg
                borderColor = Color(245, 158, 11)
                setPadding(8f)
            }
            disclaimerTable.addCell(disclaimerCell)
            document.add(disclaimerTable)

            // Physical Signature Verification Block (Kolom Tanda Tangan Fisik / Basah)
            val sigTable = PdfPTable(floatArrayOf(50f, 50f)).apply {
                widthPercentage = 100f
                keepTogether = true
            }

            val studentSig = Paragraph().apply {
                alignment = Element.ALIGN_CENTER
                add(Chunk("Mahasiswa,\n\n\n\n\n", fontValue))
                add(Chunk("${student.fullName}\n", fontLabel))
                add(Chunk("NIM: ${student.nim}", fontSubtitle))
            }

            val primaryAdvisor = selectedAdvisor ?: allAdvisors.firstOrNull()
            val advisorSig = Paragraph().apply {
                alignment = Element.ALIGN_CENTER
                add(
                    Chunk(
                        "Pengesahan ${primaryAdvisor?.role ?: "Dosen Pembimbing"} (Tanda Tangan Basah),\n\n\n\n\n",
                        fontValue,
                    ),
                )
                add(Chunk("${primaryAdvisor?.name ?: "........................................"}\n", fontLabel))
                val nipLine =
                    primaryAdvisor?.nidnNip?.takeIf { it.isNotBlank() }?.let { "NIP/NIDN: $it" }
                        ?: "NIP/NIDN: .............................."
                add(Chunk(nipLine, fontSubtitle))
            }

            sigTable.addCell(
                PdfPCell(studentSig).apply {
                    border = Rectangle.NO_BORDER
                    horizontalAlignment = Element.ALIGN_CENTER
                    setPadding(6f)
                },
            )
            sigTable.addCell(
                PdfPCell(advisorSig).apply {
                    border = Rectangle.NO_BORDER
                    horizontalAlignment = Element.ALIGN_CENTER
                    setPadding(6f)
                },
            )

            document.add(sigTable)
        } finally {
            document.close()
        }

        return out.toByteArray()
    }

    private fun addMetaRow(table: PdfPTable, label: String, value: String) {
        table.addCell(
            PdfPCell(Phrase(label, fontLabel)).apply {
                border = Rectangle.BOTTOM
                borderColor = Color(226, 232, 240)
                setPaddingTop(4f)
                setPaddingBottom(4f)
                setPaddingRight(6f)
            },
        )
        table.addCell(
            PdfPCell(Phrase(": $value", fontValue)).apply {
                border = Rectangle.BOTTOM
                borderColor = Color(226, 232, 240)
                setPaddingTop(4f)
                setPaddingBottom(4f)
            },
        )
    }
}
