package com.bimbinganta.android

import com.bimbinganta.android.data.BimbinganRepository
import com.bimbinganta.android.data.CrossrefDirectClient
import com.bimbinganta.android.data.InMemoryBimbinganStore
import com.bimbinganta.android.data.LocalPdfGenerator
import com.bimbinganta.android.data.SessionPreferences
import com.bimbinganta.android.viewmodel.AuthViewModel
import com.bimbinganta.android.viewmodel.ExportPdfResult
import com.bimbinganta.android.viewmodel.ExportPdfViewModel
import com.bimbinganta.android.viewmodel.JournalTab
import com.bimbinganta.android.viewmodel.JournalsViewModel
import com.bimbinganta.android.viewmodel.MainWorkspaceViewModel
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InMemorySessionPreferences(initialStudentId: String? = null) : SessionPreferences {
    private val studentIdState = MutableStateFlow(initialStudentId)

    override suspend fun getActiveStudentId(): String? = studentIdState.value

    override suspend fun setActiveStudentId(studentId: String?) {
        studentIdState.value = studentId
    }

    override suspend fun clearSession() {
        studentIdState.value = null
    }
}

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

    private fun buildRepo(mockEngine: MockEngine? = null): Pair<BimbinganRepository, InMemorySessionPreferences> {
        val store = InMemoryBimbinganStore()
        val engine = mockEngine ?: MockEngine(
            MockEngineConfig().apply {
                dispatcher = testDispatcher
                addHandler {
                    respond(
                        content = """
                            {
                              "message": {
                                "DOI": "10.1038/s41586-021-03292-x",
                                "title": ["Deep Learning for Academic Writing"],
                                "author": [{"given": "Ada", "family": "Lovelace"}],
                                "container-title": ["Journal of Academic Computing"],
                                "published": {"date-parts": [[2024]]}
                              }
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            },
        )
        val crossref = CrossrefDirectClient(store, engine, retryDelayMillis = {})
        val prefs = InMemorySessionPreferences()
        return BimbinganRepository(store, crossref, prefs, testDispatcher) to prefs
    }

    @Test
    fun `AuthViewModel creates local profile without password, seeds demo, and switches profile`() = runTest(testDispatcher) {
        val (repo, prefs) = buildRepo()
        val vm = AuthViewModel(repo)
        advanceUntilIdle()

        assertNull(vm.uiState.value.student)

        // Reject short name
        vm.createProfile("A", "21051204", "Informatika")
        assertNotNull(vm.uiState.value.errorMessage)

        // Create valid local profile
        vm.createProfile("Raka Pratama", "21051204012", "Teknik Informatika")
        advanceUntilIdle()

        val created = assertNotNull(vm.uiState.value.student)
        assertEquals("Raka Pratama", created.fullName)
        assertEquals(created.id, prefs.getActiveStudentId())

        // Switch profile preserves profile in existingProfiles list
        vm.switchProfile()
        advanceUntilIdle()
        assertNull(vm.uiState.value.student)
        assertEquals(1, vm.uiState.value.existingProfiles.size)

        // Seed 1-tap Demo data
        vm.seedDemoData()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.student?.fullName?.contains("Demo") == true)
        assertEquals(2, vm.uiState.value.existingProfiles.size)

        // Update active student profile
        val activeId = vm.uiState.value.student!!.id
        vm.updateProfile(activeId, "Raka Revisi", "21051204999", "Sistem Informasi", "raka@kampus.ac.id")
        advanceUntilIdle()
        assertEquals("Raka Revisi", vm.uiState.value.student?.fullName)
        assertEquals("21051204999", vm.uiState.value.student?.nim)
        assertEquals("raka@kampus.ac.id", vm.uiState.value.student?.email)

        // Delete active student profile clears active session
        vm.deleteProfile(activeId)
        advanceUntilIdle()
        assertNull(vm.uiState.value.student)
        assertNull(prefs.getActiveStudentId())
        assertEquals(1, vm.uiState.value.existingProfiles.size)
    }

    @Test
    fun `MainWorkspaceViewModel blocks adding more than 2 advisors`() = runTest(testDispatcher) {
        val (repo, _) = buildRepo()
        val demoStudent = repo.seedDemoProfile()
        val vm = MainWorkspaceViewModel(repo)

        vm.loadWorkspace(demoStudent.id)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.advisors.size)

        vm.addAdvisor("Pembimbing 2", "Dr. Ketiga", null)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.errorMessage?.contains("Maksimal 2") == true)
        assertEquals(2, vm.uiState.value.advisors.size)
    }

    @Test
    fun `MainWorkspaceViewModel loads demo workspace, filters sessions, and records advisor ACC`() = runTest(testDispatcher) {
        val (repo, _) = buildRepo()
        val demoStudent = repo.seedDemoProfile()
        val vm = MainWorkspaceViewModel(repo)

        vm.loadWorkspace(demoStudent.id)
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.sessions.size)
        assertTrue(vm.uiState.value.highPriorityPendingRevisions.isNotEmpty())

        // Filter by ACC status
        vm.setSessionFilters(status = ApprovalStatus.APPROVED)
        assertEquals(1, vm.uiState.value.filteredSessions.size)

        vm.clearSessionFilters()
        vm.setRevisionFilters(priority = RevisionPriority.HIGH)
        assertTrue(vm.uiState.value.filteredRevisions.all { it.revision.priority == RevisionPriority.HIGH })

        // Record advisor decision ACC on waiting session
        val waitingSession = vm.uiState.value.sessions.first { it.approvalStatus == ApprovalStatus.WAITING }
        vm.recordSessionDecision(waitingSession.id, ApprovalStatus.APPROVED, "Bab 3 sudah jelas.")
        advanceUntilIdle()

        val updated = assertNotNull(vm.uiState.value.findSession(waitingSession.id))
        assertEquals(ApprovalStatus.APPROVED, updated.approvalStatus)
        assertEquals("Bab 3 sudah jelas.", updated.latestApproval?.advisorNote)
    }

    @Test
    fun `JournalsViewModel normalizes DOI, saves from Crossref, handles duplicate, and formats citations`() = runTest(testDispatcher) {
        val (repo, _) = buildRepo()
        val demoStudent = repo.seedDemoProfile()
        val projectId = repo.getCurrentProject(demoStudent.id).project!!.id
        val vm = JournalsViewModel(repo)

        vm.updateDoiQuery("https://doi.org/10.1038/s41586-021-03292-x")
        assertEquals("10.1038/s41586-021-03292-x", vm.uiState.value.normalizedDoiPreview)

        vm.searchByDoi()
        advanceUntilIdle()
        assertEquals("crossref", vm.uiState.value.lookupSource)
        assertEquals(1, vm.uiState.value.lookupItems.size)

        // Demo already contains 10.1038/s41586-021-03292-x -> 409 handled gracefully with friendly info message
        val work = vm.uiState.value.lookupItems.first()
        vm.saveCrossrefWork(projectId, work)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.infoMessage?.contains("sudah ada") == true)

        // Manual reference fallback + CitationFormatter APA 7th & IEEE
        vm.saveManualReference(
            projectId = projectId,
            title = "Metodologi Penelitian Skripsi",
            authorsRaw = "Lovelace, Ada",
            containerTitle = "Penerbit Akademik",
            yearRaw = "2024",
            doiRaw = "10.1000/custom-book",
        )
        advanceUntilIdle()
        assertEquals(JournalTab.LIBRARY, vm.uiState.value.activeTab)
        val savedManual = vm.uiState.value.references.first { it.doi == "10.1000/custom-book" }
        assertTrue(vm.formatApa7(savedManual).contains("Lovelace, A."))
        assertTrue(vm.formatIeee(savedManual).contains("A. Lovelace"))
    }

    @Test
    fun `ExportPdfViewModel generates local PDF directly without server`() = runTest(testDispatcher) {
        val (repo, _) = buildRepo()
        val demoStudent = repo.seedDemoProfile()
        val current = repo.getCurrentProject(demoStudent.id)
        val sessions = repo.getSessions(current.project!!.id)

        val fakeLocalPdf = object : LocalPdfGenerator {
            override fun generateControlCardPdf(
                student: StudentDto,
                project: ThesisProjectDto,
                advisor: AdvisorDto?,
                sessions: List<SupervisionSessionDto>,
                fromDate: String?,
                toDate: String?,
            ): ByteArray = "%PDF-1.4\nOFFLINE-LOCAL-PDF".toByteArray()
        }

        val vm = ExportPdfViewModel(fakeLocalPdf, testDispatcher)
        var captured: ExportPdfResult? = null

        vm.selectAdvisor(current.advisors.first().id)
        vm.exportPdf(
            student = demoStudent,
            project = current.project!!,
            advisors = current.advisors,
            allSessions = sessions,
            onPdfReady = { captured = it },
        )
        advanceUntilIdle()

        val result = assertNotNull(captured)
        assertTrue(result.bytes.decodeToString().startsWith("%PDF-1.4"))
        assertTrue(result.fileName.endsWith(".pdf"))
    }
}
