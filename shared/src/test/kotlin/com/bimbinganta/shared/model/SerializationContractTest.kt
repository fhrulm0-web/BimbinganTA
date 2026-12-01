package com.bimbinganta.shared.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SerializationContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `enums serialize to exact PRD Indonesian labels`() {
        assertEquals("\"Draft Mahasiswa\"", json.encodeToString(ApprovalStatus.DRAFT))
        assertEquals("\"Menunggu Konfirmasi Dosen\"", json.encodeToString(ApprovalStatus.WAITING))
        assertEquals("\"Perlu Perbaikan\"", json.encodeToString(ApprovalStatus.NEEDS_REVISION))
        assertEquals("\"Diterima (ACC)\"", json.encodeToString(ApprovalStatus.APPROVED))

        assertEquals("\"Tinggi\"", json.encodeToString(RevisionPriority.HIGH))
        assertEquals("\"Belum Dikerjakan\"", json.encodeToString(RevisionStatus.NOT_STARTED))
        assertEquals("\"Perlu Perbaikan Ulang\"", json.encodeToString(RevisionStatus.NEEDS_REWORK))
        assertEquals("\"Asinkron/Chat\"", json.encodeToString(SessionMethod.ASYNC))
        assertEquals("\"Minta Perbaikan\"", json.encodeToString(ReviewDecision.REQUEST_REVISION))
    }

    @Test
    fun `active DTOs serialize with snake_case wire names and round-trip cleanly`() {
        val student = StudentDto(
            id = "s-1",
            email = "raka@kampus.ac.id",
            fullName = "Raka Pratama",
            nim = "210123456",
            studyProgram = "Teknik Informatika",
        )
        val studentJson = json.encodeToString(student)
        assertTrue(studentJson.contains("\"full_name\":\"Raka Pratama\""))
        assertTrue(studentJson.contains("\"study_program\":\"Teknik Informatika\""))
        assertEquals(student, json.decodeFromString<StudentDto>(studentJson))

        val log = ApprovalLogDto(
            id = "log-1",
            decision = ReviewDecision.REQUEST_REVISION,
            advisorNote = "Tambahkan rujukan jurnal 5 tahun terakhir pada Bab 2.",
            decidedAt = "2026-05-12T10:00:00Z",
        )
        val logJson = json.encodeToString(log)
        assertTrue(logJson.contains("\"decision\":\"Minta Perbaikan\""))
        assertTrue(logJson.contains("\"advisor_note\""))
        assertEquals(log, json.decodeFromString<ApprovalLogDto>(logJson))
    }
}
