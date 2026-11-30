package com.bimbinganta.android.data

import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.ApiErrorResponse
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.ApprovalLinksListResponse
import com.bimbinganta.shared.model.AuthLoginRequest
import com.bimbinganta.shared.model.AuthRegisterRequest
import com.bimbinganta.shared.model.AuthResponse
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.MeResponse
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.ReferenceLinkResponse
import com.bimbinganta.shared.model.ReferenceResponse
import com.bimbinganta.shared.model.ReferencesListResponse
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.model.RevisionResponse
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SessionsListResponse
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.IOException

class ApiException(val statusCode: Int, override val message: String, val code: String? = null) : Exception(message)

interface BimbinganApi {
    suspend fun register(request: AuthRegisterRequest): AuthResponse
    suspend fun login(request: AuthLoginRequest): AuthResponse
    suspend fun me(): StudentDto

    suspend fun getCurrentProject(): ProjectCurrentResponse
    suspend fun createProject(request: CreateProjectRequest): ThesisProjectDto
    suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto

    suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto
    suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto
    suspend fun deleteAdvisor(advisorId: String)

    suspend fun getSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: String? = null,
    ): List<SupervisionSessionDto>

    suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto
    suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto
    suspend fun deleteSession(sessionId: String)

    suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto
    suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto
    suspend fun deleteRevision(revisionId: String)

    suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse
    suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse

    suspend fun getReferences(projectId: String): List<JournalReferenceDto>
    suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto
    suspend fun deleteReference(referenceId: String)

    suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto

    suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String)

    suspend fun createApprovalLink(sessionId: String, request: CreateApprovalLinkRequest): CreateApprovalLinkResponse

    suspend fun getApprovalLinks(sessionId: String): List<ApprovalLinkDto>
    suspend fun revokeApprovalLink(tokenId: String)

    suspend fun downloadExportPdf(projectId: String, advisorId: String? = null, from: String? = null, to: String? = null): ByteArray
}

class KtorBimbinganApi(private val preferences: SessionPreferences, engine: HttpClientEngine? = null) : BimbinganApi {

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val client: HttpClient = if (engine != null) {
        HttpClient(engine) {
            install(ContentNegotiation) { json(jsonConfig) }
            install(HttpTimeout) {
                requestTimeoutMillis = 20_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 20_000
            }
        }
    } else {
        HttpClient(OkHttp) {
            install(ContentNegotiation) { json(jsonConfig) }
            install(HttpTimeout) {
                requestTimeoutMillis = 20_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 20_000
            }
        }
    }

    private suspend fun url(path: String): String {
        val base = preferences.getBaseUrl().trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$base$cleanPath"
    }

    private suspend fun HttpRequestBuilder.attachAuth(required: Boolean = true) {
        val token = preferences.getToken()
        if (!token.isNullOrBlank()) {
            header(HttpHeaders.Authorization, "Bearer $token")
        } else if (required) {
            // Let server return 401 cleanly if token missing
        }
    }

    private suspend inline fun <reified T> executeJson(noinline block: suspend () -> HttpResponse): T {
        val response = safeRequest(block)
        ensureSuccess(response)
        return response.body()
    }

    private suspend fun executeUnit(block: suspend () -> HttpResponse) {
        val response = safeRequest(block)
        ensureSuccess(response)
    }

    private suspend fun safeRequest(block: suspend () -> HttpResponse): HttpResponse = try {
        block()
    } catch (e: ApiException) {
        throw e
    } catch (e: IOException) {
        throw ApiException(
            statusCode = 0,
            message = "Tidak dapat terhubung ke server BimbinganTA. Periksa koneksi jaringan atau URL server.",
        )
    } catch (e: Exception) {
        throw ApiException(
            statusCode = 0,
            message = e.message?.takeIf { it.isNotBlank() }
                ?: "Terjadi gangguan saat menghubungi server.",
        )
    }

    private suspend fun ensureSuccess(response: HttpResponse) {
        if (response.status.isSuccess()) return
        val statusCode = response.status.value
        val rawBody = runCatching { response.bodyAsText() }.getOrDefault("")
        val parsed = runCatching {
            if (rawBody.isNotBlank()) jsonConfig.decodeFromString<ApiErrorResponse>(rawBody) else null
        }.getOrNull()

        val message = parsed?.error?.takeIf { it.isNotBlank() } ?: when (statusCode) {
            400 -> "Data yang dikirim tidak valid. Periksa kembali isian formulir."
            401 -> "Sesi masuk berakhir atau kredensial tidak valid. Silakan masuk kembali."
            403 -> "Anda tidak memiliki izin untuk mengakses data ini."
            404 -> "Data tidak ditemukan di server."
            409 -> "Data sudah ada sebelumnya (duplikat)."
            429 -> "Terlalu banyak permintaan. Coba beberapa saat lagi."
            in 500..599 -> "Server sedang mengalami gangguan ($statusCode). Coba beberapa saat lagi."
            else -> "Permintaan gagal (kode $statusCode)."
        }
        throw ApiException(statusCode = statusCode, message = message, code = parsed?.code)
    }

    override suspend fun register(request: AuthRegisterRequest): AuthResponse = executeJson {
        client.post(url("/api/auth/register")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun login(request: AuthLoginRequest): AuthResponse = executeJson {
        client.post(url("/api/auth/login")) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    override suspend fun me(): StudentDto = executeJson<MeResponse> {
        client.get(url("/api/auth/me")) {
            attachAuth()
        }
    }.student

    override suspend fun getCurrentProject(): ProjectCurrentResponse = executeJson {
        client.get(url("/api/projects/current")) {
            attachAuth()
        }
    }

    override suspend fun createProject(request: CreateProjectRequest): ThesisProjectDto = executeJson<ProjectResponse> {
        client.post(url("/api/projects")) {
            attachAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }.project

    override suspend fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto = executeJson<ProjectResponse> {
        client.patch(url("/api/projects/$projectId")) {
            attachAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }.project

    override suspend fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto = executeJson<AdvisorResponse> {
        client.post(url("/api/projects/$projectId/advisors")) {
            attachAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }.advisor

    override suspend fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto = executeJson<AdvisorResponse> {
        client.patch(url("/api/advisors/$advisorId")) {
            attachAuth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }.advisor

    override suspend fun deleteAdvisor(advisorId: String) = executeUnit {
        client.delete(url("/api/advisors/$advisorId")) {
            attachAuth()
        }
    }

    override suspend fun getSessions(
        projectId: String,
        advisorId: String?,
        chapter: String?,
        status: String?,
    ): List<SupervisionSessionDto> = executeJson<SessionsListResponse> {
        client.get(url("/api/projects/$projectId/sessions")) {
            attachAuth()
            advisorId?.takeIf { it.isNotBlank() }?.let { parameter("advisor_id", it) }
            chapter?.takeIf { it.isNotBlank() }?.let { parameter("chapter", it) }
            status?.takeIf { it.isNotBlank() }?.let { parameter("status", it) }
        }
    }.sessions

    override suspend fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto =
        executeJson<SessionResponse> {
            client.post(url("/api/projects/$projectId/sessions")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.session

    override suspend fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto =
        executeJson<SessionResponse> {
            client.patch(url("/api/sessions/$sessionId")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.session

    override suspend fun deleteSession(sessionId: String) = executeUnit {
        client.delete(url("/api/sessions/$sessionId")) {
            attachAuth()
        }
    }

    override suspend fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto =
        executeJson<RevisionResponse> {
            client.post(url("/api/sessions/$sessionId/revisions")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.revision

    override suspend fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto =
        executeJson<RevisionResponse> {
            client.patch(url("/api/revisions/$revisionId")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.revision

    override suspend fun deleteRevision(revisionId: String) = executeUnit {
        client.delete(url("/api/revisions/$revisionId")) {
            attachAuth()
        }
    }

    override suspend fun lookupJournalsByDoi(doi: String): JournalLookupResponse = executeJson {
        client.get(url("/api/journals/lookup")) {
            attachAuth()
            parameter("doi", doi)
        }
    }

    override suspend fun lookupJournalsByQuery(query: String): JournalLookupResponse = executeJson {
        client.get(url("/api/journals/lookup")) {
            attachAuth()
            parameter("q", query)
        }
    }

    override suspend fun getReferences(projectId: String): List<JournalReferenceDto> = executeJson<ReferencesListResponse> {
        client.get(url("/api/projects/$projectId/references")) {
            attachAuth()
        }
    }.references

    override suspend fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto =
        executeJson<ReferenceResponse> {
            client.post(url("/api/projects/$projectId/references")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.reference

    override suspend fun deleteReference(referenceId: String) = executeUnit {
        client.delete(url("/api/references/$referenceId")) {
            attachAuth()
        }
    }

    override suspend fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto =
        executeJson<ReferenceLinkResponse> {
            client.post(url("/api/revisions/$revisionId/references")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }.link

    override suspend fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) = executeUnit {
        client.delete(url("/api/revisions/$revisionId/references/$referenceId")) {
            attachAuth()
        }
    }

    override suspend fun createApprovalLink(sessionId: String, request: CreateApprovalLinkRequest): CreateApprovalLinkResponse =
        executeJson {
            client.post(url("/api/sessions/$sessionId/approval-links")) {
                attachAuth()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    override suspend fun getApprovalLinks(sessionId: String): List<ApprovalLinkDto> = executeJson<ApprovalLinksListResponse> {
        client.get(url("/api/sessions/$sessionId/approval-links")) {
            attachAuth()
        }
    }.links

    override suspend fun revokeApprovalLink(tokenId: String) = executeUnit {
        client.delete(url("/api/approval-links/$tokenId")) {
            attachAuth()
        }
    }

    override suspend fun downloadExportPdf(projectId: String, advisorId: String?, from: String?, to: String?): ByteArray {
        val response = safeRequest {
            client.get(url("/api/projects/$projectId/export/pdf")) {
                attachAuth()
                advisorId?.takeIf { it.isNotBlank() }?.let { parameter("advisor_id", it) }
                from?.takeIf { it.isNotBlank() }?.let { parameter("from", it) }
                to?.takeIf { it.isNotBlank() }?.let { parameter("to", it) }
            }
        }
        ensureSuccess(response)
        val bytes = response.bodyAsBytes()
        if (bytes.size < 4 || bytes.decodeToString(0, 4) != "%PDF") {
            throw ApiException(500, "Respons server bukan dokumen PDF yang valid.")
        }
        return bytes
    }
}
