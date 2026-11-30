package com.bimbinganta.server

import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SubmitReviewRequest
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import org.openpdf.text.pdf.PdfReader
import org.openpdf.text.pdf.parser.PdfTextExtractor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PdfExportTest {

    @Test
    fun `pdf export returns valid PDF with student header, advisor NIP, sessions, wet signature block, and disclaimer`() =
        withTestServer { client ->
            val auth = client.registerStudent(
                fullName = "Raka Pratama",
                nim = "220101042",
                studyProgram = "Teknik Informatika",
            )
            val project = client.post("/api/projects") {
                bearer(auth.token)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateProjectRequest(
                        title = "Analisis Sentimen Layanan Akademik Kampus",
                        academicYear = "2025/2026",
                    ),
                )
            }.body<ProjectResponse>().project

            val adv1 = client.post("/api/projects/${project.id}/advisors") {
                bearer(auth.token)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateAdvisorRequest(
                        role = "Pembimbing 1",
                        name = "Dr. Sari Wijaya, M.Kom.",
                        nidnNip = "198001012005012001",
                    ),
                )
            }.body<AdvisorResponse>().advisor

            val session = client.post("/api/projects/${project.id}/sessions") {
                bearer(auth.token)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateSessionRequest(
                        advisorId = adv1.id,
                        sessionDate = "2026-03-15",
                        method = SessionMethod.OFFLINE,
                        chapterFocus = "Bab 1 Pendahuluan",
                        summaryNotes = "Perjelas rumusan masalah dan batasan penelitian.",
                    ),
                )
            }.body<SessionResponse>().session

            client.post("/api/sessions/${session.id}/revisions") {
                bearer(auth.token)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRevisionRequest(
                        chapter = "Bab 1 Pendahuluan",
                        description = "Perbaiki tujuan penelitian agar terukur",
                        priority = RevisionPriority.HIGH,
                        status = RevisionStatus.COMPLETED,
                    ),
                )
            }

            // Approve session via magic link so ACC status appears in PDF
            val link = client.post("/api/sessions/${session.id}/approval-links") {
                bearer(auth.token)
                contentType(ContentType.Application.Json)
                setBody(CreateApprovalLinkRequest(expiresInDays = 7))
            }.body<CreateApprovalLinkResponse>()

            client.post("/api/review/${link.token}") {
                contentType(ContentType.Application.Json)
                setBody(SubmitReviewRequest(decision = ReviewDecision.ACC, advisorNote = "Sudah sesuai"))
            }

            // Export PDF filtered by advisor_id & date range
            val pdfRes = client.get(
                "/api/projects/${project.id}/export/pdf?advisor_id=${adv1.id}&from=2026-03-01&to=2026-03-31",
            ) {
                bearer(auth.token)
            }
            assertEquals(HttpStatusCode.OK, pdfRes.status)
            assertEquals(ContentType.Application.Pdf, pdfRes.contentType()?.withoutParameters())
            assertTrue(pdfRes.headers[HttpHeaders.ContentDisposition]?.contains(".pdf") == true)

            val bytes = pdfRes.readRawBytes()
            assertTrue(bytes.size > 1000, "PDF should be non-trivial size")
            val header = bytes.copyOfRange(0, 5).decodeToString()
            assertEquals("%PDF-", header)

            // Parse text from PDF to verify content integrity
            val reader = PdfReader(bytes)
            val fullText = buildString {
                val extractor = PdfTextExtractor(reader)
                for (page in 1..reader.numberOfPages) {
                    append(extractor.getTextFromPage(page))
                    append("\n")
                }
            }
            reader.close()

            assertTrue(fullText.contains("KARTU KENDALI BIMBINGAN"))
            assertTrue(fullText.contains("Raka Pratama"))
            assertTrue(fullText.contains("220101042"))
            assertTrue(fullText.contains("Analisis Sentimen Layanan Akademik Kampus"))
            assertTrue(fullText.contains("Dr. Sari Wijaya, M.Kom."))
            assertTrue(fullText.contains("198001012005012001"))
            assertTrue(fullText.contains("Bab 1 Pendahuluan"))
            assertTrue(fullText.contains("Diterima (ACC)"))
            assertTrue(fullText.contains("Tanda Tangan Basah"))
            assertTrue(fullText.contains("bukan pengganti tanda tangan resmi"))
            assertTrue(fullText.contains(BimbinganConstants.APPROVAL_DISCLAIMER.take(35)))
        }
}
