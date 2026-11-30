package com.bimbinganta.server.repository

import com.bimbinganta.server.db.Database
import com.bimbinganta.server.db.prepareAndQuery
import com.bimbinganta.server.db.prepareAndUpdate
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.util.DoiNormalizer
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.sql.SQLException
import java.sql.Types
import java.time.Instant
import java.util.UUID

data class CacheEntry(val cacheKey: String, val cacheType: String, val payloadJson: String, val fetchedAt: Instant, val expiresAt: Instant)

class JournalRepository(private val db: Database, private val json: Json) {

    fun listReferences(projectId: String): List<JournalReferenceDto> = db.query { conn ->
        val refs = conn.prepareAndQuery(
            sql = """
                SELECT id, project_id, doi, title, authors, container_title, published_year, is_manual
                FROM journal_references
                WHERE project_id = ?
                ORDER BY created_at DESC
            """.trimIndent(),
            bind = { it.setString(1, projectId) },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    val doi = rs.getString("doi")
                    val yearVal = rs.getObject("published_year")?.let { (it as Number).toInt() }
                    val authorsJson = rs.getString("authors") ?: "[]"
                    val authors = runCatching {
                        json.decodeFromString<List<JournalAuthorDto>>(authorsJson)
                    }.getOrDefault(emptyList())
                    add(
                        JournalReferenceDto(
                            id = rs.getString("id"),
                            projectId = rs.getString("project_id"),
                            doi = doi,
                            title = rs.getString("title"),
                            authors = authors,
                            containerTitle = rs.getString("container_title"),
                            publishedYear = yearVal,
                            isManual = rs.getInt("is_manual") == 1,
                            url = doi?.takeIf { it.isNotBlank() }?.let { "https://doi.org/$it" },
                        ),
                    )
                }
            }
        }

        val linksByRefId = HashMap<String, MutableList<String>>()
        conn.prepareAndQuery(
            sql = """
                SELECT l.journal_reference_id, l.revision_item_id
                FROM revision_reference_links l
                INNER JOIN journal_references j ON j.id = l.journal_reference_id
                WHERE j.project_id = ?
            """.trimIndent(),
            bind = { it.setString(1, projectId) },
        ) { rs ->
            while (rs.next()) {
                linksByRefId.getOrPut(rs.getString("journal_reference_id")) { mutableListOf() }
                    .add(rs.getString("revision_item_id"))
            }
        }

        refs.map { ref ->
            ref.copy(linkedRevisionIds = linksByRefId[ref.id].orEmpty())
        }
    }

    fun getReferenceOwnerInfo(referenceId: String): Pair<String, String>? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT p.student_id, j.project_id
                FROM journal_references j
                INNER JOIN thesis_projects p ON p.id = j.project_id
                WHERE j.id = ?
            """.trimIndent(),
            bind = { it.setString(1, referenceId) },
        ) { rs ->
            if (rs.next()) rs.getString("student_id") to rs.getString("project_id") else null
        }
    }

    fun createReference(
        projectId: String,
        rawDoi: String?,
        title: String,
        authors: List<JournalAuthorDto>,
        containerTitle: String?,
        publishedYear: Int?,
        isManual: Boolean,
        rawCrossrefMeta: String? = null,
    ): JournalReferenceDto {
        val normalizedDoi = rawDoi?.let { DoiNormalizer.normalize(it) }?.takeIf { it.isNotEmpty() }
        val canonicalDoi = normalizedDoi?.lowercase()
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()
        val cleanContainer = containerTitle?.trim()?.takeIf { it.isNotEmpty() }

        try {
            db.query { conn ->
                if (canonicalDoi != null) {
                    val exists = conn.prepareAndQuery(
                        sql = """
                            SELECT 1 FROM journal_references
                            WHERE project_id = ? AND doi_canonical = ?
                            LIMIT 1
                        """.trimIndent(),
                        bind = { ps ->
                            ps.setString(1, projectId)
                            ps.setString(2, canonicalDoi)
                        },
                    ) { it.next() }
                    if (exists) {
                        throw ApiException(
                            HttpStatusCode.Conflict,
                            "Jurnal dengan DOI $normalizedDoi sudah tersimpan di pustaka proyek ini.",
                            "DUPLICATE_DOI",
                        )
                    }
                }

                conn.prepareAndUpdate(
                    sql = """
                        INSERT INTO journal_references (
                            id, project_id, doi, doi_canonical, title, authors,
                            container_title, published_year, raw_crossref_meta, is_manual, created_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                ) { ps ->
                    ps.setString(1, id)
                    ps.setString(2, projectId)
                    ps.setString(3, normalizedDoi)
                    ps.setString(4, canonicalDoi)
                    ps.setString(5, title.trim())
                    ps.setString(6, json.encodeToString(authors))
                    ps.setString(7, cleanContainer)
                    if (publishedYear != null) ps.setInt(8, publishedYear) else ps.setNull(8, Types.INTEGER)
                    ps.setString(9, rawCrossrefMeta)
                    ps.setInt(10, if (isManual) 1 else 0)
                    ps.setString(11, now)
                }
            }
        } catch (e: SQLException) {
            if (e.message?.contains("UNIQUE", ignoreCase = true) == true) {
                throw ApiException(
                    HttpStatusCode.Conflict,
                    "Jurnal dengan DOI tersebut sudah tersimpan di pustaka proyek ini.",
                    "DUPLICATE_DOI",
                )
            }
            throw e
        }

        return JournalReferenceDto(
            id = id,
            projectId = projectId,
            doi = normalizedDoi,
            title = title.trim(),
            authors = authors,
            containerTitle = cleanContainer,
            publishedYear = publishedYear,
            isManual = isManual,
            url = normalizedDoi?.let { "https://doi.org/$it" },
            linkedRevisionIds = emptyList(),
        )
    }

    fun deleteReference(referenceId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = "DELETE FROM journal_references WHERE id = ?",
            bind = { it.setString(1, referenceId) },
        ) > 0
    }

    fun linkReferenceToRevision(revisionItemId: String, journalReferenceId: String, contextNote: String?): RevisionReferenceLinkDto =
        db.transaction { conn ->
            val cleanNote = contextNote?.trim()?.takeIf { it.isNotEmpty() }
            val existing = conn.prepareAndQuery(
                sql = """
                SELECT id, revision_item_id, journal_reference_id, context_note
                FROM revision_reference_links
                WHERE revision_item_id = ? AND journal_reference_id = ?
                """.trimIndent(),
                bind = { ps ->
                    ps.setString(1, revisionItemId)
                    ps.setString(2, journalReferenceId)
                },
            ) { rs ->
                if (rs.next()) {
                    RevisionReferenceLinkDto(
                        id = rs.getString("id"),
                        revisionItemId = rs.getString("revision_item_id"),
                        journalReferenceId = rs.getString("journal_reference_id"),
                        contextNote = rs.getString("context_note"),
                    )
                } else {
                    null
                }
            }

            if (existing != null) {
                if (cleanNote != null && cleanNote != existing.contextNote) {
                    conn.prepareAndUpdate(
                        sql = "UPDATE revision_reference_links SET context_note = ? WHERE id = ?",
                    ) { ps ->
                        ps.setString(1, cleanNote)
                        ps.setString(2, existing.id)
                    }
                    return@transaction existing.copy(contextNote = cleanNote)
                }
                return@transaction existing
            }

            val id = UUID.randomUUID().toString()
            val now = Instant.now().toString()
            conn.prepareAndUpdate(
                sql = """
                INSERT INTO revision_reference_links (id, revision_item_id, journal_reference_id, context_note, created_at)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, revisionItemId)
                ps.setString(3, journalReferenceId)
                ps.setString(4, cleanNote)
                ps.setString(5, now)
            }

            RevisionReferenceLinkDto(
                id = id,
                revisionItemId = revisionItemId,
                journalReferenceId = journalReferenceId,
                contextNote = cleanNote,
            )
        }

    fun unlinkReferenceFromRevision(revisionItemId: String, journalReferenceId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = """
                DELETE FROM revision_reference_links
                WHERE revision_item_id = ? AND journal_reference_id = ?
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, revisionItemId)
            ps.setString(2, journalReferenceId)
        } > 0
    }

    fun getCache(cacheKey: String, now: Instant): CacheEntry? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT cache_key, cache_type, payload_json, fetched_at, expires_at
                FROM crossref_cache
                WHERE cache_key = ?
            """.trimIndent(),
            bind = { it.setString(1, cacheKey) },
        ) { rs ->
            if (rs.next()) {
                val fetchedAt = Instant.parse(rs.getString("fetched_at"))
                val expiresAt = Instant.parse(rs.getString("expires_at"))
                if (expiresAt.isAfter(now)) {
                    CacheEntry(
                        cacheKey = rs.getString("cache_key"),
                        cacheType = rs.getString("cache_type"),
                        payloadJson = rs.getString("payload_json"),
                        fetchedAt = fetchedAt,
                        expiresAt = expiresAt,
                    )
                } else {
                    null
                }
            } else {
                null
            }
        }
    }

    fun putCache(cacheKey: String, cacheType: String, payloadJson: String, fetchedAt: Instant, expiresAt: Instant) {
        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO crossref_cache (cache_key, cache_type, payload_json, fetched_at, expires_at)
                    VALUES (?, ?, ?, ?, ?)
                    ON CONFLICT(cache_key) DO UPDATE SET
                        cache_type = excluded.cache_type,
                        payload_json = excluded.payload_json,
                        fetched_at = excluded.fetched_at,
                        expires_at = excluded.expires_at
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, cacheKey)
                ps.setString(2, cacheType)
                ps.setString(3, payloadJson)
                ps.setString(4, fetchedAt.toString())
                ps.setString(5, expiresAt.toString())
            }
        }
    }
}
