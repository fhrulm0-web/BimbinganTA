package com.bimbinganta.android

import com.bimbinganta.android.data.ApiException
import com.bimbinganta.android.data.CrossrefDirectClient
import com.bimbinganta.android.data.InMemoryBimbinganStore
import com.bimbinganta.android.data.LocalBimbinganStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CrossrefDirectClientTest {

    @Test
    fun `lookupByDoi normalizes URL, sends Polite Pool headers, and caches for 30 days`() = runTest {
        val store = InMemoryBimbinganStore()
        var nowMillis = 1_700_000_000_000L
        var networkHits = 0

        val engine = MockEngine { request ->
            networkHits++
            assertEquals(CrossrefDirectClient.USER_AGENT, request.headers[HttpHeaders.UserAgent])
            assertEquals(CrossrefDirectClient.POLITE_MAILTO, request.url.parameters["mailto"])
            assertTrue(request.url.encodedPath.endsWith("/v1/works/10.1038/s41586-021-03292-x"))
            respond(
                content = """
                    {
                      "status": "ok",
                      "message": {
                        "DOI": "10.1038/s41586-021-03292-x",
                        "title": ["Highly accurate protein structure prediction with AlphaFold"],
                        "author": [{"given": "John", "family": "Jumper", "sequence": "first"}],
                        "container-title": ["Nature"],
                        "published": {"date-parts": [[2021, 7, 15]]}
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val client = CrossrefDirectClient(
            store = store,
            engine = engine,
            clockMillis = { nowMillis },
            retryDelayMillis = {},
        )

        // First call -> network hit (source = crossref)
        val first = client.lookupByDoi("https://doi.org/10.1038/s41586-021-03292-x")
        assertEquals("crossref", first.source)
        assertEquals(1, first.items.size)
        assertEquals(2021, first.items.first().publishedYear)
        assertEquals("Nature", first.items.first().containerTitle)
        assertEquals(1, networkHits)

        // Second call with different prefix -> cache hit (source = cache, no network call)
        val second = client.lookupByDoi("doi: 10.1038/S41586-021-03292-X")
        assertEquals("cache", second.source)
        assertEquals(1, networkHits)

        // Advance clock past 30-day TTL -> cache expired, hits network again
        nowMillis += LocalBimbinganStore.CROSSREF_CACHE_TTL_MILLIS + 1000L
        val third = client.lookupByDoi("10.1038/s41586-021-03292-x")
        assertEquals("crossref", third.source)
        assertEquals(2, networkHits)
    }

    @Test
    fun `lookupByQuery parses multiple works and caches repeated query`() = runTest {
        val store = InMemoryBimbinganStore()
        var hits = 0
        val engine = MockEngine { request ->
            hits++
            assertEquals("mobile usability", request.url.parameters["query"])
            assertEquals("10", request.url.parameters["rows"])
            respond(
                content = """
                    {
                      "status": "ok",
                      "message": {
                        "items": [
                          {
                            "DOI": "10.1145/123456.789",
                            "title": ["Mobile Usability Study"],
                            "author": [{"given": "Sari", "family": "Wulandari"}],
                            "container-title": ["ACM CHI"],
                            "issued": {"date-parts": [[2024]]}
                          },
                          {
                            "DOI": "10.1109/987654.321",
                            "title": ["Offline First Mobile Design"],
                            "author": [{"given": "Budi", "family": "Santoso"}],
                            "container-title": ["IEEE Access"],
                            "published": {"date-parts": [[2025]]}
                          }
                        ]
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val client = CrossrefDirectClient(store, engine, retryDelayMillis = {})
        val res1 = client.lookupByQuery("mobile usability")
        assertEquals("crossref", res1.source)
        assertEquals(2, res1.items.size)
        assertEquals(2024, res1.items[0].publishedYear)
        assertEquals(1, hits)

        val res2 = client.lookupByQuery("  Mobile   Usability ")
        assertEquals("cache", res2.source)
        assertEquals(2, res2.items.size)
        assertEquals(1, hits)
    }

    @Test
    fun `lookupByDoi retries on 503 and returns friendly Indonesian error on 404 or offline`() = runTest {
        val store = InMemoryBimbinganStore()
        var attempts = 0
        val retryEngine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond("Service Unavailable", HttpStatusCode.ServiceUnavailable)
            } else {
                respond(
                    content = """{"message":{"DOI":"10.1000/retry-ok","title":["Recovered Paper"]}}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }
        val retryClient = CrossrefDirectClient(store, retryEngine, retryDelayMillis = {})
        val recovered = retryClient.lookupByDoi("10.1000/retry-ok")
        assertEquals(2, attempts)
        assertEquals("Recovered Paper", recovered.items.first().title)

        // 404 returns friendly Indonesian message
        val notFoundClient = CrossrefDirectClient(
            store,
            MockEngine { respond("Not Found", HttpStatusCode.NotFound) },
            retryDelayMillis = {},
        )
        val ex404 = assertFailsWith<ApiException> { notFoundClient.lookupByDoi("10.1000/missing") }
        assertEquals(404, ex404.statusCode)
        assertTrue(ex404.message.contains("DOI tidak ditemukan di Crossref"))

        // Offline IOException returns friendly Indonesian offline message
        val offlineClient = CrossrefDirectClient(
            store,
            MockEngine { throw IOException("No network") },
            retryDelayMillis = {},
        )
        val exOffline = assertFailsWith<ApiException> { offlineClient.lookupByDoi("10.1000/offline") }
        assertEquals(0, exOffline.statusCode)
        assertTrue(exOffline.message.contains("offline", ignoreCase = true))
    }
}
