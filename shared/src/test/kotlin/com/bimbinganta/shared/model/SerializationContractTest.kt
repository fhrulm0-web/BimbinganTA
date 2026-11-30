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
    fun `DTOs serialize with snake_case wire names and round-trip cleanly`() {
        val req = AuthRegisterRequest(
            email = "raka@kampus.ac.id",
            password = "secret",
            fullName = "Raka Pratama",
            nim = "210123456",
            studyProgram = "Teknik Informatika",
        )
        val encoded = json.encodeToString(req)
        assertTrue(encoded.contains("\"full_name\":\"Raka Pratama\""))
        assertTrue(encoded.contains("\"study_program\":\"Teknik Informatika\""))
        assertEquals(req, json.decodeFromString<AuthRegisterRequest>(encoded))

        val reviewReq = SubmitReviewRequest(
            decision = ReviewDecision.REQUEST_REVISION,
            advisorNote = "Tambahkan rujukan jurnal 5 tahun terakhir pada Bab 2.",
            pin = "1234",
        )
        val reviewJson = json.encodeToString(reviewReq)
        assertTrue(reviewJson.contains("\"decision\":\"Minta Perbaikan\""))
        assertTrue(reviewJson.contains("\"advisor_note\""))
        assertEquals(reviewReq, json.decodeFromString<SubmitReviewRequest>(reviewJson))
    }
}
