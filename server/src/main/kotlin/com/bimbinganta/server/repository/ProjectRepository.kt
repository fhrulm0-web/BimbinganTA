package com.bimbinganta.server.repository

import com.bimbinganta.server.db.Database
import com.bimbinganta.server.db.prepareAndQuery
import com.bimbinganta.server.db.prepareAndUpdate
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.ChapterProgressDto
import com.bimbinganta.shared.model.ProjectStatsDto
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.ThesisProjectDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.sql.ResultSet
import java.time.Instant
import java.util.UUID

class ProjectRepository(private val db: Database, private val json: Json) {

    fun getCurrentProjectByStudent(studentId: String): ThesisProjectDto? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, student_id, title, academic_year, chapters_config
                FROM thesis_projects
                WHERE student_id = ?
                ORDER BY created_at DESC
                LIMIT 1
            """.trimIndent(),
            bind = { it.setString(1, studentId) },
        ) { rs ->
            if (rs.next()) mapProject(rs) else null
        }
    }

    fun getProjectById(projectId: String): ThesisProjectDto? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, student_id, title, academic_year, chapters_config
                FROM thesis_projects
                WHERE id = ?
            """.trimIndent(),
            bind = { it.setString(1, projectId) },
        ) { rs ->
            if (rs.next()) mapProject(rs) else null
        }
    }

    fun createProject(studentId: String, title: String, academicYear: String, chaptersConfig: List<String>?): ThesisProjectDto {
        val id = UUID.randomUUID().toString()
        val chapters = chaptersConfig
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?: BimbinganConstants.DEFAULT_CHAPTERS
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO thesis_projects (id, student_id, title, academic_year, chapters_config, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, studentId)
                ps.setString(3, title.trim())
                ps.setString(4, academicYear.trim())
                ps.setString(5, json.encodeToString(chapters))
                ps.setString(6, now)
                ps.setString(7, now)
            }
        }

        return ThesisProjectDto(
            id = id,
            studentId = studentId,
            title = title.trim(),
            academicYear = academicYear.trim(),
            chaptersConfig = chapters,
        )
    }

    fun updateProject(projectId: String, title: String?, academicYear: String?, chaptersConfig: List<String>?): ThesisProjectDto? {
        val existing = getProjectById(projectId) ?: return null
        val newTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
        val newYear = academicYear?.trim()?.takeIf { it.isNotEmpty() } ?: existing.academicYear
        val newChapters = chaptersConfig
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?: existing.chaptersConfig
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    UPDATE thesis_projects
                    SET title = ?, academic_year = ?, chapters_config = ?, updated_at = ?
                    WHERE id = ?
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, newTitle)
                ps.setString(2, newYear)
                ps.setString(3, json.encodeToString(newChapters))
                ps.setString(4, now)
                ps.setString(5, projectId)
            }
        }

        return existing.copy(
            title = newTitle,
            academicYear = newYear,
            chaptersConfig = newChapters,
        )
    }

    fun listAdvisors(projectId: String): List<AdvisorDto> = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, project_id, role, name, nidn_nip
                FROM advisors
                WHERE project_id = ?
                ORDER BY role ASC, created_at ASC
            """.trimIndent(),
            bind = { it.setString(1, projectId) },
        ) { rs ->
            buildList {
                while (rs.next()) {
                    add(mapAdvisor(rs))
                }
            }
        }
    }

    fun getAdvisorById(advisorId: String): AdvisorDto? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, project_id, role, name, nidn_nip
                FROM advisors
                WHERE id = ?
            """.trimIndent(),
            bind = { it.setString(1, advisorId) },
        ) { rs ->
            if (rs.next()) mapAdvisor(rs) else null
        }
    }

    fun createAdvisor(projectId: String, role: String, name: String, nidnNip: String?): AdvisorDto {
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()
        val cleanNidn = nidnNip?.trim()?.takeIf { it.isNotEmpty() }

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO advisors (id, project_id, role, name, nidn_nip, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, projectId)
                ps.setString(3, role.trim())
                ps.setString(4, name.trim())
                ps.setString(5, cleanNidn)
                ps.setString(6, now)
            }
        }

        return AdvisorDto(
            id = id,
            projectId = projectId,
            role = role.trim(),
            name = name.trim(),
            nidnNip = cleanNidn,
        )
    }

    fun updateAdvisor(advisorId: String, role: String?, name: String?, nidnNip: String?): AdvisorDto? {
        val existing = getAdvisorById(advisorId) ?: return null
        val newRole = role?.trim()?.takeIf { it.isNotEmpty() } ?: existing.role
        val newName = name?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name
        val newNidn = if (nidnNip != null) nidnNip.trim().takeIf { it.isNotEmpty() } else existing.nidnNip

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    UPDATE advisors
                    SET role = ?, name = ?, nidn_nip = ?
                    WHERE id = ?
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, newRole)
                ps.setString(2, newName)
                ps.setString(3, newNidn)
                ps.setString(4, advisorId)
            }
        }

        return existing.copy(role = newRole, name = newName, nidnNip = newNidn)
    }

    fun deleteAdvisor(advisorId: String): Boolean = db.query { conn ->
        conn.prepareAndUpdate(
            sql = "DELETE FROM advisors WHERE id = ?",
            bind = { it.setString(1, advisorId) },
        ) > 0
    }

    fun computeProjectStats(project: ThesisProjectDto): ProjectStatsDto = db.query { conn ->
        var totalSessions = 0
        var accSessions = 0
        conn.prepareAndQuery(
            sql = "SELECT approval_status FROM supervision_sessions WHERE project_id = ?",
            bind = { it.setString(1, project.id) },
        ) { rs ->
            while (rs.next()) {
                totalSessions++
                if (ApprovalStatus.fromLabel(rs.getString("approval_status")) == ApprovalStatus.APPROVED) {
                    accSessions++
                }
            }
        }

        val chapterTotals = LinkedHashMap<String, Pair<Int, Int>>()
        project.chaptersConfig.forEach { ch -> chapterTotals[ch] = 0 to 0 }

        var totalRevisions = 0
        var completedRevisions = 0

        conn.prepareAndQuery(
            sql = """
                SELECT r.chapter, r.status
                FROM revision_items r
                INNER JOIN supervision_sessions s ON s.id = r.session_id
                WHERE s.project_id = ?
            """.trimIndent(),
            bind = { it.setString(1, project.id) },
        ) { rs ->
            while (rs.next()) {
                val chapter = rs.getString("chapter")
                val status = RevisionStatus.fromLabel(rs.getString("status")) ?: RevisionStatus.NOT_STARTED
                totalRevisions++
                val isDone = status.isDone
                if (isDone) completedRevisions++
                val (curTotal, curDone) = chapterTotals[chapter] ?: (0 to 0)
                chapterTotals[chapter] = (curTotal + 1) to (curDone + if (isDone) 1 else 0)
            }
        }

        val byChapter = chapterTotals.map { (chapter, counts) ->
            val (total, completed) = counts
            val pct = if (total > 0) (completed * 100) / total else 0
            ChapterProgressDto(
                chapter = chapter,
                total = total,
                completed = completed,
                percentage = pct,
            )
        }

        ProjectStatsDto(
            totalSessions = totalSessions,
            accSessions = accSessions,
            totalRevisions = totalRevisions,
            completedRevisions = completedRevisions,
            byChapter = byChapter,
        )
    }

    private fun mapProject(rs: ResultSet): ThesisProjectDto {
        val chaptersJson = rs.getString("chapters_config")
        val chapters = runCatching { json.decodeFromString<List<String>>(chaptersJson) }
            .getOrDefault(BimbinganConstants.DEFAULT_CHAPTERS)
        return ThesisProjectDto(
            id = rs.getString("id"),
            studentId = rs.getString("student_id"),
            title = rs.getString("title"),
            academicYear = rs.getString("academic_year"),
            chaptersConfig = chapters,
        )
    }

    private fun mapAdvisor(rs: ResultSet): AdvisorDto = AdvisorDto(
        id = rs.getString("id"),
        projectId = rs.getString("project_id"),
        role = rs.getString("role"),
        name = rs.getString("name"),
        nidnNip = rs.getString("nidn_nip"),
    )
}
