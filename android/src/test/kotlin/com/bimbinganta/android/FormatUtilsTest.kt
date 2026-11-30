package com.bimbinganta.android

import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormatUtilsTest {

    @Test
    fun `formatDateId formats ISO date to Indonesian long and short months`() {
        assertEquals("12 Mei 2026", FormatUtils.formatDateId("2026-05-12"))
        assertEquals("3 Agu 2026", FormatUtils.formatDateId("2026-08-03", shortMonth = true))
        assertEquals("-", FormatUtils.formatDateId(null))
        assertEquals("-", FormatUtils.formatDateId("   "))
    }

    @Test
    fun `formatAuthorsShort handles 0, 1, 2, and 3+ authors`() {
        assertEquals("Penulis tidak tercatat", FormatUtils.formatAuthorsShort(emptyList()))
        assertEquals(
            "Sari Wulandari",
            FormatUtils.formatAuthorsShort(listOf(JournalAuthorDto(given = "Sari", family = "Wulandari"))),
        )
        assertEquals(
            "Sari Wulandari & Budi Santoso",
            FormatUtils.formatAuthorsShort(
                listOf(
                    JournalAuthorDto(given = "Sari", family = "Wulandari"),
                    JournalAuthorDto(given = "Budi", family = "Santoso"),
                ),
            ),
        )
        assertEquals(
            "Sari Wulandari dkk. (3 penulis)",
            FormatUtils.formatAuthorsShort(
                listOf(
                    JournalAuthorDto(given = "Sari", family = "Wulandari"),
                    JournalAuthorDto(given = "Budi", family = "Santoso"),
                    JournalAuthorDto(given = "Raka", family = "Pratama"),
                ),
            ),
        )
    }

    @Test
    fun `parseManualAuthors splits semicolon separated names accurately`() {
        val authors = FormatUtils.parseManualAuthors("Santoso, Budi; Sari Wulandari; Badan Pusat Statistik")
        assertEquals(3, authors.size)
        assertEquals("Santoso", authors[0].family)
        assertEquals("Budi", authors[0].given)
        assertEquals("Sari", authors[1].given)
        assertEquals("Wulandari", authors[1].family)
        assertEquals("Badan Pusat", authors[2].given)
        assertEquals("Statistik", authors[2].family)
    }

    @Test
    fun `buildSessionSummaryWhatsappMessage includes thesis, revisions, linked DOI journals, and disclaimer`() {
        val student = StudentDto("s1", "raka@kampus.ac.id", "Raka Pratama", "21051204012", "Teknik Informatika")
        val project = ThesisProjectDto("p1", "s1", "Sistem Bimbingan Offline-First", "2025/2026")
        val ref = JournalReferenceDto(
            id = "ref-1",
            projectId = "p1",
            doi = "10.1038/s41586-021-03292-x",
            title = "AlphaFold Paper",
            publishedYear = 2021,
        )
        val session = SupervisionSessionDto(
            id = "ses-1",
            projectId = "p1",
            advisorId = "adv-1",
            advisorName = "Dr. Sari Wulandari",
            advisorRole = BimbinganConstants.ADVISOR_ROLE_1,
            sessionDate = "2026-05-12",
            method = SessionMethod.ONLINE,
            chapterFocus = "Bab 2 Tinjauan Pustaka",
            summaryNotes = "Perkuat pustaka jurnal terbaru.",
            revisions = listOf(
                RevisionItemDto(
                    id = "rev-1",
                    sessionId = "ses-1",
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Tambahkan rujukan DOI Nature",
                    priority = RevisionPriority.HIGH,
                    status = RevisionStatus.COMPLETED,
                    studentProgressNote = "Sudah ditambahkan di halaman 14.",
                    references = listOf(ref),
                ),
            ),
        )

        val msg = FormatUtils.buildSessionSummaryWhatsappMessage(student, project, session)
        assertTrue(msg.contains("Yth. Dr. Sari Wulandari,"))
        assertTrue(msg.contains("Raka Pratama (NIM: 21051204012"))
        assertTrue(msg.contains("Sistem Bimbingan Offline-First"))
        assertTrue(msg.contains("12 Mei 2026"))
        assertTrue(msg.contains("Tambahkan rujukan DOI Nature"))
        assertTrue(msg.contains("Sudah ditambahkan di halaman 14."))
        assertTrue(msg.contains("https://doi.org/10.1038/s41586-021-03292-x"))
        assertTrue(msg.contains(BimbinganConstants.APPROVAL_DISCLAIMER))
    }

    @Test
    fun `isDateInRange filters session dates inclusively`() {
        assertTrue(FormatUtils.isDateInRange("2026-05-10", "2026-05-01", "2026-05-31"))
        assertTrue(FormatUtils.isDateInRange("2026-05-01", "2026-05-01", "2026-05-31"))
        assertFalse(FormatUtils.isDateInRange("2026-04-30", "2026-05-01", "2026-05-31"))
        assertFalse(FormatUtils.isDateInRange("2026-06-01", "2026-05-01", "2026-05-31"))
    }

    @Test
    fun `sanitizeFileName removes unsafe characters`() {
        assertEquals(
            "kartu_bimbingan_210512_pembimbing_1",
            FormatUtils.sanitizeFileName("Kartu Bimbingan 210512 (Pembimbing 1)!"),
        )
    }
}
