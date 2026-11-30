package com.bimbinganta.android.data

import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalLookupResponse
import com.bimbinganta.shared.util.DoiNormalizer
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/**
 * Direct Crossref REST API v1 client running directly on the Android device.
 * Complies with Crossref Polite Pool (`mailto` + descriptive `User-Agent`),
 * 5s timeout, exponential backoff (max 2 retries on 429/5xx/timeout),
 * DOI normalization via `:shared` [DoiNormalizer], and 30-day local SQLite caching.
 */
class CrossrefDirectClient(
    private val store: LocalBimbinganStore,
    engine: HttpClientEngine? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val retryDelayMillis: suspend (Long) -> Unit = { delay(it) },
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client: HttpClient = if (engine != null) {
        HttpClient(engine) {
            install(HttpTimeout) {
                requestTimeoutMillis = TIMEOUT_MS
                connectTimeoutMillis = TIMEOUT_MS
                socketTimeoutMillis = TIMEOUT_MS
            }
        }
    } else {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = TIMEOUT_MS
                connectTimeoutMillis = TIMEOUT_MS
                socketTimeoutMillis = TIMEOUT_MS
            }
        }
    }

    suspend fun lookupByDoi(rawDoi: String): JournalLookupResponse {
        val normalized = DoiNormalizer.normalize(rawDoi)
        if (!DoiNormalizer.isValidFormat(normalized)) {
            throw ApiException(
                400,
                "Format DOI tidak valid. Gunakan format seperti 10.1038/s41586-021-03292-x atau tautan https://doi.org/...",
            )
        }

        val cacheKey = "doi:${DoiNormalizer.canonicalKey(normalized)}"
        val now = clockMillis()
        store.getCrossrefCache(cacheKey, now)?.let { cachedJson ->
            val cachedItems = runCatching {
                json.decodeFromString<List<CrossrefWorkItemDto>>(cachedJson)
            }.getOrNull()
            if (cachedItems != null) {
                return JournalLookupResponse(source = "cache", items = cachedItems)
            }
        }

        val encodedPath = normalized.split("/").joinToString("/") { it.encodeURLPathPart() }
        val response = executeWithRetry {
            client.get("$CROSSREF_BASE_URL/v1/works/$encodedPath") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                parameter("mailto", POLITE_MAILTO)
            }
        }

        if (response.status.value == 404) {
            throw ApiException(
                404,
                "DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual.",
            )
        }
        if (!response.status.isSuccess()) {
            throw ApiException(
                response.status.value,
                "Crossref sedang sibuk (${response.status.value}). Coba lagi nanti atau gunakan input manual.",
            )
        }

        val bodyText = response.bodyAsText()
        val messageObj = runCatching {
            json.parseToJsonElement(bodyText).jsonObject["message"]?.jsonObject
        }.getOrNull()
        val parsed = messageObj?.let(::parseCrossrefWork)
            ?: throw ApiException(404, "Metadata DOI tidak dapat dibaca dari Crossref. Gunakan input manual.")

        val items = listOf(parsed)
        store.putCrossrefCache(cacheKey, json.encodeToString(items), now)
        return JournalLookupResponse(source = "crossref", items = items)
    }

    suspend fun lookupByQuery(rawQuery: String): JournalLookupResponse {
        val cleanQuery = rawQuery.trim()
        if (cleanQuery.length < 3) {
            throw ApiException(400, "Masukkan minimal 3 karakter kata kunci untuk pencarian Crossref.")
        }

        val cacheKey = "q:${cleanQuery.lowercase().replace(Regex("\\s+"), " ")}"
        val now = clockMillis()
        store.getCrossrefCache(cacheKey, now)?.let { cachedJson ->
            val cachedItems = runCatching {
                json.decodeFromString<List<CrossrefWorkItemDto>>(cachedJson)
            }.getOrNull()
            if (cachedItems != null) {
                return JournalLookupResponse(source = "cache", items = cachedItems)
            }
        }

        val response = executeWithRetry {
            client.get("$CROSSREF_BASE_URL/v1/works") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                parameter("query", cleanQuery)
                parameter("rows", 10)
                parameter("select", "DOI,title,author,container-title,published,issued")
                parameter("mailto", POLITE_MAILTO)
            }
        }

        if (!response.status.isSuccess()) {
            throw ApiException(
                response.status.value,
                "Pencarian Crossref gagal (${response.status.value}). Coba lagi nanti atau gunakan input manual.",
            )
        }

        val bodyText = response.bodyAsText()
        val itemsArray = runCatching {
            json.parseToJsonElement(bodyText)
                .jsonObject["message"]
                ?.jsonObject
                ?.get("items")
                ?.jsonArray
        }.getOrNull() ?: JsonArray(emptyList())

        val items = itemsArray.mapNotNull { el ->
            runCatching { parseCrossrefWork(el.jsonObject) }.getOrNull()
        }.take(10)

        if (items.isNotEmpty()) {
            store.putCrossrefCache(cacheKey, json.encodeToString(items), now)
        }
        return JournalLookupResponse(source = "crossref", items = items)
    }

    private suspend fun executeWithRetry(block: suspend () -> HttpResponse): HttpResponse {
        var attempt = 0
        var lastError: Exception? = null
        while (attempt <= MAX_RETRIES) {
            try {
                val response = block()
                val code = response.status.value
                if ((code == 429 || code in 500..599) && attempt < MAX_RETRIES) {
                    retryDelayMillis(BASE_BACKOFF_MS * (1L shl attempt))
                    attempt++
                    continue
                }
                return response
            } catch (e: IOException) {
                lastError = e
                if (attempt < MAX_RETRIES) {
                    retryDelayMillis(BASE_BACKOFF_MS * (1L shl attempt))
                    attempt++
                } else {
                    break
                }
            } catch (e: Exception) {
                lastError = e
                if (attempt < MAX_RETRIES) {
                    retryDelayMillis(BASE_BACKOFF_MS * (1L shl attempt))
                    attempt++
                } else {
                    break
                }
            }
        }
        throw ApiException(
            statusCode = 0,
            message = "Tidak dapat menghubungi Crossref (sedang offline atau koneksi lambat). " +
                "Anda tetap dapat mencatat referensi secara manual.",
        ).apply { initCause(lastError) }
    }

    private fun parseCrossrefWork(obj: JsonObject): CrossrefWorkItemDto? {
        val rawDoi = obj["DOI"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val normalizedDoi = DoiNormalizer.normalize(rawDoi)
        if (normalizedDoi.isEmpty()) return null

        val title = obj["title"]?.firstNonBlankString() ?: "Tanpa Judul"
        val container = obj["container-title"]?.firstNonBlankString()
        val authors = obj["author"]?.let { el ->
            runCatching { el.jsonArray }.getOrNull()?.mapNotNull { authorEl ->
                val aObj = runCatching { authorEl.jsonObject }.getOrNull() ?: return@mapNotNull null
                val given = aObj["given"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val family = aObj["family"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val name = aObj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val seq = aObj["sequence"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                if (given == null && family == null && name == null) {
                    null
                } else {
                    JournalAuthorDto(given = given, family = family, sequence = seq, name = name)
                }
            }
        } ?: emptyList()

        val year = extractYear(obj["published"]) ?: extractYear(obj["issued"])
        return CrossrefWorkItemDto(
            doi = normalizedDoi,
            title = title,
            authors = authors,
            containerTitle = container,
            publishedYear = year,
            url = DoiNormalizer.toUrl(normalizedDoi),
        )
    }

    private fun JsonElement.firstNonBlankString(): String? = runCatching { jsonArray }.getOrNull()
        ?.firstNotNullOfOrNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }

    private fun extractYear(element: JsonElement?): Int? {
        val obj = runCatching { element?.jsonObject }.getOrNull() ?: return null
        val dateParts = runCatching { obj["date-parts"]?.jsonArray }.getOrNull() ?: return null
        val firstRow = runCatching { dateParts.firstOrNull()?.jsonArray }.getOrNull() ?: return null
        return runCatching { firstRow.firstOrNull()?.jsonPrimitive?.intOrNull }.getOrNull()
    }

    companion object {
        const val CROSSREF_BASE_URL = "https://api.crossref.org"
        const val POLITE_MAILTO = "tech@bimbinganta.app"
        const val USER_AGENT = "BimbinganTA/1.0 (mailto:$POLITE_MAILTO)"
        private const val TIMEOUT_MS = 5_000L
        private const val MAX_RETRIES = 2
        private const val BASE_BACKOFF_MS = 350L
    }
}
