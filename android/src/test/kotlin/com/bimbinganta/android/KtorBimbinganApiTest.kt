package com.bimbinganta.android

import com.bimbinganta.android.data.ApiException
import com.bimbinganta.android.data.KtorBimbinganApi
import com.bimbinganta.android.data.SessionPreferences
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class InMemorySessionPreferences(initialToken: String? = null, initialBaseUrl: String = "http://localhost:8080") : SessionPreferences {
    private val tokenState = MutableStateFlow(initialToken)
    private val urlState = MutableStateFlow(initialBaseUrl)

    override val tokenFlow: Flow<String?> = tokenState
    override val baseUrlFlow: Flow<String> = urlState

    override suspend fun getToken(): String? = tokenState.value
    override suspend fun setToken(token: String?) {
        tokenState.value = token
    }

    override suspend fun getBaseUrl(): String = urlState.value
    override suspend fun setBaseUrl(url: String) {
        urlState.value = url.trim().trimEnd('/')
    }

    override suspend fun clearSession() {
        tokenState.value = null
    }
}

class KtorBimbinganApiTest {

    @Test
    fun `login parses AuthResponse and sends JSON body`() = runTest {
        val prefs = InMemorySessionPreferences()
        val mockEngine = MockEngine { request ->
            assertEquals("/api/auth/login", request.url.encodedPath)
            respond(
                content = """
                    {
                      "token": "jwt-token-123",
                      "student": {
                        "id": "stu-1",
                        "email": "raka@kampus.ac.id",
                        "full_name": "Raka Pratama",
                        "nim": "21051204012",
                        "study_program": "Teknik Informatika"
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val api = KtorBimbinganApi(prefs, mockEngine)
        val res = api.login(AuthLoginRequest("raka@kampus.ac.id", "rahasia123"))
        assertEquals("jwt-token-123", res.token)
        assertEquals("Raka Pratama", res.student.fullName)
        assertEquals("21051204012", res.student.nim)
    }

    @Test
    fun `protected endpoints attach Bearer token and parse Crossref lookup`() = runTest {
        val prefs = InMemorySessionPreferences(initialToken = "my-secret-jwt")
        val mockEngine = MockEngine { request ->
            assertEquals("Bearer my-secret-jwt", request.headers[HttpHeaders.Authorization])
            assertEquals("/api/journals/lookup", request.url.encodedPath)
            assertEquals("10.1038/s41586-021-03292-x", request.url.parameters["doi"])
            respond(
                content = """
                    {
                      "source": "cache",
                      "items": [
                        {
                          "doi": "10.1038/s41586-021-03292-x",
                          "title": "Sample Nature Article",
                          "authors": [{"given": "Ada", "family": "Lovelace"}],
                          "container_title": "Nature",
                          "published_year": 2021,
                          "url": "https://doi.org/10.1038/s41586-021-03292-x"
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val api = KtorBimbinganApi(prefs, mockEngine)
        val lookup = api.lookupJournalsByDoi("10.1038/s41586-021-03292-x")
        assertEquals("cache", lookup.source)
        assertEquals(1, lookup.items.size)
        assertEquals("Sample Nature Article", lookup.items.first().title)
    }

    @Test
    fun `duplicate reference 409 throws ApiException with server error message`() = runTest {
        val prefs = InMemorySessionPreferences(initialToken = "tok")
        val mockEngine = MockEngine {
            respond(
                content = """{"error": "DOI sudah tersimpan di proyek ini.", "code": "DUPLICATE_DOI"}""",
                status = HttpStatusCode.Conflict,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val api = KtorBimbinganApi(prefs, mockEngine)
        val ex = assertFailsWith<ApiException> {
            api.createReference(
                "proj-1",
                CreateReferenceRequest(doi = "10.1000/xyz", title = "Test Paper"),
            )
        }
        assertEquals(409, ex.statusCode)
        assertEquals("DOI sudah tersimpan di proyek ini.", ex.message)
        assertEquals("DUPLICATE_DOI", ex.code)
    }

    @Test
    fun `createApprovalLink and downloadExportPdf parse valid responses`() = runTest {
        val prefs = InMemorySessionPreferences(initialToken = "tok")
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/sessions/ses-1/approval-links" -> respond(
                    content = """
                        {
                          "link": {
                            "id": "lnk-1",
                            "session_id": "ses-1",
                            "advisor_id": "adv-1",
                            "has_pin": true,
                            "expires_at": "2026-05-19T10:00:00Z",
                            "is_revoked": false
                          },
                          "token": "rawtoken256",
                          "review_url": "http://10.0.2.2:8080/review/rawtoken256",
                          "whatsapp_template": "Yth. Dr. Sari, mohon review..."
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.Created,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/api/projects/proj-1/export/pdf" -> respond(
                    content = "%PDF-1.4\n%fake-pdf-content".toByteArray(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/pdf"),
                )
                else -> error("Unexpected path: ${request.url.encodedPath}")
            }
        }

        val api = KtorBimbinganApi(prefs, mockEngine)
        val created = api.createApprovalLink("ses-1", CreateApprovalLinkRequest(expiresInDays = 7, pin = "1234"))
        assertTrue(created.link.hasPin)
        assertEquals("http://10.0.2.2:8080/review/rawtoken256", created.reviewUrl)

        val pdf = api.downloadExportPdf("proj-1", advisorId = "adv-1")
        assertTrue(pdf.decodeToString(0, 4) == "%PDF")
    }
}
