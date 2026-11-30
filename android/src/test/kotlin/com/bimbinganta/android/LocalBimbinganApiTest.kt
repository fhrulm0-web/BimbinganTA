package com.bimbinganta.android

import com.bimbinganta.android.data.ApiException
import com.bimbinganta.android.data.CrossrefDirectClient
import com.bimbinganta.android.data.InMemoryBimbinganStore
import com.bimbinganta.android.data.LocalBimbinganApi
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LocalBimbinganApiTest {

    private fun createApi(): LocalBimbinganApi {
        val store = InMemoryBimbinganStore()
        val crossref = CrossrefDirectClient(store, MockEngine { respond("", HttpStatusCode.NotFound) })
        return LocalBimbinganApi(store, crossref, UnconfinedTestDispatcher())
    }

    @Test
    fun `offline CRUD flow, duplicate DOI 409 check, and advisor decision revision sync`() = runTest {
        val api = createApi()

        val student = api.createStudent("Raka Pratama", "21051204012", "Teknik Informatika")
        assertEquals("21051204012@mahasiswa.local", student.email)

        val project = api.createProject(
            student.id,
            CreateProjectRequest("Aplikasi Skripsi Offline", "2025/2026"),
        )
        val advisor = api.createAdvisor(
            project.id,
            CreateAdvisorRequest(BimbinganConstants.ADVISOR_ROLE_1, "Dr. Sari Wulandari", "19800101"),
        )
        val session = api.createSession(
            project.id,
            CreateSessionRequest(
                advisorId = advisor.id,
                sessionDate = "2026-05-12",
                method = SessionMethod.OFFLINE,
                chapterFocus = "Bab 2 Tinjauan Pustaka",
                summaryNotes = "Perbaiki sitasi dan tambahkan rujukan jurnal.",
            ),
        )
        val revCompleted = api.createRevision(
            session.id,
            CreateRevisionRequest(
                chapter = "Bab 2 Tinjauan Pustaka",
                description = "Tambahkan 2 jurnal Crossref",
                priority = RevisionPriority.HIGH,
                status = RevisionStatus.COMPLETED,
                studentProgressNote = "Sudah ditambahkan.",
            ),
        )
        val revInProgress = api.createRevision(
            session.id,
            CreateRevisionRequest(
                chapter = "Bab 2 Tinjauan Pustaka",
                description = "Rapikan tabel matriks",
                priority = RevisionPriority.MEDIUM,
                status = RevisionStatus.IN_PROGRESS,
            ),
        )

        // Save reference and verify duplicate DOI throws 409
        val ref = api.createReference(
            project.id,
            CreateReferenceRequest(doi = "https://doi.org/10.1038/s41586-021-03292-x", title = "AlphaFold"),
        )
        assertEquals("10.1038/s41586-021-03292-x", ref.doi)
        val dup = assertFailsWith<ApiException> {
            api.createReference(
                project.id,
                CreateReferenceRequest(doi = "doi:10.1038/S41586-021-03292-X", title = "Duplicate"),
            )
        }
        assertEquals(409, dup.statusCode)

        // Link reference to revision
        api.linkReferenceToRevision(revCompleted.id, LinkReferenceRequest(ref.id))
        val refsAfterLink = api.getReferences(project.id)
        assertEquals(listOf(revCompleted.id), refsAfterLink.first().linkedRevisionIds)

        // NEEDS_REVISION without advisor note rejected
        val emptyNoteErr = assertFailsWith<ApiException> {
            api.recordSessionDecision(session.id, ApprovalStatus.NEEDS_REVISION, "   ")
        }
        assertEquals(400, emptyNoteErr.statusCode)

        // NEEDS_REVISION with note syncs COMPLETED revision to NEEDS_REWORK
        val afterNeedsRev = api.recordSessionDecision(
            session.id,
            ApprovalStatus.NEEDS_REVISION,
            "Lengkapi pembahasan hasil uji.",
        )
        assertEquals(ApprovalStatus.NEEDS_REVISION, afterNeedsRev.approvalStatus)
        assertEquals("Lengkapi pembahasan hasil uji.", afterNeedsRev.latestApproval?.advisorNote)
        assertEquals(
            RevisionStatus.NEEDS_REWORK,
            afterNeedsRev.revisions.first { it.id == revCompleted.id }.status,
        )
        assertEquals(
            RevisionStatus.IN_PROGRESS,
            afterNeedsRev.revisions.first { it.id == revInProgress.id }.status,
        )

        // Mark completed again and record ACC -> syncs COMPLETED revision to ACCEPTED
        api.updateRevision(
            revCompleted.id,
            com.bimbinganta.shared.model.UpdateRevisionRequest(status = RevisionStatus.COMPLETED),
        )
        val afterAcc = api.recordSessionDecision(session.id, ApprovalStatus.APPROVED, "Sudah mantap!")
        assertEquals(ApprovalStatus.APPROVED, afterAcc.approvalStatus)
        assertEquals(
            RevisionStatus.ACCEPTED,
            afterAcc.revisions.first { it.id == revCompleted.id }.status,
        )
    }

    @Test
    fun `seedDemoData populates full Indonesian student workspace`() = runTest {
        val api = createApi()
        val demoStudent = api.seedDemoData()
        val current = api.getCurrentProject(demoStudent.id)
        assertNotNull(current.project)
        assertEquals(2, current.advisors.size)
        assertEquals(3, current.stats.totalSessions)
        assertTrue(api.getReferences(current.project!!.id).size >= 2)
    }
}
