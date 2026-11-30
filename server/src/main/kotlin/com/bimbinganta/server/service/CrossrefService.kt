package com.bimbinganta.server.service

import com.bimbinganta.server.config.ServerConfig
import com.bimbinganta.server.repository.JournalRepository
import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.util.DoiNormalizer
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.delay
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.time.Clock
import java.time.temporal.ChronoUnit

class CrossrefService(
    private val httpClient: HttpClient,
    private val journalRepository: JournalRepository,
    private val config: ServerConfig,
    private val json: Json,
    private val clock: Clock = Clock.systemUTC(),
    private val delayFn: suspend (Long) -> Unit = { delay(it) },
) {
    private val userAgent = "BimbinganTA/1.0 (mailto:${config.crossrefMailto})"
    private val cacheTtlDays = 30L
    private val maxRetries = 2

    suspend fun lookupByDoi(rawDoi: String): JournalLookupResponse {
        val normalized = DoiNormalizer.normalize(rawDoi)
        if (normalized.isEmpty() || !DoiNormalizer.isValidFormat(normalized)) {
            throw ApiException(
                HttpStatusCode.BadRequest,
                "Format DOI tidak valid. Gunakan format seperti 10.1038/s41586-021-03292-x atau tautan https://doi.org/...",
                "INVALID_DOI",
            )
        }

        val cacheKey = "doi:${DoiNormalizer.canonicalKey(normalized)}"
        val now = clock.instant()
        val cached = journalRepository.getCache(cacheKey, now)
        if (cached != null) {
            val items = runCatching {
                json.decodeFromString<List<CrossrefWorkItemDto>>(cached.payloadJson)
            }.getOrNull()
            if (items != null) {
                return JournalLookupResponse(source = "cache", items = items)
            }
        }

        val encodedPath = normalized.split("/").joinToString("/") { it.encodeURLPathPart() }
        val url = "${config.crossrefBaseUrl}/v1/works/$encodedPath"

        val bodyText = fetchWithRetry(
            url = url,
            isDoiLookup = true,
            params = mapOf("mailto" to config.crossrefMailto),
        )

        val item = parseSingleWork(bodyText, normalized)
            ?: throw ApiException(
                HttpStatusCode.NotFound,
                "DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual.",
                "DOI_NOT_FOUND",
            )

        val items = listOf(item)
        journalRepository.putCache(
            cacheKey = cacheKey,
            cacheType = "doi",
            payloadJson = json.encodeToString(items),
            fetchedAt = now,
            expiresAt = now.plus(cacheTtlDays, ChronoUnit.DAYS),
        )

        return JournalLookupResponse(source = "crossref", items = items)
    }

    suspend fun lookupByQuery(rawQuery: String): JournalLookupResponse {
        val cleaned = rawQuery.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2) {
            throw ApiException(
                HttpStatusCode.BadRequest,
                "Kata kunci pencarian minimal 2 karakter.",
                "INVALID_QUERY",
            )
        }

        val cacheKey = "q:${cleaned.lowercase()}"
        val now = clock.instant()
        val cached = journalRepository.getCache(cacheKey, now)
        if (cached != null) {
            val items = runCatching {
                json.decodeFromString<List<CrossrefWorkItemDto>>(cached.payloadJson)
            }.getOrNull()
            if (items != null) {
                return JournalLookupResponse(source = "cache", items = items)
            }
        }

        val url = "${config.crossrefBaseUrl}/v1/works"
        val bodyText = fetchWithRetry(
            url = url,
            isDoiLookup = false,
            params = mapOf(
                "query" to cleaned,
                "rows" to "10",
                "select" to "DOI,title,author,container-title,published,issued",
                "mailto" to config.crossrefMailto,
            ),
        )

        val items = parseQueryWorks(bodyText)
        journalRepository.putCache(
            cacheKey = cacheKey,
            cacheType = "query",
            payloadJson = json.encodeToString(items),
            fetchedAt = now,
            expiresAt = now.plus(cacheTtlDays, ChronoUnit.DAYS),
        )

        return JournalLookupResponse(source = "crossref", items = items)
    }

    private suspend fun fetchWithRetry(url: String, isDoiLookup: Boolean, params: Map<String, String>): String {
        var lastError: Throwable? = null

        for (attempt in 0..maxRetries) {
            try {
                val response: HttpResponse = httpClient.get(url) {
                    header(HttpHeaders.UserAgent, userAgent)
                    header(HttpHeaders.Accept, "application/json")
                    params.forEach { (k, v) -> parameter(k, v) }
                    timeout {
                        requestTimeoutMillis = config.crossrefTimeoutMs
                        connectTimeoutMillis = config.crossrefTimeoutMs
                        socketTimeoutMillis = config.crossrefTimeoutMs
                    }
                }

                when {
                    response.status == HttpStatusCode.OK -> return response.bodyAsText()
                    response.status == HttpStatusCode.NotFound && isDoiLookup -> {
                        throw ApiException(
                            HttpStatusCode.NotFound,
                            "DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual.",
                            "DOI_NOT_FOUND",
                        )
                    }
                    response.status == HttpStatusCode.TooManyRequests || response.status.value >= 500 -> {
                        if (attempt < maxRetries) {
                            delayFn(300L * (1L shl attempt))
                            continue
                        }
                        throw ApiException(
                            HttpStatusCode.BadGateway,
                            "Layanan Crossref sedang sibuk (${response.status.value}). Silakan coba lagi atau gunakan input metadata manual.",
                            "CROSSREF_UNAVAILABLE",
                        )
                    }
                    else -> {
                        throw ApiException(
                            HttpStatusCode.BadGateway,
                            "Gagal mengambil metadata dari Crossref (HTTP ${response.status.value}). Silakan gunakan input metadata manual.",
                            "CROSSREF_ERROR",
                        )
                    }
                }
            } catch (e: ApiException) {
                throw e
            } catch (e: HttpRequestTimeoutException) {
                lastError = e
                if (attempt < maxRetries) {
                    delayFn(300L * (1L shl attempt))
                    continue
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt < maxRetries) {
                    delayFn(300L * (1L shl attempt))
                    continue
                }
            } catch (e: Exception) {
                lastError = e
                if (attempt < maxRetries) {
                    delayFn(300L * (1L shl attempt))
                    continue
                }
            }
        }

        throw ApiException(
            HttpStatusCode.GatewayTimeout,
            "Koneksi ke Crossref gagal atau melewati batas waktu (5 detik). Silakan coba lagi atau gunakan input metadata manual.",
            "CROSSREF_TIMEOUT",
        ).apply { if (lastError != null) initCause(lastError) }
    }

    private fun parseSingleWork(bodyText: String, fallbackDoi: String): CrossrefWorkItemDto? {
        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull() ?: return null
        val message = root["message"]?.jsonObject ?: return null
        return mapWorkObject(message, fallbackDoi)
    }

    private fun parseQueryWorks(bodyText: String): List<CrossrefWorkItemDto> {
        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull() ?: return emptyList()
        val message = root["message"]?.jsonObject ?: return emptyList()
        val itemsArray = message["items"] as? JsonArray ?: return emptyList()
        return itemsArray.mapNotNull { elem ->
            (elem as? JsonObject)?.let { mapWorkObject(it, null) }
        }.take(10)
    }

    private fun mapWorkObject(obj: JsonObject, fallbackDoi: String?): CrossrefWorkItemDto? {
        val rawDoi = obj["DOI"]?.jsonPrimitive?.content ?: fallbackDoi ?: return null
        val doi = DoiNormalizer.normalize(rawDoi).ifEmpty { return null }

        val title = extractFirstString(obj["title"])?.trim()?.takeIf { it.isNotEmpty() } ?: "(Tanpa Judul)"
        val containerTitle = extractFirstString(obj["container-title"])?.trim()?.takeIf { it.isNotEmpty() }
        val authors = parseAuthors(obj["author"])
        val publishedYear = extractYear(obj["published"])
            ?: extractYear(obj["issued"])
            ?: extractYear(obj["published-print"])
            ?: extractYear(obj["published-online"])
            ?: extractYear(obj["created"])

        return CrossrefWorkItemDto(
            doi = doi,
            title = title,
            authors = authors,
            containerTitle = containerTitle,
            publishedYear = publishedYear,
            url = DoiNormalizer.toUrl(doi),
        )
    }

    private fun extractFirstString(element: JsonElement?): String? = when (element) {
        is JsonArray -> element.firstOrNull()?.jsonPrimitive?.content
        else -> runCatching { element?.jsonPrimitive?.content }.getOrNull()
    }

    private fun parseAuthors(element: JsonElement?): List<JournalAuthorDto> {
        val arr = element as? JsonArray ?: return emptyList()
        return arr.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val given = obj["given"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            val family = obj["family"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            val sequence = obj["sequence"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            val name = obj["name"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            if (given == null && family == null && name == null) {
                null
            } else {
                JournalAuthorDto(given = given, family = family, sequence = sequence, name = name)
            }
        }
    }

    private fun extractYear(dateField: JsonElement?): Int? {
        val obj = dateField as? JsonObject ?: return null
        val dateParts = obj["date-parts"] as? JsonArray ?: return null
        val firstPart = dateParts.firstOrNull() as? JsonArray ?: return null
        return firstPart.firstOrNull()?.jsonPrimitive?.intOrNull
    }
}
