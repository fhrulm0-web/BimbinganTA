package com.bimbinganta.server.repository

import com.bimbinganta.server.db.Database
import com.bimbinganta.server.db.prepareAndQuery
import com.bimbinganta.server.db.prepareAndUpdate
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.shared.model.ApprovalLinkDto
import com.bimbinganta.shared.model.ApprovalLogDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.ReviewMetaDto
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import io.ktor.http.HttpStatusCode
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

data class ApprovalTokenContext(
    val id: String,
    val sessionId: String,
    val advisorId: String,
    val tokenHash: String,
    val pinHash: String?,
    val expiresAt: Instant,
    val usedAt: Instant?,
    val isRevoked: Boolean,
    val createdAt: String,
    val meta: ReviewMetaDto,
    val approvalLog: ApprovalLogDto?,
)

class ApprovalRepository(private val db: Database, private val clock: Clock = Clock.systemUTC()) {

    fun createApprovalToken(
        sessionId: String,
        advisorId: String,
        tokenHash: String,
        pinHash: String?,
        expiresInDays: Int,
    ): ApprovalLinkDto = db.transaction { conn ->
        val id = UUID.randomUUID().toString()
        val now = clock.instant()
        val expiresAt = now.plus(expiresInDays.toLong(), ChronoUnit.DAYS)

        conn.prepareAndUpdate(
            sql = """
                INSERT INTO approval_tokens (
                    id, session_id, advisor_id, token_hash, pin_hash,
                    expires_at, used_at, is_revoked, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, NULL, 0, ?)
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, id)
            ps.setString(2, sessionId)
            ps.setString(3, advisorId)
            ps.setString(4, tokenHash)
            ps.setString(5, pinHash)
            ps.setString(6, expiresAt.toString())
            ps.setString(7, now.toString())
        }

        // Transition session status to Menunggu Konfirmasi Dosen when a review link is generated
        conn.prepareAndUpdate(
            sql = """
                UPDATE supervision_sessions
                SET approval_status = ?, updated_at = ?
                WHERE id = ?
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, ApprovalStatus.WAITING.label)
            ps.setString(2, now.toString())
            ps.setString(3, sessionId)
        }

        ApprovalLinkDto(
            id = id,
            sessionId = sessionId,
            advisorId = advisorId,
            hasPin = !pinHash.isNullOrBlank(),
            expiresAt = expiresAt.toString(),
            usedAt = null,
            isRevoked = false,
            createdAt = now.toString(),
        )
    }

    fun listTokensBySession(sessionId: String): List<ApprovalLinkDto> = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, session_id, advisor_id, pin_hash, expires_at, used_at, is_revoked, created_at
                FROM approval_tokens
                WHERE session_id = ?
                ORDER BY created_at DESC
            """.trimIndent(),
            bind = { it.setString(1, sessionId) },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    add(
                        ApprovalLinkDto(
                            id = rs.getString("id"),
                            sessionId = rs.getString("session_id"),
                            advisorId = rs.getString("advisor_id"),
                            hasPin = !rs.getString("pin_hash").isNullOrBlank(),
                            expiresAt = rs.getString("expires_at"),
                            usedAt = rs.getString("used_at"),
                            isRevoked = rs.getInt("is_revoked") == 1,
                            createdAt = rs.getString("created_at"),
                        ),
                    )
                }
            }
        }
    }

    fun getTokenOwnerStudentId(tokenId: String): String? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT p.student_id
                FROM approval_tokens t
                INNER JOIN supervision_sessions s ON s.id = t.session_id
                INNER JOIN thesis_projects p ON p.id = s.project_id
                WHERE t.id = ?
            """.trimIndent(),
            bind = { it.setString(1, tokenId) },
        ) { rs ->
            if (rs.next()) rs.getString("student_id") else null
        }
    }

    fun revokeToken(tokenId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = "UPDATE approval_tokens SET is_revoked = 1 WHERE id = ?",
            bind = { it.setString(1, tokenId) },
        ) > 0
    }

    fun findByTokenHash(tokenHash: String): ApprovalTokenContext? = db.query { conn ->
        val now = clock.instant()
        conn.prepareAndQuery(
            sql = """
                SELECT t.id, t.session_id, t.advisor_id, t.token_hash, t.pin_hash,
                       t.expires_at, t.used_at, t.is_revoked, t.created_at,
                       st.full_name AS student_name, st.nim AS student_nim, st.study_program,
                       p.title AS thesis_title,
                       a.name AS advisor_name, a.role AS advisor_role,
                       s.session_date, s.method, s.chapter_focus, s.summary_notes, s.approval_status,
                       al.id AS log_id, al.decision AS log_decision, al.advisor_note AS log_note, al.decided_at AS log_decided_at
                FROM approval_tokens t
                INNER JOIN supervision_sessions s ON s.id = t.session_id
                INNER JOIN thesis_projects p ON p.id = s.project_id
                INNER JOIN students st ON st.id = p.student_id
                INNER JOIN advisors a ON a.id = t.advisor_id
                LEFT JOIN approval_logs al ON al.approval_token_id = t.id
                WHERE t.token_hash = ?
                ORDER BY al.decided_at DESC
                LIMIT 1
            """.trimIndent(),
            bind = { it.setString(1, tokenHash) },
        ) { rs ->
            if (!rs.next()) return@prepareAndQuery null

            val expiresAtStr = rs.getString("expires_at")
            val expiresAt = Instant.parse(expiresAtStr)
            val usedAtStr = rs.getString("used_at")
            val usedAt = usedAtStr?.let { Instant.parse(it) }
            val isRevoked = rs.getInt("is_revoked") == 1
            val isExpired = now.isAfter(expiresAt)
            val pinHash = rs.getString("pin_hash")
            val logId = rs.getString("log_id")
            val approvalLog = if (logId != null) {
                ApprovalLogDto(
                    id = logId,
                    approvalTokenId = rs.getString("id"),
                    decision = ReviewDecision.fromLabel(rs.getString("log_decision")) ?: ReviewDecision.ACC,
                    advisorNote = rs.getString("log_note"),
                    decidedAt = rs.getString("log_decided_at"),
                )
            } else {
                null
            }

            ApprovalTokenContext(
                id = rs.getString("id"),
                sessionId = rs.getString("session_id"),
                advisorId = rs.getString("advisor_id"),
                tokenHash = rs.getString("token_hash"),
                pinHash = pinHash,
                expiresAt = expiresAt,
                usedAt = usedAt,
                isRevoked = isRevoked,
                createdAt = rs.getString("created_at"),
                meta = ReviewMetaDto(
                    studentName = rs.getString("student_name"),
                    studentNim = rs.getString("student_nim"),
                    studyProgram = rs.getString("study_program"),
                    thesisTitle = rs.getString("thesis_title"),
                    advisorName = rs.getString("advisor_name"),
                    advisorRole = rs.getString("advisor_role"),
                    sessionDate = rs.getString("session_date"),
                    sessionMethod = SessionMethod.fromLabel(rs.getString("method")) ?: SessionMethod.OFFLINE,
                    chapterFocus = rs.getString("chapter_focus"),
                    summaryNotes = rs.getString("summary_notes"),
                    approvalStatus = ApprovalStatus.fromLabel(rs.getString("approval_status"))
                        ?: ApprovalStatus.WAITING,
                    expiresAt = expiresAtStr,
                    requiresPin = !pinHash.isNullOrBlank(),
                    isUsed = usedAt != null,
                    isRevoked = isRevoked,
                    isExpired = isExpired,
                ),
                approvalLog = approvalLog,
            )
        }
    }

    fun countRecentFailedPinAttempts(tokenHash: String, windowMinutes: Long = 15): Int = db.query { conn ->
        val cutoff = clock.instant().minus(windowMinutes, ChronoUnit.MINUTES).toString()
        conn.prepareAndQuery(
            sql = """
                SELECT COUNT(*) AS cnt
                FROM pin_attempts
                WHERE token_hash = ? AND attempted_at >= ?
            """.trimIndent(),
            bind = { ps ->
                ps.setString(1, tokenHash)
                ps.setString(2, cutoff)
            },
        ) { rs ->
            if (rs.next()) rs.getInt("cnt") else 0
        }
    }

    fun recordFailedPinAttempt(tokenHash: String): Int = db.transaction { conn ->
        val now = clock.instant()
        conn.prepareAndUpdate(
            sql = "INSERT INTO pin_attempts (token_hash, attempted_at) VALUES (?, ?)",
        ) { ps ->
            ps.setString(1, tokenHash)
            ps.setString(2, now.toString())
        }

        val cutoff = now.minus(15, ChronoUnit.MINUTES).toString()
        conn.prepareAndQuery(
            sql = """
                SELECT COUNT(*) AS cnt
                FROM pin_attempts
                WHERE token_hash = ? AND attempted_at >= ?
            """.trimIndent(),
            bind = { ps ->
                ps.setString(1, tokenHash)
                ps.setString(2, cutoff)
            },
        ) { rs ->
            if (rs.next()) rs.getInt("cnt") else 1
        }
    }

    fun clearPinAttempts(tokenHash: String) {
        db.query { conn ->
            conn.prepareAndUpdate(
                sql = "DELETE FROM pin_attempts WHERE token_hash = ?",
                bind = { it.setString(1, tokenHash) },
            )
        }
    }

    /**
     * Atomically locks the Magic Link token, creates an ApprovalLog, updates the session status,
     * and transitions all `Selesai` revision items to `Diterima` (ACC) or `Perlu Perbaikan Ulang` (Minta Perbaikan).
     */
    fun recordDecisionAtomically(
        tokenId: String,
        sessionId: String,
        decision: ReviewDecision,
        advisorNote: String?,
    ): Pair<ApprovalLogDto, ApprovalStatus> = db.transaction { conn ->
        val now = clock.instant()
        val nowStr = now.toString()

        val updated = conn.prepareAndUpdate(
            sql = """
                UPDATE approval_tokens
                SET used_at = ?
                WHERE id = ? AND used_at IS NULL AND is_revoked = 0 AND expires_at > ?
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, nowStr)
            ps.setString(2, tokenId)
            ps.setString(3, nowStr)
        }

        if (updated == 0) {
            throw ApiException(
                HttpStatusCode.Conflict,
                "Keputusan untuk tautan review ini sudah tercatat, dicabut, atau kedaluwarsa.",
                "TOKEN_LOCKED",
            )
        }

        val logId = UUID.randomUUID().toString()
        val cleanNote = advisorNote?.trim()?.takeIf { it.isNotEmpty() }
        conn.prepareAndUpdate(
            sql = """
                INSERT INTO approval_logs (id, approval_token_id, decision, advisor_note, decided_at)
                VALUES (?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, logId)
            ps.setString(2, tokenId)
            ps.setString(3, decision.label)
            ps.setString(4, cleanNote)
            ps.setString(5, nowStr)
        }

        val newSessionStatus = when (decision) {
            ReviewDecision.ACC -> ApprovalStatus.APPROVED
            ReviewDecision.REQUEST_REVISION -> ApprovalStatus.NEEDS_REVISION
        }
        val newRevisionStatus = when (decision) {
            ReviewDecision.ACC -> RevisionStatus.ACCEPTED
            ReviewDecision.REQUEST_REVISION -> RevisionStatus.NEEDS_REWORK
        }

        conn.prepareAndUpdate(
            sql = """
                UPDATE supervision_sessions
                SET approval_status = ?, updated_at = ?
                WHERE id = ?
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, newSessionStatus.label)
            ps.setString(2, nowStr)
            ps.setString(3, sessionId)
        }

        conn.prepareAndUpdate(
            sql = """
                UPDATE revision_items
                SET status = ?, updated_at = ?
                WHERE session_id = ? AND status = ?
            """.trimIndent(),
        ) { ps ->
            ps.setString(1, newRevisionStatus.label)
            ps.setString(2, nowStr)
            ps.setString(3, sessionId)
            ps.setString(4, RevisionStatus.COMPLETED.label)
        }

        val log = ApprovalLogDto(
            id = logId,
            approvalTokenId = tokenId,
            decision = decision,
            advisorNote = cleanNote,
            decidedAt = nowStr,
        )
        log to newSessionStatus
    }
}
