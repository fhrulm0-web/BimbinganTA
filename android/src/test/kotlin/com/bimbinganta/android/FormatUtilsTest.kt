package com.bimbinganta.android

import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.JournalAuthorDto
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
    fun `buildFallbackWhatsappTemplate includes disclaimer, advisor, student, and optional PIN`() {
        val msg = FormatUtils.buildFallbackWhatsappTemplate(
            advisorName = "Dr. Sari Wulandari",
            studentName = "Raka Pratama",
            studentNim = "21051204012",
            chapterFocus = "Bab 2 Tinjauan Pustaka",
            sessionDate = "2026-05-12",
            reviewUrl = "http://10.0.2.2:8080/review/abc123",
            pin = "4821",
        )
        assertTrue(msg.contains("Yth. Dr. Sari Wulandari,"))
        assertTrue(msg.contains("Raka Pratama (NIM: 21051204012)"))
        assertTrue(msg.contains("12 Mei 2026"))
        assertTrue(msg.contains("http://10.0.2.2:8080/review/abc123"))
        assertTrue(msg.contains("PIN Akses: 4821"))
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
