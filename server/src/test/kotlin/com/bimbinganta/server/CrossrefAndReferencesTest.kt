package com.bimbinganta.server

import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.ApiErrorResponse
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.ReferenceLinkResponse
import com.bimbinganta.shared.model.ReferenceResponse
import com.bimbinganta.shared.model.ReferencesListResponse
import com.bimbinganta.shared.model.RevisionResponse
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SessionsListResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrossrefAndReferencesTest {

    private val sampleWorkJson = """
        {
          "status": "ok",
          "message": {
            "DOI": "10.1038/s41586-021-03292-x",
            "title": ["Highly accurate protein structure prediction with AlphaFold"],
            "author": [
              {"given": "John", "family": "Jumper", "sequence": "first"},
              {"given": "Demis", "family": "Hassabis", "sequence": "additional"}
            ],
            "container-title": ["Nature"],
            "published": {"date-parts": [[2021, 7, 15]]}
          }
        }
    """.trimIndent()

    private val sampleSearchJson = """
        {
          "status": "ok",
          "message": {
            "items": [
              {
                "DOI": "10.1109/ACCESS.2023.1234567",
                "title": ["Indonesian Fake News Detection Using Transformer"],
                "author": [{"given": "Adi", "family": "Nugroho", "sequence": "first"}],
                "container-title": ["IEEE Access"],
                "issued": {"date-parts": [[2023]]}
              }
            ]
          }
        }
    """.trimIndent()

    @Test
    fun `crossref DOI lookup normalizes URL prefix, sends Polite Pool headers, and caches for 30 days`() {
        val hitCount = AtomicInteger(0)
        var capturedUserAgent: String? = null
        var capturedMailto: String? = null
        var capturedPath: String? = null

        val mockEngine = MockEngine { request ->
            hitCount.incrementAndGet()
            capturedUserAgent = request.headers[HttpHeaders.UserAgent]
            capturedMailto = request.url.parameters["mailto"]
            capturedPath = request.url.encodedPath
            respond(
                content = sampleWorkJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val mockClient = HttpClient(mockEngine) { install(HttpTimeout) }

        withTestServer(crossrefHttpClient = mockClient) { client ->
            val auth = client.registerStudent()

            // First lookup with full URL prefix -> cache miss -> Crossref
            val firstRes = client.get("/api/journals/lookup?doi=https://doi.org/10.1038/s41586-021-03292-x") {
                bearer(auth.token)
            }
            assertEquals(HttpStatusCode.OK, firstRes.status)
            val firstBody = firstRes.body<JournalLookupResponse>()
            assertEquals("crossref", firstBody.source)
            assertEquals(1, firstBody.items.size)
            assertEquals("10.1038/s41586-021-03292-x", firstBody.items[0].doi)
            assertEquals("Nature", firstBody.items[0].containerTitle)
            assertEquals(2021, firstBody.items[0].publishedYear)
            assertEquals(2, firstBody.items[0].authors.size)
            assertEquals("BimbinganTA/1.0 (mailto:tech@bimbinganta.app)", capturedUserAgent)
            assertEquals("tech@bimbinganta.app", capturedMailto)
            assertEquals("/v1/works/10.1038/s41586-021-03292-x", capturedPath)
            assertEquals(1, hitCount.get())

            // Second lookup with different prefix & casing -> cache hit!
            val secondRes = client.get("/api/journals/lookup?doi=doi:%20http://dx.doi.org/10.1038/S41586-021-03292-X") {
                bearer(auth.token)
            }
            assertEquals(HttpStatusCode.OK, secondRes.status)
            val secondBody = secondRes.body<JournalLookupResponse>()
            assertEquals("cache", secondBody.source)
            assertEquals(1, hitCount.get()) // Crossref NOT called again!
        }
    }

    @Test
    fun `crossref keyword search, 404 Indonesian error, and 429 retry with backoff`() {
        val retryCounter = AtomicInteger(0)
        val mockEngine = MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path.contains("not-found") -> respond(
                    content = "Resource not found.",
                    status = HttpStatusCode.NotFound,
                )
                path.contains("flaky-doi") -> {
                    val attempt = retryCounter.incrementAndGet()
                    if (attempt <= 2) {
                        respond(content = "Rate limited", status = HttpStatusCode.TooManyRequests)
                    } else {
                        respond(
                            content = sampleWorkJson,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    }
                }
                path == "/v1/works" && request.url.parameters["query"] != null -> {
                    assertEquals("10", request.url.parameters["rows"])
                    assertEquals("DOI,title,author,container-title,published,issued", request.url.parameters["select"])
                    respond(
                        content = sampleSearchJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
                else -> respond(content = "Server error", status = HttpStatusCode.ServiceUnavailable)
            }
        }
        val mockClient = HttpClient(mockEngine) { install(HttpTimeout) }
        val recordedDelays = mutableListOf<Long>()

        withTestServer(
            crossrefHttpClient = mockClient,
            delayFn = { ms -> recordedDelays.add(ms) },
        ) { client ->
            val auth = client.registerStudent()

            // Keyword search
            val queryRes = client.get("/api/journals/lookup?q=indonesian+fake+news") { bearer(auth.token) }
            assertEquals(HttpStatusCode.OK, queryRes.status)
            val queryBody = queryRes.body<JournalLookupResponse>()
            assertEquals("crossref", queryBody.source)
            assertEquals(1, queryBody.items.size)
            assertEquals(2023, queryBody.items[0].publishedYear)

            // 404 DOI returns friendly Indonesian error
            val notFoundRes = client.get("/api/journals/lookup?doi=10.9999/not-found") { bearer(auth.token) }
            assertEquals(HttpStatusCode.NotFound, notFoundRes.status)
            val errBody = notFoundRes.body<ApiErrorResponse>()
            assertTrue(errBody.error.contains("DOI tidak ditemukan di Crossref"))

            // Flaky 429 retries twice with exponential backoff and succeeds on 3rd attempt
            val flakyRes = client.get("/api/journals/lookup?doi=10.1038/flaky-doi") { bearer(auth.token) }
            assertEquals(HttpStatusCode.OK, flakyRes.status)
            assertEquals(3, retryCounter.get())
            assertEquals(listOf(300L, 600L), recordedDelays)

            // Invalid DOI format returns 400
            val invalidRes = client.get("/api/journals/lookup?doi=bukan-doi") { bearer(auth.token) }
            assertEquals(HttpStatusCode.BadRequest, invalidRes.status)
        }
    }

    @Test
    fun `references duplicate DOI returns 409, manual fallback works, and revision linking hydrates cleanly`() = withTestServer { client ->
        val auth = client.registerStudent()
        val project = client.post("/api/projects") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(CreateProjectRequest(title = "Skripsi AI", academicYear = "2025/2026"))
        }.body<ProjectResponse>().project

        val advisor = client.post("/api/projects/${project.id}/advisors") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(CreateAdvisorRequest(role = "Pembimbing 1", name = "Dr. Sari"))
        }.body<AdvisorResponse>().advisor

        val session = client.post("/api/projects/${project.id}/sessions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateSessionRequest(
                    advisorId = advisor.id,
                    sessionDate = "2026-03-14",
                    method = SessionMethod.ONLINE,
                    chapterFocus = "Bab 2 Tinjauan Pustaka",
                    summaryNotes = "Tambahkan rujukan AlphaFold.",
                ),
            )
        }.body<SessionResponse>().session

        val revision = client.post("/api/sessions/${session.id}/revisions") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(CreateRevisionRequest(chapter = "Bab 2 Tinjauan Pustaka", description = "Sitasi AlphaFold"))
        }.body<RevisionResponse>().revision

        // Save DOI reference
        val createRefRes = client.post("/api/projects/${project.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateReferenceRequest(
                    doi = "https://doi.org/10.1038/s41586-021-03292-x",
                    title = "Highly accurate protein structure prediction with AlphaFold",
                    authors = listOf(JournalAuthorDto(given = "John", family = "Jumper")),
                    containerTitle = "Nature",
                    publishedYear = 2021,
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, createRefRes.status)
        val savedRef = createRefRes.body<ReferenceResponse>().reference
        assertEquals("10.1038/s41586-021-03292-x", savedRef.doi)

        // Duplicate DOI in same project (even with uppercase / different prefix) -> 409 Conflict
        val dupRefRes = client.post("/api/projects/${project.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateReferenceRequest(
                    doi = "10.1038/S41586-021-03292-X",
                    title = "Duplicate AlphaFold",
                ),
            )
        }
        assertEquals(HttpStatusCode.Conflict, dupRefRes.status)

        // Manual fallback without DOI succeeds
        val manualRes = client.post("/api/projects/${project.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(
                CreateReferenceRequest(
                    doi = null,
                    title = "Metodologi Penelitian Kuantitatif (Buku Cetak)",
                    authors = listOf(JournalAuthorDto(name = "Sugiyono")),
                    publishedYear = 2022,
                    isManual = true,
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, manualRes.status)

        // Link savedRef to revision
        val linkRes = client.post("/api/revisions/${revision.id}/references") {
            bearer(auth.token)
            contentType(ContentType.Application.Json)
            setBody(LinkReferenceRequest(journalReferenceId = savedRef.id, contextNote = "Subbab 2.3"))
        }
        assertEquals(HttpStatusCode.Created, linkRes.status)
        assertEquals(savedRef.id, linkRes.body<ReferenceLinkResponse>().link.journalReferenceId)

        // Verify references list includes linked_revision_ids
        val refsList = client.get("/api/projects/${project.id}/references") {
            bearer(auth.token)
        }.body<ReferencesListResponse>()
        val foundRef = refsList.references.first { it.id == savedRef.id }
        assertEquals(listOf(revision.id), foundRef.linkedRevisionIds)

        // Verify sessions list hydrates revision references
        val sessionsList = client.get("/api/projects/${project.id}/sessions") {
            bearer(auth.token)
        }.body<SessionsListResponse>()
        assertEquals(1, sessionsList.sessions.first().revisions.first().references.size)

        // Unlink & delete reference
        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/revisions/${revision.id}/references/${savedRef.id}") { bearer(auth.token) }.status,
        )
        assertEquals(
            HttpStatusCode.NoContent,
            client.delete("/api/references/${savedRef.id}") { bearer(auth.token) }.status,
        )
    }
}
