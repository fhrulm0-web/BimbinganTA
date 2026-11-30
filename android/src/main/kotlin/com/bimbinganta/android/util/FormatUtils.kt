package com.bimbinganta.android.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.util.DoiNormalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {

    private val INDONESIAN_MONTHS = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )

    private val INDONESIAN_MONTHS_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    fun todayIsoDate(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun formatDateId(raw: String?, shortMonth: Boolean = false): String {
        if (raw.isNullOrBlank()) return "-"
        val trimmed = raw.trim()
        val datePart = trimmed.take(10)
        val parsed = runCatching { LocalDate.parse(datePart) }.getOrNull() ?: return trimmed
        val months = if (shortMonth) INDONESIAN_MONTHS_SHORT else INDONESIAN_MONTHS
        val monthName = months.getOrElse(parsed.monthValue - 1) { parsed.monthValue.toString() }
        return "${parsed.dayOfMonth} $monthName ${parsed.year}"
    }

    fun formatDateTimeId(raw: String?): String {
        if (raw.isNullOrBlank()) return "-"
        val trimmed = raw.trim()
        val localDateTime = runCatching {
            Instant.parse(trimmed).atZone(ZoneId.systemDefault()).toLocalDateTime()
        }.recoverCatching {
            OffsetDateTime.parse(trimmed).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
        }.recoverCatching {
            LocalDateTime.parse(trimmed.replace(" ", "T"))
        }.getOrNull()

        if (localDateTime == null) return formatDateId(trimmed, shortMonth = true)
        val month = INDONESIAN_MONTHS_SHORT.getOrElse(localDateTime.monthValue - 1) { "" }
        val hh = localDateTime.hour.toString().padStart(2, '0')
        val mm = localDateTime.minute.toString().padStart(2, '0')
        return "${localDateTime.dayOfMonth} $month ${localDateTime.year}, $hh:$mm"
    }

    fun formatAuthorsShort(authors: List<JournalAuthorDto>): String {
        if (authors.isEmpty()) return "Penulis tidak tercatat"
        val names = authors.mapNotNull { author ->
            val full = listOfNotNull(
                author.given?.trim()?.takeIf { it.isNotEmpty() },
                author.family?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ")
            when {
                full.isNotEmpty() -> full
                !author.name.isNullOrBlank() -> author.name!!.trim()
                else -> null
            }
        }
        return when {
            names.isEmpty() -> "Penulis tidak tercatat"
            names.size <= 2 -> names.joinToString(" & ")
            else -> "${names.first()} dkk. (${names.size} penulis)"
        }
    }

    fun parseManualAuthors(raw: String): List<JournalAuthorDto> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { entry ->
                if (entry.contains(",")) {
                    val parts = entry.split(",", limit = 2)
                    JournalAuthorDto(
                        family = parts[0].trim().takeIf { it.isNotEmpty() },
                        given = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() },
                    )
                } else {
                    val tokens = entry.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    if (tokens.size >= 2) {
                        JournalAuthorDto(
                            given = tokens.dropLast(1).joinToString(" "),
                            family = tokens.last(),
                        )
                    } else {
                        JournalAuthorDto(name = entry)
                    }
                }
            }
    }

    /**
     * Builds a polite, structured Indonesian WhatsApp summary message for a supervision session
     * including thesis context, revision items, student progress notes, and linked DOI journals.
     */
    fun buildSessionSummaryWhatsappMessage(student: StudentDto, project: ThesisProjectDto?, session: SupervisionSessionDto): String {
        val greeting = if (session.advisorName.isNotBlank()) {
            "Yth. ${session.advisorName},"
        } else {
            "Yth. Bapak/Ibu Dosen Pembimbing,"
        }
        val thesisLine = project?.title?.takeIf { it.isNotBlank() }?.let { "Judul TA: $it\n" } ?: ""
        val revisionsSection = if (session.revisions.isEmpty()) {
            "Ringkasan Arahan:\n${session.summaryNotes}"
        } else {
            buildString {
                appendLine("Ringkasan Progres Revisi (${session.revisions.count { it.status.isDone }}/${session.revisions.size} selesai):")
                session.revisions.forEachIndexed { idx, rev ->
                    appendLine("${idx + 1}. [${rev.status.label}] (${rev.chapter}) ${rev.description}")
                    if (!rev.studentProgressNote.isNullOrBlank()) {
                        appendLine("   Catatan perbaikan: ${rev.studentProgressNote}")
                    }
                    if (rev.references.isNotEmpty()) {
                        rev.references.forEach { ref ->
                            val doiLink = ref.doi?.let(DoiNormalizer::toUrl)?.takeIf { it.isNotEmpty() }
                            val yearText = ref.publishedYear?.let { " ($it)" } ?: ""
                            if (doiLink != null) {
                                appendLine("   Rujukan: ${ref.title}$yearText — $doiLink")
                            } else {
                                appendLine("   Rujukan: ${ref.title}$yearText")
                            }
                        }
                    }
                }
            }.trimEnd()
        }

        return """
            $greeting

            Mohon izin menyampaikan laporan progres revisi bimbingan Tugas Akhir:
            Mahasiswa: ${student.fullName} (NIM: ${student.nim} — ${student.studyProgram})
            ${thesisLine}Sesi Bimbingan: ${formatDateId(session.sessionDate)} (${session.method.label})
            Fokus Bab: ${session.chapterFocus}

            $revisionsSection

            Mohon arahan Bapak/Ibu apakah progres revisi di atas sudah sesuai (ACC) atau masih ada bagian yang perlu diperbaiki.
            Catatan: ${BimbinganConstants.APPROVAL_DISCLAIMER}

            Terima kasih banyak atas waktu dan bimbingan Bapak/Ibu.
        """.trimIndent()
    }

    fun isDateInRange(sessionDate: String, from: String?, to: String?): Boolean {
        val target = runCatching { LocalDate.parse(sessionDate.take(10)) }.getOrNull() ?: return true
        val start = from?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it.take(10)) }.getOrNull()
        }
        val end = to?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it.take(10)) }.getOrNull()
        }
        if (start != null && target.isBefore(start)) return false
        if (end != null && target.isAfter(end)) return false
        return true
    }

    fun isValidIsoDate(input: String): Boolean {
        if (input.isBlank()) return true
        return runCatching { LocalDate.parse(input.trim()) }.isSuccess
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Bagikan") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    fun shareToWhatsAppOrChooser(context: Context, text: String) {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = waIntent.resolveActivity(context.packageManager)
        if (resolved != null) {
            context.startActivity(waIntent)
        } else {
            shareText(context, text, "Bagikan Ringkasan Bimbingan ke Dosen")
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty()) return
        val uri = Uri.parse(
            if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true)
            ) {
                cleaned
            } else {
                "https://$cleaned"
            },
        )
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun formatPercent(completed: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((completed * 100.0) / total).toInt().coerceIn(0, 100)
    }

    fun sanitizeFileName(raw: String): String = raw.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9_-]+"), "_")
        .trim('_')
        .ifEmpty { "kartu_kendali_bimbingan" }
}
