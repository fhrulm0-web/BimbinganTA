package com.bimbinganta.android

import com.bimbinganta.android.data.ApiException
import com.bimbinganta.android.data.BimbinganApi
import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.android.data.LocalPdfGenerator
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfResult
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalTab
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MagicLinkViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ProjectStatsDto
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AuthViewModel validates inputs and logs in student`() = runTest(testDispatcher) {
        val prefs = InMemorySessionPreferences()
        val fakeApi = FakeBimbinganApi()
        val repo = BimbinganRepository(fakeApi, prefs)
        val vm = AuthViewModel(repo)
        advanceUntilIdle()

        assertNull(vm.uiState.value.student)

        // Invalid email validation
        vm.login("bukan-email", "123456")
        assertNotNull(vm.uiState.value.errorMessage)

        // Valid login
        vm.login("raka@kampus.ac.id", "rahasia123")
        advanceUntilIdle()

        assertEquals("Raka Pratama", vm.uiState.value.student?.fullName)
        assertEquals("fake-jwt", prefs.getToken())
        assertNull(vm.uiState.value.errorMessage)

        // Logout clears token & student
        vm.logout()
        advanceUntilIdle()
        assertNull(vm.uiState.value.student)
        assertNull(prefs.getToken())
    }

    @Test
    fun `MainWorkspaceViewModel filters sessions and high priority pending revisions`() = runTest(testDispatcher) {
        val repo = BimbinganRepository(FakeBimbinganApi(), InMemorySessionPreferences("tok"))
        val vm = MainWorkspaceViewModel(repo)

        vm.loadWorkspace()
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.sessions.size)
        assertEquals(1, vm.uiState.value.highPriorityPendingRevisions.size)

        // Filter by Advisor 1
        vm.setSessionFilters(advisorId = "adv-1")
        assertEquals(1, vm.uiState.value.filteredSessions.size)
        assertEquals("ses-1", vm.uiState.value.filteredSessions.first().id)

        // Filter by ACC status
        vm.clearSessionFilters()
        vm.setSessionFilters(status = ApprovalStatus.APPROVED)
        assertEquals(1, vm.uiState.value.filteredSessions.size)
        assertEquals("ses-2", vm.uiState.value.filteredSessions.first().id)

        // Filter revisions by priority HIGH
        vm.setRevisionFilters(priority = RevisionPriority.HIGH)
        assertEquals(1, vm.uiState.value.filteredRevisions.size)
    }

    @Test
    fun `MagicLinkViewModel validates optional PIN, creates link, and revokes link`() = runTest(testDispatcher) {
        val fakeApi = FakeBimbinganApi()
        val repo = BimbinganRepository(fakeApi, InMemorySessionPreferences("tok"))
        val vm = MagicLinkViewModel(repo)

        // Default expiry is 7 days
        assertEquals(7, vm.uiState.value.selectedExpiryDays)
        vm.selectExpiryDays(14)
        assertEquals(14, vm.uiState.value.selectedExpiryDays)

        // Too short PIN rejected
        vm.updatePinInput("12")
        vm.createLink("ses-1")
        assertNotNull(vm.uiState.value.pinError)

        // Valid 4-digit PIN succeeds
        vm.updatePinInput("4821")
        vm.createLink("ses-1")
        advanceUntilIdle()

        assertNull(vm.uiState.value.pinError)
        assertNotNull(vm.uiState.value.generatedLink)
        assertEquals(1, vm.uiState.value.links.size)
        assertFalse(vm.uiState.value.links.first().isRevoked)

        // Revoke link marks it revoked
        val linkId = vm.uiState.value.links.first().id
        vm.revokeLink("ses-1", linkId)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.links.first().isRevoked)
    }

    @Test
    fun `JournalsViewModel normalizes DOI, handles duplicate 409 gracefully, and formats citations`() = runTest(testDispatcher) {
        val fakeApi = FakeBimbinganApi()
        val repo = BimbinganRepository(fakeApi, InMemorySessionPreferences("tok"))
        val vm = JournalsViewModel(repo)

        vm.updateDoiQuery("https://doi.org/10.1038/s41586-021-03292-x")
        assertEquals("10.1038/s41586-021-03292-x", vm.uiState.value.normalizedDoiPreview)

        vm.searchByDoi()
        advanceUntilIdle()
        assertEquals("crossref", vm.uiState.value.lookupSource)
        assertEquals(1, vm.uiState.value.lookupItems.size)

        // Save first time
        val work = vm.uiState.value.lookupItems.first()
        vm.saveCrossrefWork("proj-1", work)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.references.size)

        // Save duplicate shows friendly info message rather than crashing
        vm.saveCrossrefWork("proj-1", work)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.infoMessage?.contains("sudah tersimpan") == true)

        // CitationFormatter APA 7th & IEEE
        val ref = vm.uiState.value.references.first()
        val apa = vm.formatApa7(ref)
        val ieee = vm.formatIeee(ref)
        assertTrue(apa.contains("Lovelace, A."))
        assertTrue(apa.contains("https://doi.org/10.1038/s41586-021-03292-x"))
        assertTrue(ieee.contains("A. Lovelace"))
        assertTrue(ieee.contains("doi: 10.1038/s41586-021-03292-x"))

        // Manual reference fallback
        vm.saveManualReference(
            projectId = "proj-1",
            title = "Metodologi Penelitian Skripsi",
            authorsRaw = "Sugiyono",
            containerTitle = "Alfabeta",
            yearRaw = "2023",
            doiRaw = "",
        )
        advanceUntilIdle()
        assertEquals(JournalTab.LIBRARY, vm.uiState.value.activeTab)
        assertEquals(2, vm.uiState.value.references.size)
    }

    @Test
    fun `ExportPdfViewModel falls back to local PdfGenerator when server export fails`() = runTest(testDispatcher) {
        val fakeApi = FakeBimbinganApi(failPdfDownload = true)
        val repo = BimbinganRepository(fakeApi, InMemorySessionPreferences("tok"))
        val fakeLocalPdf = object : LocalPdfGenerator {
            override fun generateControlCardPdf(
                student: StudentDto,
                project: ThesisProjectDto,
                advisor: AdvisorDto?,
                sessions: List<SupervisionSessionDto>,
                fromDate: String?,
                toDate: String?,
            ): ByteArray = "%PDF-1.4\nLOCAL-FALLBACK".toByteArray()
        }
        val vm = ExportPdfViewModel(repo, fakeLocalPdf)
        var captured: ExportPdfResult? = null

        vm.selectAdvisor("adv-1")
        vm.exportPdf(
            student = fakeApi.student,
            project = fakeApi.project,
            advisors = fakeApi.advisors,
            allSessions = fakeApi.sessions,
            onPdfReady = { captured = it },
        )
        advanceUntilIdle()

        val result = assertNotNull(captured)
        assertTrue(result.usedLocalFallback)
        assertTrue(result.bytes.decodeToString().startsWith("%PDF-1.4"))
    }
}

private class FakeBimbinganApi(private val failPdfDownload: Boolean = false) : BimbinganApi {

    val student = StudentDto(
        id = "stu-1",
        email = "raka@kampus.ac.id",
        fullName = "Raka Pratama",
        nim = "21051204012",
        studyProgram = "Teknik Informatika",
    )

    val project = ThesisProjectDto(
        id = "proj-1",
        studentId = student.id,
        title = "Optimasi Klasifikasi Teks Akademik Menggunakan Transformer",
        academicYear = "2025/2026",
        chaptersConfig = BimbinganConstants.DEFAULT_CHAPTERS,
    )

    val advisors = mutableListOf(
        AdvisorDto("adv-1", project.id, BimbinganConstants.ADVISOR_ROLE_1, "Dr. Sari Wulandari", "19800101"),
        AdvisorDto("adv-2", project.id, BimbinganConstants.ADVISOR_ROLE_2, "Ir. Budi Santoso, M.T.", "19850202"),
    )

    val sessions = mutableListOf(
        SupervisionSessionDto(
            id = "ses-1",
            projectId = project.id,
            advisorId = "adv-1",
            advisorName = "Dr. Sari Wulandari",
            advisorRole = BimbinganConstants.ADVISOR_ROLE_1,
            sessionDate = "2026-05-10",
            method = SessionMethod.ONLINE,
            chapterFocus = "Bab 2 Tinjauan Pustaka",
            summaryNotes = "Perkuat tinjauan pustaka dengan jurnal DOI terbaru.",
            approvalStatus = ApprovalStatus.DRAFT,
            revisions = listOf(
                RevisionItemDto(
                    id = "rev-1",
                    sessionId = "ses-1",
                    chapter = "Bab 2 Tinjauan Pustaka",
                    description = "Tambahkan minimal 3 jurnal Crossref 5 tahun terakhir",
                    priority = RevisionPriority.HIGH,
                    status = RevisionStatus.IN_PROGRESS,
                ),
            ),
        ),
        SupervisionSessionDto(
            id = "ses-2",
            projectId = project.id,
            advisorId = "adv-2",
            advisorName = "Ir. Budi Santoso, M.T.",
            advisorRole = BimbinganConstants.ADVISOR_ROLE_2,
            sessionDate = "2026-05-05",
            method = SessionMethod.OFFLINE,
            chapterFocus = "Bab 1 Pendahuluan",
            summaryNotes = "Rumusan masalah sudah jelas.",
            approvalStatus = ApprovalStatus.APPROVED,
            revisions = listOf(
                RevisionItemDto(
                    id = "rev-2",
                    sessionId = "ses-2",
                    chapter = "Bab 1 Pendahuluan",
                    description = "Rapikan batasan masalah",
                    priority = RevisionPriority.LOW,
                    status = RevisionStatus.ACCEPTED,
                ),
            ),
        ),
    )

    private val references = mutableListOf<JournalReferenceDto>()
    private val links = mutableListOf<ApprovalLinkDto>()

    override suspend fun register(request: AuthRegisterRequest): AuthResponse =
        AuthResponse("fake-jwt", student.copy(fullName = request.fullName, nim = request.nim))

    override suspend fun login(request: AuthLoginRequest): AuthResponse = AuthResponse("fake-jwt", student)

    override suspend fun me(): StudentDto = student

    override suspend fun getCurrentProject(): ProjectCurrentResponse = ProjectCurrentResponse(
        project = project,
        advisors = advisors,
        stats = ProjectStatsDto(
            totalSessions = sessions.size,
            accSessions = sessions.count { it.approvalStatus == ApprovalStatus.APPROVED },
            totalRevisions = 2,
            completedRevisions = 1,
        ),
    )

    override suspend fun createProject(request: CreateProjectRequest): ThesisProjectDto = project
    override suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto = project
    override suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto =
        AdvisorDto("adv-new", projectId, request.role, request.name, request.nidnNip).also { advisors.add(it) }
    override suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto = advisors.first()
    override suspend fun deleteAdvisor(advisorId: String) {
        advisors.removeAll { it.id == advisorId }
    }

    override suspend fun getSessions(
        projectId: String,
        advisorId: String?,
        chapter: String?,
        status: String?,
    ): List<SupervisionSessionDto> = sessions

    override suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto = sessions.first()
    override suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto = sessions.first()
    override suspend fun deleteSession(sessionId: String) {}
    override suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto =
        sessions.first().revisions.first()
    override suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto =
        sessions.first().revisions.first()
    override suspend fun deleteRevision(revisionId: String) {}

    override suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse = JournalLookupResponse(
        source = "crossref",
        items = listOf(
            CrossrefWorkItemDto(
                doi = doi,
                title = "Deep Learning for Academic Writing",
                authors = listOf(JournalAuthorDto(given = "Ada", family = "Lovelace")),
                containerTitle = "Journal of Academic Computing",
                publishedYear = 2024,
            ),
        ),
    )

    override suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse = lookupJournalsByDoi("10.1000/mock-query")

    override suspend fun getReferences(projectId: String): List<JournalReferenceDto> = references.toList()

    override suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto {
        if (!request.doi.isNullOrBlank() && references.any { it.doi.equals(request.doi, ignoreCase = true) }) {
            throw ApiException(409, "DOI duplikat.")
        }
        val dto = JournalReferenceDto(
            id = "ref-${references.size + 1}",
            projectId = projectId,
            doi = request.doi,
            title = request.title,
            authors = request.authors,
            containerTitle = request.containerTitle,
            publishedYear = request.publishedYear,
            isManual = request.isManual,
        )
        references.add(dto)
        return dto
    }

    override suspend fun deleteReference(referenceId: String) {
        references.removeAll { it.id == referenceId }
    }

    override suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto =
        RevisionReferenceLinkDto("link-1", revisionId, request.journalReferenceId, request.contextNote)

    override suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) {}

    override suspend fun createApprovalLink(sessionId: String, request: CreateApprovalLinkRequest): CreateApprovalLinkResponse {
        val link = ApprovalLinkDto(
            id = "tok-${links.size + 1}",
            sessionId = sessionId,
            advisorId = "adv-1",
            hasPin = !request.pin.isNullOrBlank(),
            expiresAt = "2026-05-24T00:00:00Z",
            isRevoked = false,
        )
        links.add(link)
        return CreateApprovalLinkResponse(
            link = link,
            token = "raw-token-256",
            reviewUrl = "http://10.0.2.2:8080/review/raw-token-256",
            whatsappTemplate = "Yth. Dr. Sari, mohon review tautan berikut...",
        )
    }

    override suspend fun getApprovalLinks(sessionId: String): List<ApprovalLinkDto> = links.toList()

    override suspend fun revokeApprovalLink(tokenId: String) {
        val idx = links.indexOfFirst { it.id == tokenId }
        if (idx >= 0) {
            links[idx] = links[idx].copy(isRevoked = true)
        }
    }

    override suspend fun downloadExportPdf(projectId: String, advisorId: String?, from: String?, to: String?): ByteArray {
        if (failPdfDownload) throw ApiException(503, "Server tidak dapat dijangkau")
        return "%PDF-1.4\nSERVER".toByteArray()
    }
}
