package com.bimbinganta.server

import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.ApprovalLinksListResponse
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.ReferenceResponse
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.ReviewResponse
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionResponse
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SessionsListResponse
import com.bimbinganta.shared.model.SubmitReviewRequest
import com.bimbinganta.shared.model.SubmitReviewResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.parameters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MagicLinkAndHtmlReviewTest {

    private data class SeedData(
        val token: String,
        val projectId: String,
        val sessionId: String,
        val doneRevId: String,
        val wipRevId: String,
    )

    private suspend fun seedSessionWithRevisions(client: HttpClient): SeedData {
        val auth = client.registerStudent()
        val project = client.post("/api/projects") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(CreateProjectRequest(title = "Sistem Deteksi Hoaks", academicYear = "2025/2026"))
        }.body<ProjectResponse>().project

        val advisor = client.post("/api/projects/${project.id}/advisors") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(CreateAdvisorRequest(role = "Pembimbing 1", name = "Dr. Sari Wijaya", nidnNip = "19800101"))
        }.body<AdvisorResponse>().advisor

        val session = client.post("/api/projects/${project.id}/sessions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateSessionRequest(
                    advisorId = advisor.id,
                    sessionDate = "2026-03-18",
                    method = SessionMethod.OFFLINE,
                    chapterFocus = "Bab 2 Tinjauan Pustaka",
                    summaryNotes = "Rapikan tinjauan pustaka dan sitasi DOI.",
                ),
            )
        }.body<SessionResponse>().session

        val doneRev = client.post("/api/sessions/${session.id}/revisions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateRevisionRequest(
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Tambahkan rujukan jurnal Transformer",
                    priority = RevisionPriority.HIGH,
                    status = RevisionStatus.COMPLETED,
                    studentProgressNote = "Sudah ditambahkan di paragraf 3 subbab 2.1.",
                ),
            )
        }.body<RevisionResponse>().revision

        val wipRev = client.post("/api/sessions/${session.id}/revisions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateRevisionRequest(
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Lengkapi tabel kerangka teori",
                    priority = RevisionPriority.LOW,
                    status = RevisionStatus.IN_PROGRESS,
                ),
            )
        }.body<RevisionResponse>().revision

        val ref = client.post("/api/projects/${project.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateReferenceRequest(
                    doi = "10.1038/s41586-021-03292-x",
                    title = "Highly accurate protein structure prediction with AlphaFold",
                    authors = listOf(JournalAuthorDto(given = "John", family = "Jumper")),
                    containerTitle = "Nature",
                    publishedYear = 2021,
                ),
            )
        }.body<ReferenceResponse>().reference

        client.post("/api/revisions/${doneRev.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(LinkReferenceRequest(journalReferenceId = ref.id))
        }

        return SeedData(auth.token, project.id, session.id, doneRev.id, wipRev.id)
    }

    @Test
    fun `magic link PIN rate limiting locks after 5 failed attempts in 15 minutes`() = withTestServer { client ->
        val seed = seedSessionWithRevisions(client)

        val linkRes = client.post("/api/sessions/${seed.sessionId}/approval-links") {
            bearer(seed.token)
            contentType(ContentType.Application.Json)
            setBody(CreateApprovalLinkRequest(expiresInDays = 7, pin = "4829"))
        }
        assertEquals(HttpStatusCode.Created, linkRes.status)
        val created = linkRes.body<CreateApprovalLinkResponse>()
        assertTrue(created.token.length >= 40) // 256-bit base64url is 43 chars
        assertTrue(created.link.hasPin)
        assertTrue(created.whatsappTemplate.contains("Dr. Sari Wijaya"))
        assertTrue(created.whatsappTemplate.contains(created.reviewUrl))

        // GET without PIN returns requiresPin = true and hides revisions
        val lockedReview = client.get("/api/review/${created.token}").body<ReviewResponse>()
        assertTrue(lockedReview.meta.requiresPin)
        assertTrue(lockedReview.revisions.isEmpty())

        // 4 failed PIN attempts -> 401
        repeat(4) {
            val res = client.get("/api/review/${created.token}?pin=0000")
            assertEquals(HttpStatusCode.Unauthorized, res.status)
        }

        // 5th failed PIN attempt -> 429 Too Many Requests
        val fifthAttempt = client.get("/api/review/${created.token}?pin=0000")
        assertEquals(HttpStatusCode.TooManyRequests, fifthAttempt.status)

        // 6th attempt even with CORRECT PIN is still rate-limited -> 429
        val blockedEvenCorrect = client.get("/api/review/${created.token}?pin=4829")
        assertEquals(HttpStatusCode.TooManyRequests, blockedEvenCorrect.status)
    }

    @Test
    fun `magic link mandatory advisor_note for Minta Perbaikan, one-time lock, and revoke`() = withTestServer { client ->
        val seed = seedSessionWithRevisions(client)

        val created = client.post("/api/sessions/${seed.sessionId}/approval-links") {
            bearer(seed.token)
            contentType(ContentType.Application.Json)
            setBody(CreateApprovalLinkRequest(expiresInDays = 3, pin = "1234"))
        }.body<CreateApprovalLinkResponse>()

        // GET with correct PIN exposes revisions & linked DOI journal
        val unlocked = client.get("/api/review/${created.token}?pin=1234").body<ReviewResponse>()
        assertEquals(2, unlocked.revisions.size)
        assertEquals(1, unlocked.revisions.first { it.id == seed.doneRevId }.references.size)
        assertEquals(BimbinganConstants.APPROVAL_DISCLAIMER, unlocked.disclaimer)

        // Submitting Minta Perbaikan without advisor_note -> 400
        val missingNote = client.post("/api/review/${created.token}") {
            contentType(ContentType.Application.Json)
            setBody(
                SubmitReviewRequest(decision = ReviewDecision.REQUEST_REVISION, advisorNote = "   ", pin = "1234"),
            )
        }
        assertEquals(HttpStatusCode.BadRequest, missingNote.status)

        // Submitting Minta Perbaikan WITH advisor_note -> 200
        val decisionRes = client.post("/api/review/${created.token}") {
            contentType(ContentType.Application.Json)
            setBody(
                SubmitReviewRequest(
                    decision = ReviewDecision.REQUEST_REVISION,
                    advisorNote = "Tambahkan analisis komparatif metode pada Bab 2.",
                    pin = "1234",
                ),
            )
        }
        assertEquals(HttpStatusCode.OK, decisionRes.status)
        val submitted = decisionRes.body<SubmitReviewResponse>()
        assertEquals(ApprovalStatus.NEEDS_REVISION, submitted.approvalStatus)
        assertEquals(ReviewDecision.REQUEST_REVISION, submitted.log.decision)

        // One-time decision lock -> second POST returns 409 Conflict
        val secondSubmit = client.post("/api/review/${created.token}") {
            contentType(ContentType.Application.Json)
            setBody(SubmitReviewRequest(decision = ReviewDecision.ACC, pin = "1234"))
        }
        assertEquals(HttpStatusCode.Conflict, secondSubmit.status)

        // Verify Selesai revision became Perlu Perbaikan Ulang while Sedang Dikerjakan stayed unchanged
        val sessions = client.get("/api/projects/${seed.projectId}/sessions") {
            bearer(seed.token)
        }.body<SessionsListResponse>().sessions
        val updatedSession = sessions.first { it.id == seed.sessionId }
        assertEquals(ApprovalStatus.NEEDS_REVISION, updatedSession.approvalStatus)
        assertNotNull(updatedSession.latestApproval)
        assertEquals(
            RevisionStatus.NEEDS_REWORK,
            updatedSession.revisions.first { it.id == seed.doneRevId }.status,
        )
        assertEquals(
            RevisionStatus.IN_PROGRESS,
            updatedSession.revisions.first { it.id == seed.wipRevId }.status,
        )

        // Create a second link and revoke it
        val secondLink = client.post("/api/sessions/${seed.sessionId}/approval-links") {
            bearer(seed.token)
            contentType(ContentType.Application.Json)
            setBody(CreateApprovalLinkRequest(expiresInDays = 7))
        }.body<CreateApprovalLinkResponse>()

        val linksList = client.get("/api/sessions/${seed.sessionId}/approval-links") {
            bearer(seed.token)
        }.body<ApprovalLinksListResponse>()
        assertEquals(2, linksList.links.size)

        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/approval-links/${secondLink.link.id}") { bearer(seed.token) }.status,
        )

        val revokedPost = client.post("/api/review/${secondLink.token}") {
            contentType(ContentType.Application.Json)
            setBody(SubmitReviewRequest(decision = ReviewDecision.ACC))
        }
        assertEquals(HttpStatusCode.Gone, revokedPost.status)
    }

    @Test
    fun `mobile-first HTML page renders review details, disclaimer, and processes ACC decision`() = withTestServer { client ->
        val seed = seedSessionWithRevisions(client)

        val created = client.post("/api/sessions/${seed.sessionId}/approval-links") {
            bearer(seed.token)
            contentType(ContentType.Application.Json)
            setBody(CreateApprovalLinkRequest(expiresInDays = 7))
        }.body<CreateApprovalLinkResponse>()
        assertFalse(created.link.hasPin)

        // GET /review/{token} renders mobile-first HTML page
        val htmlRes = client.get("/review/${created.token}")
        assertEquals(HttpStatusCode.OK, htmlRes.status)
        assertTrue(htmlRes.contentType()?.match(ContentType.Text.Html) == true)
        val html = htmlRes.bodyAsText()
        assertTrue(html.contains("viewport"))
        assertTrue(html.contains("Raka Pratama"))
        assertTrue(html.contains("Sistem Deteksi Hoaks"))
        assertTrue(html.contains("Dr. Sari Wijaya"))
        assertTrue(html.contains("10.1038/s41586-021-03292-x"))
        assertTrue(html.contains("Terima / ACC (Sudah Sesuai)"))
        assertTrue(html.contains("Minta Perbaikan"))
        assertTrue(html.contains(BimbinganConstants.APPROVAL_DISCLAIMER))

        // POST /review/{token} submits ACC via HTML form
        val postHtmlRes = client.submitForm(
            url = "/review/${created.token}",
            formParameters = parameters {
                append("action", "decide")
                append("decision", ReviewDecision.ACC.label)
                append("advisor_note", "Lanjut ke Bab 3.")
            },
        )
        assertEquals(HttpStatusCode.OK, postHtmlRes.status)
        val confirmedHtml = postHtmlRes.bodyAsText()
        assertTrue(confirmedHtml.contains("Konfirmasi progres ACC telah tercatat"))
        assertTrue(confirmedHtml.contains("Lanjut ke Bab 3."))

        // Verify session & Selesai revision transitioned to ACC / Diterima
        val sessions = client.get("/api/projects/${seed.projectId}/sessions") {
            bearer(seed.token)
        }.body<SessionsListResponse>().sessions
        val session = sessions.first { it.id == seed.sessionId }
        assertEquals(ApprovalStatus.APPROVED, session.approvalStatus)
        assertEquals(RevisionStatus.ACCEPTED, session.revisions.first { it.id == seed.doneRevId }.status)
        assertEquals(RevisionStatus.IN_PROGRESS, session.revisions.first { it.id == seed.wipRevId }.status)
    }
}
