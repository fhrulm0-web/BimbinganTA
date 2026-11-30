package com.bimbinganta.server.repository

import com.bimbinganta.server.db.Database
import com.bimbinganta.server.db.prepareAndQuery
import com.bimbinganta.server.db.prepareAndUpdate
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.ApprovalLogDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SupervisionSessionDto
import kotlinx.serialization.json.Json
import java.sql.Connection
import java.time.Instant
import java.util.UUID

class SessionRepository(private val db: Database, private val json: Json) {

    fun listSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: ApprovalStatus? = null,
        fromDate: String? = null,
        toDate: String? = null,
        chronologicalAsc: Boolean = false,
    ): List<SupervisionSessionDto> = db.query { conn ->
        val conditions = mutableListOf("s.project_id = ?")
        val params = mutableListOf<String>(projectId)

        if (!advisorId.isNullOrBlank()) {
            conditions.add("s.advisor_id = ?")
            params.add(advisorId.trim())
        }
        if (status != null) {
            conditions.add("s.approval_status = ?")
            params.add(status.label)
        }
        if (!fromDate.isNullOrBlank()) {
            conditions.add("s.session_date >= ?")
            params.add(fromDate.trim())
        }
        if (!toDate.isNullOrBlank()) {
            conditions.add("s.session_date <= ?")
            params.add(toDate.trim())
        }

        val order = if (chronologicalAsc) {
            "ORDER BY s.session_date ASC, s.created_at ASC"
        } else {
            "ORDER BY s.session_date DESC, s.created_at DESC"
        }

        val sql = """
            SELECT s.id, s.project_id, s.advisor_id, a.name AS advisor_name, a.role AS advisor_role,
                   s.session_date, s.method, s.chapter_focus, s.summary_notes, s.approval_status
            FROM supervision_sessions s
            INNER JOIN advisors a ON a.id = s.advisor_id
            WHERE ${conditions.joinToString(" AND ")}
            $order
        """.trimIndent()

        val rawSessions = conn.prepareAndQuery(
            sql = sql,
            bind = { ps ->
                params.forEachIndexed { idx, value -> ps.setString(idx + 1, value) }
            },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    add(
                        SupervisionSessionDto(
                            id = rs.getString("id"),
                            projectId = rs.getString("project_id"),
                            advisorId = rs.getString("advisor_id"),
                            advisorName = rs.getString("advisor_name"),
                            advisorRole = rs.getString("advisor_role"),
                            sessionDate = rs.getString("session_date"),
                            method = SessionMethod.fromLabel(rs.getString("method")) ?: SessionMethod.OFFLINE,
                            chapterFocus = rs.getString("chapter_focus"),
                            summaryNotes = rs.getString("summary_notes"),
                            approvalStatus = ApprovalStatus.fromLabel(rs.getString("approval_status"))
                                ?: ApprovalStatus.DRAFT,
                        ),
                    )
                }
            }
        }

        val hydrated = rawSessions.map { session ->
            val revisions = loadRevisionsForSession(conn, session.id)
            val activeLinks = loadActiveLinksForSession(conn, session.id)
            val latestApproval = loadLatestApprovalForSession(conn, session.id)
            session.copy(
                revisions = revisions,
                activeLinks = activeLinks,
                latestApproval = latestApproval,
            )
        }

        if (!chapter.isNullOrBlank()) {
            val target = chapter.trim()
            hydrated.filter { s ->
                s.chapterFocus.equals(target, ignoreCase = true) ||
                    s.revisions.any { r -> r.chapter.equals(target, ignoreCase = true) }
            }
        } else {
            hydrated
        }
    }

    fun getSessionById(sessionId: String): SupervisionSessionDto? = db.query { conn ->
        loadSessionById(conn, sessionId)
    }

    fun getSessionOwnerStudentId(sessionId: String): String? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT p.student_id
                FROM supervision_sessions s
                INNER JOIN thesis_projects p ON p.id = s.project_id
                WHERE s.id = ?
            """.trimIndent(),
            bind = { it.setString(1, sessionId) },
        ) { rs ->
            if (rs.next()) rs.getString("student_id") else null
        }
    }

    fun createSession(
        projectId: String,
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
    ): SupervisionSessionDto {
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO supervision_sessions (
                        id, project_id, advisor_id, session_date, method,
                        chapter_focus, summary_notes, approval_status, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, projectId)
                ps.setString(3, advisorId)
                ps.setString(4, sessionDate.trim())
                ps.setString(5, method.label)
                ps.setString(6, chapterFocus.trim())
                ps.setString(7, summaryNotes.trim())
                ps.setString(8, ApprovalStatus.DRAFT.label)
                ps.setString(9, now)
                ps.setString(10, now)
            }
        }

        return getSessionById(id)!!
    }

    fun updateSession(
        sessionId: String,
        advisorId: String?,
        sessionDate: String?,
        method: SessionMethod?,
        chapterFocus: String?,
        summaryNotes: String?,
    ): SupervisionSessionDto? {
        val existing = getSessionById(sessionId) ?: return null
        val newAdvisorId = advisorId?.trim()?.takeIf { it.isNotEmpty() } ?: existing.advisorId
        val newDate = sessionDate?.trim()?.takeIf { it.isNotEmpty() } ?: existing.sessionDate
        val newMethod = method ?: existing.method
        val newChapter = chapterFocus?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapterFocus
        val newSummary = summaryNotes?.trim() ?: existing.summaryNotes
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    UPDATE supervision_sessions
                    SET advisor_id = ?, session_date = ?, method = ?, chapter_focus = ?, summary_notes = ?, updated_at = ?
                    WHERE id = ?
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, newAdvisorId)
                ps.setString(2, newDate)
                ps.setString(3, newMethod.label)
                ps.setString(4, newChapter)
                ps.setString(5, newSummary)
                ps.setString(6, now)
                ps.setString(7, sessionId)
            }
        }

        return getSessionById(sessionId)
    }

    fun deleteSession(sessionId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = "DELETE FROM supervision_sessions WHERE id = ?",
            bind = { it.setString(1, sessionId) },
        ) > 0
    }

    fun getRevisionById(revisionId: String): RevisionItemDto? = db.query { conn ->
        loadRevisionById(conn, revisionId)
    }

    fun getRevisionOwnerInfo(revisionId: String): Pair<String, String>? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT p.student_id, p.id AS project_id
                FROM revision_items r
                INNER JOIN supervision_sessions s ON s.id = r.session_id
                INNER JOIN thesis_projects p ON p.id = s.project_id
                WHERE r.id = ?
            """.trimIndent(),
            bind = { it.setString(1, revisionId) },
        ) { rs ->
            if (rs.next()) rs.getString("student_id") to rs.getString("project_id") else null
        }
    }

    fun createRevision(
        sessionId: String,
        chapter: String,
        description: String,
        priority: RevisionPriority,
        status: RevisionStatus,
        studentProgressNote: String?,
    ): RevisionItemDto {
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()
        val cleanNote = studentProgressNote?.trim()?.takeIf { it.isNotEmpty() }

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO revision_items (
                        id, session_id, chapter, description, priority, status,
                        student_progress_note, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, sessionId)
                ps.setString(3, chapter.trim())
                ps.setString(4, description.trim())
                ps.setString(5, priority.label)
                ps.setString(6, status.label)
                ps.setString(7, cleanNote)
                ps.setString(8, now)
                ps.setString(9, now)
            }
        }

        return getRevisionById(id)!!
    }

    fun updateRevision(
        revisionId: String,
        chapter: String?,
        description: String?,
        priority: RevisionPriority?,
        status: RevisionStatus?,
        studentProgressNote: String?,
    ): RevisionItemDto? {
        val existing = getRevisionById(revisionId) ?: return null
        val newChapter = chapter?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapter
        val newDesc = description?.trim()?.takeIf { it.isNotEmpty() } ?: existing.description
        val newPriority = priority ?: existing.priority
        val newStatus = status ?: existing.status
        val newNote = if (studentProgressNote != null) {
            studentProgressNote.trim().takeIf { it.isNotEmpty() }
        } else {
            existing.studentProgressNote
        }
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    UPDATE revision_items
                    SET chapter = ?, description = ?, priority = ?, status = ?, student_progress_note = ?, updated_at = ?
                    WHERE id = ?
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, newChapter)
                ps.setString(2, newDesc)
                ps.setString(3, newPriority.label)
                ps.setString(4, newStatus.label)
                ps.setString(5, newNote)
                ps.setString(6, now)
                ps.setString(7, revisionId)
            }
        }

        return getRevisionById(revisionId)
    }

    fun deleteRevision(revisionId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = "DELETE FROM revision_items WHERE id = ?",
            bind = { it.setString(1, revisionId) },
        ) > 0
    }

    fun loadRevisionsForSession(sessionId: String): List<RevisionItemDto> = db.query { conn ->
        loadRevisionsForSession(conn, sessionId)
    }

    private fun loadSessionById(conn: Connection, sessionId: String): SupervisionSessionDto? {
        val base = conn.prepareAndQuery(
            sql = """
                SELECT s.id, s.project_id, s.advisor_id, a.name AS advisor_name, a.role AS advisor_role,
                       s.session_date, s.method, s.chapter_focus, s.summary_notes, s.approval_status
                FROM supervision_sessions s
                INNER JOIN advisors a ON a.id = s.advisor_id
                WHERE s.id = ?
            """.trimIndent(),
            bind = { it.setString(1, sessionId) },
        ) { rs ->
            if (rs.next()) {
                SupervisionSessionDto(
                    id = rs.getString("id"),
                    projectId = rs.getString("project_id"),
                    advisorId = rs.getString("advisor_id"),
                    advisorName = rs.getString("advisor_name"),
                    advisorRole = rs.getString("advisor_role"),
                    sessionDate = rs.getString("session_date"),
                    method = SessionMethod.fromLabel(rs.getString("method")) ?: SessionMethod.OFFLINE,
                    chapterFocus = rs.getString("chapter_focus"),
                    summaryNotes = rs.getString("summary_notes"),
                    approvalStatus = ApprovalStatus.fromLabel(rs.getString("approval_status"))
                        ?: ApprovalStatus.DRAFT,
                )
            } else {
                null
            }
        } ?: return null

        return base.copy(
            revisions = loadRevisionsForSession(conn, base.id),
            activeLinks = loadActiveLinksForSession(conn, base.id),
            latestApproval = loadLatestApprovalForSession(conn, base.id),
        )
    }

    private fun loadRevisionsForSession(conn: Connection, sessionId: String): List<RevisionItemDto> {
        val revisions = conn.prepareAndQuery(
            sql = """
                SELECT id, session_id, chapter, description, priority, status, student_progress_note
                FROM revision_items
                WHERE session_id = ?
                ORDER BY created_at ASC
            """.trimIndent(),
            bind = { it.setString(1, sessionId) },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    add(
                        RevisionItemDto(
                            id = rs.getString("id"),
                            sessionId = rs.getString("session_id"),
                            chapter = rs.getString("chapter"),
                            description = rs.getString("description"),
                            priority = RevisionPriority.fromLabel(rs.getString("priority"))
                                ?: RevisionPriority.MEDIUM,
                            status = RevisionStatus.fromLabel(rs.getString("status"))
                                ?: RevisionStatus.NOT_STARTED,
                            studentProgressNote = rs.getString("student_progress_note"),
                        ),
                    )
                }
            }
        }

        return revisions.map { rev ->
            rev.copy(references = loadReferencesForRevision(conn, rev.id))
        }
    }

    private fun loadRevisionById(conn: Connection, revisionId: String): RevisionItemDto? {
        val base = conn.prepareAndQuery(
            sql = """
                SELECT id, session_id, chapter, description, priority, status, student_progress_note
                FROM revision_items
                WHERE id = ?
            """.trimIndent(),
            bind = { it.setString(1, revisionId) },
        ) { rs ->
            if (rs.next()) {
                RevisionItemDto(
                    id = rs.getString("id"),
                    sessionId = rs.getString("session_id"),
                    chapter = rs.getString("chapter"),
                    description = rs.getString("description"),
                    priority = RevisionPriority.fromLabel(rs.getString("priority"))
                        ?: RevisionPriority.MEDIUM,
                    status = RevisionStatus.fromLabel(rs.getString("status"))
                        ?: RevisionStatus.NOT_STARTED,
                    studentProgressNote = rs.getString("student_progress_note"),
                )
            } else {
                null
            }
        } ?: return null

        return base.copy(references = loadReferencesForRevision(conn, base.id))
    }

    private fun loadReferencesForRevision(conn: Connection, revisionId: String): List<JournalReferenceDto> = conn.prepareAndQuery(
        sql = """
                SELECT j.id, j.project_id, j.doi, j.title, j.authors, j.container_title,
                       j.published_year, j.is_manual
                FROM journal_references j
                INNER JOIN revision_reference_links l ON l.journal_reference_id = j.id
                WHERE l.revision_item_id = ?
                ORDER BY l.created_at ASC
        """.trimIndent(),
        bind = { it.setString(1, revisionId) },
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
                        linkedRevisionIds = listOf(revisionId),
                    ),
                )
            }
        }
    }

    private fun loadActiveLinksForSession(conn: Connection, sessionId: String): List<ApprovalLinkDto> {
        val now = Instant.now()
        return conn.prepareAndQuery(
            sql = """
                SELECT id, session_id, advisor_id, pin_hash, expires_at, used_at, is_revoked, created_at
                FROM approval_tokens
                WHERE session_id = ? AND is_revoked = 0 AND used_at IS NULL
                ORDER BY created_at DESC
            """.trimIndent(),
            bind = { it.setString(1, sessionId) },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    val expiresAtStr = rs.getString("expires_at")
                    val expiresAt = runCatching { Instant.parse(expiresAtStr) }.getOrNull()
                    if (expiresAt != null && expiresAt.isAfter(now)) {
                        add(
                            ApprovalLinkDto(
                                id = rs.getString("id"),
                                sessionId = rs.getString("session_id"),
                                advisorId = rs.getString("advisor_id"),
                                hasPin = !rs.getString("pin_hash").isNullOrBlank(),
                                expiresAt = expiresAtStr,
                                usedAt = rs.getString("used_at"),
                                isRevoked = rs.getInt("is_revoked") == 1,
                                createdAt = rs.getString("created_at"),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun loadLatestApprovalForSession(conn: Connection, sessionId: String): ApprovalLogDto? = conn.prepareAndQuery(
        sql = """
                SELECT al.id, al.approval_token_id, al.decision, al.advisor_note, al.decided_at
                FROM approval_logs al
                INNER JOIN approval_tokens at ON at.id = al.approval_token_id
                WHERE at.session_id = ?
                ORDER BY al.decided_at DESC
                LIMIT 1
        """.trimIndent(),
        bind = { it.setString(1, sessionId) },
    ) { rs ->
        if (rs.next()) {
            ApprovalLogDto(
                id = rs.getString("id"),
                approvalTokenId = rs.getString("approval_token_id"),
                decision = ReviewDecision.fromLabel(rs.getString("decision")) ?: ReviewDecision.ACC,
                advisorNote = rs.getString("advisor_note"),
                decidedAt = rs.getString("decided_at"),
            )
        } else {
            null
        }
    }
}
