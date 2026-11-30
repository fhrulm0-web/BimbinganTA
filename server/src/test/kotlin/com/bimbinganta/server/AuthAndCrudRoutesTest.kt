package com.bimbinganta.server

import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.MeResponse
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionResponse
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SessionsListResponse
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthAndCrudRoutesTest {

    @Test
    fun `auth register, duplicate rejection, login, and me endpoint`() = withTestServer { client ->
        val registerRes = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                AuthRegisterRequest(
                    email = "raka@campus.ac.id",
                    password = "password123",
                    fullName = "Raka Pratama",
                    nim = "220101042",
                    studyProgram = "Teknik Informatika",
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, registerRes.status)
        val auth = registerRes.body<AuthResponse>()
        assertTrue(auth.token.isNotBlank())
        assertEquals("raka@campus.ac.id", auth.student.email)

        // Duplicate email returns 409
        val dupRes = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                AuthRegisterRequest(
                    email = "RAKA@campus.ac.id",
                    password = "password123",
                    fullName = "Raka Duplicate",
                    nim = "220101043",
                    studyProgram = "Teknik Informatika",
                ),
            )
        }
        assertEquals(HttpStatusCode.Conflict, dupRes.status)

        // Wrong password returns 401
        val badLogin = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(AuthLoginRequest(email = "raka@campus.ac.id", password = "wrong"))
        }
        assertEquals(HttpStatusCode.Unauthorized, badLogin.status)

        // Valid login returns 200
        val loginRes = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(AuthLoginRequest(email = "raka@campus.ac.id", password = "password123"))
        }
        assertEquals(HttpStatusCode.OK, loginRes.status)
        val loggedIn = loginRes.body<AuthResponse>()
        assertEquals(auth.student.id, loggedIn.student.id)

        // /api/auth/me without token -> 401
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/auth/me").status)

        // /api/auth/me with token -> 200
        val meRes = client.get("/api/auth/me") { bearer(loggedIn.token) }
        assertEquals(HttpStatusCode.OK, meRes.status)
        assertEquals("220101042", meRes.body<MeResponse>().student.nim)
    }

    @Test
    fun `project, advisors, sessions, revisions CRUD, filters, stats, and tenant isolation`() = withTestServer { client ->
        val auth = client.registerStudent()
        val otherAuth = client.registerStudent(email = "other@student.ac.id", nim = "220101099")

        // Initially current project is null
        val emptyCurrent = client.get("/api/projects/current") { bearer(auth.token) }.body<ProjectCurrentResponse>()
        assertNull(emptyCurrent.project)

        // Create project with default chapters
        val projRes = client.post("/api/projects") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateProjectRequest(
                    title = "Optimasi Model Deteksi Berita Hoaks Berbahasa Indonesia",
                    academicYear = "2025/2026",
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, projRes.status)
        val project = projRes.body<ProjectResponse>().project
        assertEquals(BimbinganConstants.DEFAULT_CHAPTERS, project.chaptersConfig)

        // Update project title & custom chapter
        val updatedChapters = project.chaptersConfig + "Lampiran Kuesioner"
        val patchProj = client.patch("/api/projects/${project.id}") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(UpdateProjectRequest(title = "Judul Revisi Final", chaptersConfig = updatedChapters))
        }
        assertEquals(HttpStatusCode.OK, patchProj.status)
        assertEquals("Judul Revisi Final", patchProj.body<ProjectResponse>().project.title)

        // Other student cannot patch project -> 403
        val forbiddenPatch = client.patch("/api/projects/${project.id}") {
            bearer(otherAuth.token)
            contentType(ContentType.Application.Json)
            setBody(UpdateProjectRequest(title = "Hack"))
        }
        assertEquals(HttpStatusCode.Forbidden, forbiddenPatch.status)

        // Add Pembimbing 1 & Pembimbing 2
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

        val adv2 = client.post("/api/projects/${project.id}/advisors") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateAdvisorRequest(role = "Pembimbing 2", name = "Budi Santoso, M.T.", nidnNip = "0412058801"),
            )
        }.body<AdvisorResponse>().advisor

        // Patch advisor 2
        val patchedAdv2 = client.patch("/api/advisors/${adv2.id}") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(UpdateAdvisorRequest(name = "Dr. Budi Santoso, M.T."))
        }.body<AdvisorResponse>().advisor
        assertEquals("Dr. Budi Santoso, M.T.", patchedAdv2.name)

        // Create two sessions (one per advisor)
        val s1 = client.post("/api/projects/${project.id}/sessions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateSessionRequest(
                    advisorId = adv1.id,
                    sessionDate = "2026-03-10",
                    method = SessionMethod.OFFLINE,
                    chapterFocus = "Bab 2 Tinjauan Pustaka",
                    summaryNotes = "Perkuat kajian literatur 5 tahun terakhir.",
                ),
            )
        }.body<SessionResponse>().session
        assertEquals(ApprovalStatus.DRAFT, s1.approvalStatus)
        assertEquals("Dr. Sari Wijaya, M.Kom.", s1.advisorName)

        val s2 = client.post("/api/projects/${project.id}/sessions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateSessionRequest(
                    advisorId = adv2.id,
                    sessionDate = "2026-03-12",
                    method = SessionMethod.ONLINE,
                    chapterFocus = "Bab 3 Metodologi Penelitian",
                    summaryNotes = "Tambahkan diagram alur eksperimen.",
                ),
            )
        }.body<SessionResponse>().session

        // Patch session 1
        val patchedS1 = client.patch("/api/sessions/${s1.id}") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(UpdateSessionRequest(method = SessionMethod.ASYNC))
        }.body<SessionResponse>().session
        assertEquals(SessionMethod.ASYNC, patchedS1.method)

        // Add revisions to session 1
        val rev1 = client.post("/api/sessions/${s1.id}/revisions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateRevisionRequest(
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Tambahkan minimal 3 jurnal Q1/Q2 terbaru",
                    priority = RevisionPriority.HIGH,
                    status = RevisionStatus.IN_PROGRESS,
                ),
            )
        }.body<RevisionResponse>().revision

        val rev2 = client.post("/api/sessions/${s1.id}/revisions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateRevisionRequest(
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Perbaiki tabel perbandingan penelitian terdahulu",
                    priority = RevisionPriority.MEDIUM,
                    status = RevisionStatus.NOT_STARTED,
                ),
            )
        }.body<RevisionResponse>().revision

        // Update rev1 -> Selesai with progress note
        val updatedRev1 = client.patch("/api/revisions/${rev1.id}") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                UpdateRevisionRequest(
                    status = RevisionStatus.COMPLETED,
                    studentProgressNote = "Sudah ditambahkan 4 jurnal Crossref 2022-2025 pada subbab 2.2.",
                ),
            )
        }.body<RevisionResponse>().revision
        assertEquals(RevisionStatus.COMPLETED, updatedRev1.status)
        assertNotNull(updatedRev1.studentProgressNote)

        // Filter sessions by advisor_id
        val byAdv1 = client.get("/api/projects/${project.id}/sessions?advisor_id=${adv1.id}") {
            bearer(auth.token)
        }.body<SessionsListResponse>()
        assertEquals(1, byAdv1.sessions.size)
        assertEquals(s1.id, byAdv1.sessions.first().id)
        assertEquals(2, byAdv1.sessions.first().revisions.size)

        // Filter sessions by chapter
        val byChapter = client.get("/api/projects/${project.id}/sessions?chapter=Bab+3+Metodologi+Penelitian") {
            bearer(auth.token)
        }.body<SessionsListResponse>()
        assertEquals(1, byChapter.sessions.size)
        assertEquals(s2.id, byChapter.sessions.first().id)

        // Verify project stats
        val current = client.get("/api/projects/current") { bearer(auth.token) }.body<ProjectCurrentResponse>()
        assertEquals(2, current.advisors.size)
        assertEquals(2, current.stats.totalSessions)
        assertEquals(2, current.stats.totalRevisions)
        assertEquals(1, current.stats.completedRevisions)
        val bab2Stats = current.stats.byChapter.first { it.chapter == "Bab 2 Tinjauan Pustaka" }
        assertEquals(2, bab2Stats.total)
        assertEquals(1, bab2Stats.completed)
        assertEquals(50, bab2Stats.percentage)

        // Delete revision 2, session 2, advisor 2
        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/revisions/${rev2.id}") {
                bearer(auth.token)
            }.status,
        )
        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/sessions/${s2.id}") {
                bearer(auth.token)
            }.status,
        )
        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/advisors/${adv2.id}") {
                bearer(auth.token)
            }.status,
        )
    }
}
