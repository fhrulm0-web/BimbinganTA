package com.bimbinganta.android.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalLogDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.ChapterProgressDto
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ProjectStatsDto
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionReferenceLinkDto
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import com.bimbinganta.shared.util.DoiNormalizer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

interface LocalBimbinganStore {
    fun listStudents(): List<StudentDto>
    fun getStudentById(studentId: String): StudentDto?
    fun createStudent(fullName: String, nim: String, studyProgram: String, email: String?): StudentDto

    fun getCurrentProject(studentId: String): ProjectCurrentResponse
    fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto
    fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto

    fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto
    fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto
    fun deleteAdvisor(advisorId: String)

    fun getSessions(
        projectId: String,
        advisorId: String? = null,
        chapter: String? = null,
        status: String? = null,
    ): List<SupervisionSessionDto>

    fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto
    fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto
    fun deleteSession(sessionId: String)
    fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String? = null): SupervisionSessionDto

    fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto
    fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto
    fun deleteRevision(revisionId: String)

    fun getReferences(projectId: String): List<JournalReferenceDto>
    fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto
    fun deleteReference(referenceId: String)

    fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto

    fun unlinkReferenceFromRevision(revisionId: String, referenceId: String)

    fun getCrossrefCache(cacheKey: String, nowEpochMillis: Long): String?
    fun putCrossrefCache(cacheKey: String, payloadJson: String, nowEpochMillis: Long)

    fun seedDemoData(): StudentDto

    companion object {
        const val CROSSREF_CACHE_TTL_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L
    }
}

class SqliteBimbinganStore(context: Context, dbName: String = DB_NAME) :
    SQLiteOpenHelper(context, dbName, null, DB_VERSION),
    LocalBimbinganStore {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE students (
                id TEXT PRIMARY KEY,
                email TEXT NOT NULL,
                full_name TEXT NOT NULL,
                nim TEXT NOT NULL,
                study_program TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE thesis_projects (
                id TEXT PRIMARY KEY,
                student_id TEXT NOT NULL,
                title TEXT NOT NULL,
                academic_year TEXT NOT NULL,
                chapters_config TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE advisors (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL,
                role TEXT NOT NULL,
                name TEXT NOT NULL,
                nidn_nip TEXT,
                FOREIGN KEY(project_id) REFERENCES thesis_projects(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE supervision_sessions (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL,
                advisor_id TEXT NOT NULL,
                session_date TEXT NOT NULL,
                method TEXT NOT NULL,
                chapter_focus TEXT NOT NULL,
                summary_notes TEXT NOT NULL,
                approval_status TEXT NOT NULL,
                latest_decision TEXT,
                latest_advisor_note TEXT,
                latest_decided_at TEXT,
                FOREIGN KEY(project_id) REFERENCES thesis_projects(id) ON DELETE CASCADE,
                FOREIGN KEY(advisor_id) REFERENCES advisors(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE revision_items (
                id TEXT PRIMARY KEY,
                session_id TEXT NOT NULL,
                chapter TEXT NOT NULL,
                description TEXT NOT NULL,
                priority TEXT NOT NULL,
                status TEXT NOT NULL,
                student_progress_note TEXT,
                FOREIGN KEY(session_id) REFERENCES supervision_sessions(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE journal_references (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL,
                doi TEXT,
                doi_canonical TEXT,
                title TEXT NOT NULL,
                authors_json TEXT NOT NULL,
                container_title TEXT,
                published_year INTEGER,
                is_manual INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(project_id) REFERENCES thesis_projects(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX idx_journal_ref_project_doi
            ON journal_references(project_id, doi_canonical)
            WHERE doi_canonical IS NOT NULL AND doi_canonical != ''
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE revision_reference_links (
                id TEXT PRIMARY KEY,
                revision_item_id TEXT NOT NULL,
                journal_reference_id TEXT NOT NULL,
                context_note TEXT,
                UNIQUE(revision_item_id, journal_reference_id),
                FOREIGN KEY(revision_item_id) REFERENCES revision_items(id) ON DELETE CASCADE,
                FOREIGN KEY(journal_reference_id) REFERENCES journal_references(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE crossref_cache (
                cache_key TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL,
                cached_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial version 1
    }

    override fun listStudents(): List<StudentDto> {
        val db = readableDatabase
        val result = mutableListOf<StudentDto>()
        db.rawQuery(
            "SELECT id, email, full_name, nim, study_program FROM students ORDER BY created_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    StudentDto(
                        id = c.getString(0),
                        email = c.getString(1),
                        fullName = c.getString(2),
                        nim = c.getString(3),
                        studyProgram = c.getString(4),
                    ),
                )
            }
        }
        return result
    }

    override fun getStudentById(studentId: String): StudentDto? {
        val db = readableDatabase
        return db.rawQuery(
            "SELECT id, email, full_name, nim, study_program FROM students WHERE id = ?",
            arrayOf(studentId),
        ).use { c ->
            if (c.moveToFirst()) {
                StudentDto(
                    id = c.getString(0),
                    email = c.getString(1),
                    fullName = c.getString(2),
                    nim = c.getString(3),
                    studyProgram = c.getString(4),
                )
            } else {
                null
            }
        }
    }

    override fun createStudent(fullName: String, nim: String, studyProgram: String, email: String?): StudentDto {
        val cleanName = fullName.trim()
        val cleanNim = nim.trim()
        val cleanProdi = studyProgram.trim()
        val resolvedEmail = email?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${cleanNim.lowercase().replace(Regex("[^a-z0-9]"), "")}@mahasiswa.local"
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("email", resolvedEmail)
            put("full_name", cleanName)
            put("nim", cleanNim)
            put("study_program", cleanProdi)
            put("created_at", Instant.now().toString())
        }
        writableDatabase.insertOrThrow("students", null, values)
        return StudentDto(
            id = id,
            email = resolvedEmail,
            fullName = cleanName,
            nim = cleanNim,
            studyProgram = cleanProdi,
        )
    }

    override fun getCurrentProject(studentId: String): ProjectCurrentResponse {
        val db = readableDatabase
        val project = db.rawQuery(
            "SELECT id, student_id, title, academic_year, chapters_config FROM thesis_projects WHERE student_id = ? ORDER BY created_at DESC LIMIT 1",
            arrayOf(studentId),
        ).use { c ->
            if (c.moveToFirst()) {
                val chapters = runCatching {
                    json.decodeFromString<List<String>>(c.getString(4))
                }.getOrDefault(BimbinganConstants.DEFAULT_CHAPTERS)
                ThesisProjectDto(
                    id = c.getString(0),
                    studentId = c.getString(1),
                    title = c.getString(2),
                    academicYear = c.getString(3),
                    chaptersConfig = chapters.ifEmpty { BimbinganConstants.DEFAULT_CHAPTERS },
                )
            } else {
                null
            }
        } ?: return ProjectCurrentResponse()

        val advisors = getAdvisorsInternal(db, project.id)
        val sessions = getSessions(project.id)
        val stats = buildProjectStats(project.chaptersConfig, sessions)
        return ProjectCurrentResponse(project = project, advisors = advisors, stats = stats)
    }

    override fun createProject(studentId: String, request: CreateProjectRequest): ThesisProjectDto {
        val chapters = request.chaptersConfig?.takeIf { it.isNotEmpty() } ?: BimbinganConstants.DEFAULT_CHAPTERS
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("student_id", studentId)
            put("title", request.title.trim())
            put("academic_year", request.academicYear.trim())
            put("chapters_config", json.encodeToString(chapters))
            put("created_at", Instant.now().toString())
        }
        writableDatabase.insertOrThrow("thesis_projects", null, values)
        return ThesisProjectDto(
            id = id,
            studentId = studentId,
            title = request.title.trim(),
            academicYear = request.academicYear.trim(),
            chaptersConfig = chapters,
        )
    }

    override fun updateProject(projectId: String, request: UpdateProjectRequest): ThesisProjectDto {
        val db = writableDatabase
        val existing = getProjectByIdInternal(db, projectId)
            ?: throw ApiException(404, "Proyek Tugas Akhir tidak ditemukan.")
        val updated = existing.copy(
            title = request.title?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title,
            academicYear = request.academicYear?.trim()?.takeIf { it.isNotEmpty() } ?: existing.academicYear,
            chaptersConfig = request.chaptersConfig?.takeIf { it.isNotEmpty() } ?: existing.chaptersConfig,
        )
        val values = ContentValues().apply {
            put("title", updated.title)
            put("academic_year", updated.academicYear)
            put("chapters_config", json.encodeToString(updated.chaptersConfig))
        }
        db.update("thesis_projects", values, "id = ?", arrayOf(projectId))
        return updated
    }

    override fun createAdvisor(projectId: String, request: CreateAdvisorRequest): AdvisorDto {
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("project_id", projectId)
            put("role", request.role.trim())
            put("name", request.name.trim())
            put("nidn_nip", request.nidnNip?.trim()?.takeIf { it.isNotEmpty() })
        }
        writableDatabase.insertOrThrow("advisors", null, values)
        return AdvisorDto(
            id = id,
            projectId = projectId,
            role = request.role.trim(),
            name = request.name.trim(),
            nidnNip = request.nidnNip?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    override fun updateAdvisor(advisorId: String, request: UpdateAdvisorRequest): AdvisorDto {
        val db = writableDatabase
        val existing = getAdvisorByIdInternal(db, advisorId)
            ?: throw ApiException(404, "Data dosen pembimbing tidak ditemukan.")
        val updated = existing.copy(
            role = request.role?.trim()?.takeIf { it.isNotEmpty() } ?: existing.role,
            name = request.name?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name,
            nidnNip = if (request.nidnNip != null) request.nidnNip?.trim()?.takeIf { it.isNotEmpty() } else existing.nidnNip,
        )
        val values = ContentValues().apply {
            put("role", updated.role)
            put("name", updated.name)
            put("nidn_nip", updated.nidnNip)
        }
        db.update("advisors", values, "id = ?", arrayOf(advisorId))
        return updated
    }

    override fun deleteAdvisor(advisorId: String) {
        writableDatabase.delete("advisors", "id = ?", arrayOf(advisorId))
    }

    override fun getSessions(projectId: String, advisorId: String?, chapter: String?, status: String?): List<SupervisionSessionDto> {
        val db = readableDatabase
        val advisorsById = getAdvisorsInternal(db, projectId).associateBy { it.id }
        val refsById = getReferences(projectId).associateBy { it.id }

        val whereClauses = mutableListOf("project_id = ?")
        val args = mutableListOf(projectId)
        if (!advisorId.isNullOrBlank()) {
            whereClauses.add("advisor_id = ?")
            args.add(advisorId)
        }
        if (!chapter.isNullOrBlank()) {
            whereClauses.add("chapter_focus = ?")
            args.add(chapter)
        }
        if (!status.isNullOrBlank()) {
            whereClauses.add("approval_status = ?")
            args.add(status)
        }

        val sessions = mutableListOf<SupervisionSessionDto>()
        db.rawQuery(
            """
            SELECT id, project_id, advisor_id, session_date, method, chapter_focus,
                   summary_notes, approval_status, latest_decision, latest_advisor_note, latest_decided_at
            FROM supervision_sessions
            WHERE ${whereClauses.joinToString(" AND ")}
            ORDER BY session_date DESC, rowid DESC
            """.trimIndent(),
            args.toTypedArray(),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val advId = c.getString(2)
                val adv = advisorsById[advId]
                val method = SessionMethod.fromLabel(c.getString(4)) ?: SessionMethod.OFFLINE
                val approvalStatus = ApprovalStatus.fromLabel(c.getString(7)) ?: ApprovalStatus.DRAFT
                val decisionRaw = c.getString(8)
                val latestDecision = ReviewDecision.fromLabel(decisionRaw)
                val latestLog = if (latestDecision != null) {
                    ApprovalLogDto(
                        id = "log-$id",
                        approvalTokenId = "local-$id",
                        decision = latestDecision,
                        advisorNote = c.getString(9),
                        decidedAt = c.getString(10) ?: "",
                    )
                } else {
                    null
                }
                val revisions = getRevisionsForSessionInternal(db, id, refsById)
                sessions.add(
                    SupervisionSessionDto(
                        id = id,
                        projectId = c.getString(1),
                        advisorId = advId,
                        advisorName = adv?.name ?: "Pembimbing",
                        advisorRole = adv?.role ?: "",
                        sessionDate = c.getString(3),
                        method = method,
                        chapterFocus = c.getString(5),
                        summaryNotes = c.getString(6),
                        approvalStatus = approvalStatus,
                        revisions = revisions,
                        activeLinks = emptyList(),
                        latestApproval = latestLog,
                    ),
                )
            }
        }
        return sessions
    }

    override fun createSession(projectId: String, request: CreateSessionRequest): SupervisionSessionDto {
        val db = writableDatabase
        val adv = getAdvisorByIdInternal(db, request.advisorId)
            ?: throw ApiException(400, "Dosen pembimbing tidak valid.")
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("project_id", projectId)
            put("advisor_id", request.advisorId)
            put("session_date", request.sessionDate.trim())
            put("method", request.method.label)
            put("chapter_focus", request.chapterFocus.trim())
            put("summary_notes", request.summaryNotes.trim())
            put("approval_status", ApprovalStatus.DRAFT.label)
        }
        db.insertOrThrow("supervision_sessions", null, values)
        return SupervisionSessionDto(
            id = id,
            projectId = projectId,
            advisorId = adv.id,
            advisorName = adv.name,
            advisorRole = adv.role,
            sessionDate = request.sessionDate.trim(),
            method = request.method,
            chapterFocus = request.chapterFocus.trim(),
            summaryNotes = request.summaryNotes.trim(),
            approvalStatus = ApprovalStatus.DRAFT,
        )
    }

    override fun updateSession(sessionId: String, request: UpdateSessionRequest): SupervisionSessionDto {
        val db = writableDatabase
        val existing = getSessionByIdInternal(db, sessionId)
            ?: throw ApiException(404, "Sesi bimbingan tidak ditemukan.")
        val nextAdvisorId = request.advisorId?.takeIf { it.isNotBlank() } ?: existing.advisorId
        val values = ContentValues().apply {
            put("advisor_id", nextAdvisorId)
            put("session_date", request.sessionDate?.trim()?.takeIf { it.isNotEmpty() } ?: existing.sessionDate)
            put("method", (request.method ?: existing.method).label)
            put("chapter_focus", request.chapterFocus?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapterFocus)
            put("summary_notes", request.summaryNotes?.trim()?.takeIf { it.isNotEmpty() } ?: existing.summaryNotes)
        }
        db.update("supervision_sessions", values, "id = ?", arrayOf(sessionId))
        return getSessionByIdInternal(db, sessionId)!!
    }

    override fun deleteSession(sessionId: String) {
        writableDatabase.delete("supervision_sessions", "id = ?", arrayOf(sessionId))
    }

    override fun recordSessionDecision(sessionId: String, status: ApprovalStatus, advisorNote: String?): SupervisionSessionDto {
        val cleanNote = advisorNote?.trim()?.takeIf { it.isNotEmpty() }
        if (status == ApprovalStatus.NEEDS_REVISION && cleanNote.isNullOrBlank()) {
            throw ApiException(400, "Catatan perbaikan dosen wajib diisi saat menandai Perlu Perbaikan.")
        }
        val db = writableDatabase
        val existing = getSessionByIdInternal(db, sessionId)
            ?: throw ApiException(404, "Sesi bimbingan tidak ditemukan.")

        db.beginTransaction()
        try {
            val now = Instant.now().toString()
            val values = ContentValues().apply {
                put("approval_status", status.label)
                when (status) {
                    ApprovalStatus.APPROVED -> {
                        put("latest_decision", ReviewDecision.ACC.label)
                        put("latest_advisor_note", cleanNote)
                        put("latest_decided_at", now)
                    }
                    ApprovalStatus.NEEDS_REVISION -> {
                        put("latest_decision", ReviewDecision.REQUEST_REVISION.label)
                        put("latest_advisor_note", cleanNote)
                        put("latest_decided_at", now)
                    }
                    ApprovalStatus.DRAFT, ApprovalStatus.WAITING -> {
                        // Preserve any previous approval log when merely changing waiting/draft status
                    }
                }
            }
            db.update("supervision_sessions", values, "id = ?", arrayOf(sessionId))

            // Sinkronkan item revisi berstatus Selesai saat keputusan dosen dicatat
            if (status == ApprovalStatus.APPROVED) {
                val revUpdate = ContentValues().apply { put("status", RevisionStatus.ACCEPTED.label) }
                db.update(
                    "revision_items",
                    revUpdate,
                    "session_id = ? AND status = ?",
                    arrayOf(sessionId, RevisionStatus.COMPLETED.label),
                )
            } else if (status == ApprovalStatus.NEEDS_REVISION) {
                val revUpdate = ContentValues().apply { put("status", RevisionStatus.NEEDS_REWORK.label) }
                db.update(
                    "revision_items",
                    revUpdate,
                    "session_id = ? AND status = ?",
                    arrayOf(sessionId, RevisionStatus.COMPLETED.label),
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getSessionByIdInternal(db, existing.id)!!
    }

    override fun createRevision(sessionId: String, request: CreateRevisionRequest): RevisionItemDto {
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("session_id", sessionId)
            put("chapter", request.chapter.trim())
            put("description", request.description.trim())
            put("priority", request.priority.label)
            put("status", request.status.label)
            put("student_progress_note", request.studentProgressNote?.trim()?.takeIf { it.isNotEmpty() })
        }
        writableDatabase.insertOrThrow("revision_items", null, values)
        return RevisionItemDto(
            id = id,
            sessionId = sessionId,
            chapter = request.chapter.trim(),
            description = request.description.trim(),
            priority = request.priority,
            status = request.status,
            studentProgressNote = request.studentProgressNote?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    override fun updateRevision(revisionId: String, request: UpdateRevisionRequest): RevisionItemDto {
        val db = writableDatabase
        val existing = getRevisionByIdInternal(db, revisionId)
            ?: throw ApiException(404, "Item revisi tidak ditemukan.")
        val updated = existing.copy(
            chapter = request.chapter?.trim()?.takeIf { it.isNotEmpty() } ?: existing.chapter,
            description = request.description?.trim()?.takeIf { it.isNotEmpty() } ?: existing.description,
            priority = request.priority ?: existing.priority,
            status = request.status ?: existing.status,
            studentProgressNote = if (request.studentProgressNote != null) {
                request.studentProgressNote?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                existing.studentProgressNote
            },
        )
        val values = ContentValues().apply {
            put("chapter", updated.chapter)
            put("description", updated.description)
            put("priority", updated.priority.label)
            put("status", updated.status.label)
            put("student_progress_note", updated.studentProgressNote)
        }
        db.update("revision_items", values, "id = ?", arrayOf(revisionId))
        return updated
    }

    override fun deleteRevision(revisionId: String) {
        writableDatabase.delete("revision_items", "id = ?", arrayOf(revisionId))
    }

    override fun getReferences(projectId: String): List<JournalReferenceDto> {
        val db = readableDatabase
        val linksByRefId = mutableMapOf<String, MutableList<String>>()
        db.rawQuery(
            """
            SELECT l.journal_reference_id, l.revision_item_id
            FROM revision_reference_links l
            JOIN journal_references r ON r.id = l.journal_reference_id
            WHERE r.project_id = ?
            """.trimIndent(),
            arrayOf(projectId),
        ).use { c ->
            while (c.moveToNext()) {
                linksByRefId.getOrPut(c.getString(0)) { mutableListOf() }.add(c.getString(1))
            }
        }

        val refs = mutableListOf<JournalReferenceDto>()
        db.rawQuery(
            """
            SELECT id, project_id, doi, title, authors_json, container_title, published_year, is_manual
            FROM journal_references
            WHERE project_id = ?
            ORDER BY rowid DESC
            """.trimIndent(),
            arrayOf(projectId),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val doi = c.getString(2)
                val authors = runCatching {
                    json.decodeFromString<List<JournalAuthorDto>>(c.getString(4))
                }.getOrDefault(emptyList())
                val year = if (c.isNull(6)) null else c.getInt(6)
                refs.add(
                    JournalReferenceDto(
                        id = id,
                        projectId = c.getString(1),
                        doi = doi,
                        title = c.getString(3),
                        authors = authors,
                        containerTitle = c.getString(5),
                        publishedYear = year,
                        isManual = c.getInt(7) == 1,
                        url = doi?.takeIf { it.isNotBlank() }?.let(DoiNormalizer::toUrl),
                        linkedRevisionIds = linksByRefId[id] ?: emptyList(),
                    ),
                )
            }
        }
        return refs
    }

    override fun createReference(projectId: String, request: CreateReferenceRequest): JournalReferenceDto {
        val db = writableDatabase
        val normalizedDoi = request.doi?.let(DoiNormalizer::normalize)?.takeIf { it.isNotEmpty() }
        val canonicalDoi = normalizedDoi?.let(DoiNormalizer::canonicalKey)?.takeIf { it.isNotEmpty() }

        if (canonicalDoi != null) {
            db.rawQuery(
                "SELECT 1 FROM journal_references WHERE project_id = ? AND doi_canonical = ? LIMIT 1",
                arrayOf(projectId, canonicalDoi),
            ).use { c ->
                if (c.moveToFirst()) {
                    throw ApiException(
                        statusCode = 409,
                        message = "Jurnal dengan DOI tersebut sudah tersimpan di Pustaka TA Anda.",
                        code = "DUPLICATE_DOI",
                    )
                }
            }
        }

        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("project_id", projectId)
            put("doi", normalizedDoi)
            put("doi_canonical", canonicalDoi)
            put("title", request.title.trim())
            put("authors_json", json.encodeToString(request.authors))
            put("container_title", request.containerTitle?.trim()?.takeIf { it.isNotEmpty() })
            if (request.publishedYear != null) put("published_year", request.publishedYear) else putNull("published_year")
            put("is_manual", if (request.isManual) 1 else 0)
        }
        db.insertOrThrow("journal_references", null, values)
        return JournalReferenceDto(
            id = id,
            projectId = projectId,
            doi = normalizedDoi,
            title = request.title.trim(),
            authors = request.authors,
            containerTitle = request.containerTitle?.trim()?.takeIf { it.isNotEmpty() },
            publishedYear = request.publishedYear,
            isManual = request.isManual,
            url = normalizedDoi?.let(DoiNormalizer::toUrl),
        )
    }

    override fun deleteReference(referenceId: String) {
        writableDatabase.delete("journal_references", "id = ?", arrayOf(referenceId))
    }

    override fun linkReferenceToRevision(revisionId: String, request: LinkReferenceRequest): RevisionReferenceLinkDto {
        val db = writableDatabase
        db.rawQuery(
            "SELECT id, context_note FROM revision_reference_links WHERE revision_item_id = ? AND journal_reference_id = ?",
            arrayOf(revisionId, request.journalReferenceId),
        ).use { c ->
            if (c.moveToFirst()) {
                return RevisionReferenceLinkDto(
                    id = c.getString(0),
                    revisionItemId = revisionId,
                    journalReferenceId = request.journalReferenceId,
                    contextNote = c.getString(1),
                )
            }
        }
        val id = UUID.randomUUID().toString()
        val values = ContentValues().apply {
            put("id", id)
            put("revision_item_id", revisionId)
            put("journal_reference_id", request.journalReferenceId)
            put("context_note", request.contextNote?.trim()?.takeIf { it.isNotEmpty() })
        }
        db.insertOrThrow("revision_reference_links", null, values)
        return RevisionReferenceLinkDto(
            id = id,
            revisionItemId = revisionId,
            journalReferenceId = request.journalReferenceId,
            contextNote = request.contextNote?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    override fun unlinkReferenceFromRevision(revisionId: String, referenceId: String) {
        writableDatabase.delete(
            "revision_reference_links",
            "revision_item_id = ? AND journal_reference_id = ?",
            arrayOf(revisionId, referenceId),
        )
    }

    override fun getCrossrefCache(cacheKey: String, nowEpochMillis: Long): String? {
        val db = readableDatabase
        return db.rawQuery(
            "SELECT payload_json, cached_at FROM crossref_cache WHERE cache_key = ?",
            arrayOf(cacheKey),
        ).use { c ->
            if (c.moveToFirst()) {
                val cachedAt = c.getLong(1)
                if (nowEpochMillis - cachedAt <= LocalBimbinganStore.CROSSREF_CACHE_TTL_MILLIS) {
                    c.getString(0)
                } else {
                    null
                }
            } else {
                null
            }
        }
    }

    override fun putCrossrefCache(cacheKey: String, payloadJson: String, nowEpochMillis: Long) {
        val values = ContentValues().apply {
            put("cache_key", cacheKey)
            put("payload_json", payloadJson)
            put("cached_at", nowEpochMillis)
        }
        writableDatabase.insertWithOnConflict("crossref_cache", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun seedDemoData(): StudentDto = seedDemoDataIntoStore(this)

    private fun getProjectByIdInternal(db: SQLiteDatabase, projectId: String): ThesisProjectDto? = db.rawQuery(
        "SELECT id, student_id, title, academic_year, chapters_config FROM thesis_projects WHERE id = ?",
        arrayOf(projectId),
    ).use { c ->
        if (c.moveToFirst()) {
            val chapters = runCatching {
                json.decodeFromString<List<String>>(c.getString(4))
            }.getOrDefault(BimbinganConstants.DEFAULT_CHAPTERS)
            ThesisProjectDto(
                id = c.getString(0),
                studentId = c.getString(1),
                title = c.getString(2),
                academicYear = c.getString(3),
                chaptersConfig = chapters,
            )
        } else {
            null
        }
    }

    private fun getAdvisorsInternal(db: SQLiteDatabase, projectId: String): List<AdvisorDto> {
        val list = mutableListOf<AdvisorDto>()
        db.rawQuery(
            "SELECT id, project_id, role, name, nidn_nip FROM advisors WHERE project_id = ? ORDER BY role ASC, rowid ASC",
            arrayOf(projectId),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AdvisorDto(
                        id = c.getString(0),
                        projectId = c.getString(1),
                        role = c.getString(2),
                        name = c.getString(3),
                        nidnNip = c.getString(4),
                    ),
                )
            }
        }
        return list
    }

    private fun getAdvisorByIdInternal(db: SQLiteDatabase, advisorId: String): AdvisorDto? = db.rawQuery(
        "SELECT id, project_id, role, name, nidn_nip FROM advisors WHERE id = ?",
        arrayOf(advisorId),
    ).use { c ->
        if (c.moveToFirst()) {
            AdvisorDto(
                id = c.getString(0),
                projectId = c.getString(1),
                role = c.getString(2),
                name = c.getString(3),
                nidnNip = c.getString(4),
            )
        } else {
            null
        }
    }

    private fun getSessionByIdInternal(db: SQLiteDatabase, sessionId: String): SupervisionSessionDto? {
        val projectId = db.rawQuery(
            "SELECT project_id FROM supervision_sessions WHERE id = ?",
            arrayOf(sessionId),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return null
        return getSessions(projectId).firstOrNull { it.id == sessionId }
    }

    private fun getRevisionsForSessionInternal(
        db: SQLiteDatabase,
        sessionId: String,
        refsById: Map<String, JournalReferenceDto>,
    ): List<RevisionItemDto> {
        val list = mutableListOf<RevisionItemDto>()
        db.rawQuery(
            """
            SELECT id, session_id, chapter, description, priority, status, student_progress_note
            FROM revision_items
            WHERE session_id = ?
            ORDER BY rowid ASC
            """.trimIndent(),
            arrayOf(sessionId),
        ).use { c ->
            while (c.moveToNext()) {
                val revId = c.getString(0)
                val linkedRefs = mutableListOf<JournalReferenceDto>()
                db.rawQuery(
                    "SELECT journal_reference_id FROM revision_reference_links WHERE revision_item_id = ?",
                    arrayOf(revId),
                ).use { lc ->
                    while (lc.moveToNext()) {
                        refsById[lc.getString(0)]?.let(linkedRefs::add)
                    }
                }
                list.add(
                    RevisionItemDto(
                        id = revId,
                        sessionId = c.getString(1),
                        chapter = c.getString(2),
                        description = c.getString(3),
                        priority = RevisionPriority.fromLabel(c.getString(4)) ?: RevisionPriority.MEDIUM,
                        status = RevisionStatus.fromLabel(c.getString(5)) ?: RevisionStatus.NOT_STARTED,
                        studentProgressNote = c.getString(6),
                        references = linkedRefs,
                    ),
                )
            }
        }
        return list
    }

    private fun getRevisionByIdInternal(db: SQLiteDatabase, revisionId: String): RevisionItemDto? = db.rawQuery(
        """
            SELECT id, session_id, chapter, description, priority, status, student_progress_note
            FROM revision_items WHERE id = ?
        """.trimIndent(),
        arrayOf(revisionId),
    ).use { c ->
        if (c.moveToFirst()) {
            RevisionItemDto(
                id = c.getString(0),
                sessionId = c.getString(1),
                chapter = c.getString(2),
                description = c.getString(3),
                priority = RevisionPriority.fromLabel(c.getString(4)) ?: RevisionPriority.MEDIUM,
                status = RevisionStatus.fromLabel(c.getString(5)) ?: RevisionStatus.NOT_STARTED,
                studentProgressNote = c.getString(6),
            )
        } else {
            null
        }
    }

    companion object {
        private const val DB_NAME = "bimbinganta.db"
        private const val DB_VERSION = 1
    }
}

internal fun buildProjectStats(chapters: List<String>, sessions: List<SupervisionSessionDto>): ProjectStatsDto {
    val allRevisions = sessions.flatMap { it.revisions }
    val completedRevisions = allRevisions.count { it.status.isDone }
    val allChapters = (chapters + allRevisions.map { it.chapter }).distinct()
    val byChapter = allChapters.map { ch ->
        val items = allRevisions.filter { it.chapter == ch }
        val done = items.count { it.status.isDone }
        ChapterProgressDto(
            chapter = ch,
            total = items.size,
            completed = done,
            percentage = if (items.isNotEmpty()) (done * 100) / items.size else 0,
        )
    }
    return ProjectStatsDto(
        totalSessions = sessions.size,
        accSessions = sessions.count { it.approvalStatus == ApprovalStatus.APPROVED },
        totalRevisions = allRevisions.size,
        completedRevisions = completedRevisions,
        byChapter = byChapter,
    )
}

internal fun seedDemoDataIntoStore(store: LocalBimbinganStore): StudentDto {
    val student = store.createStudent(
        fullName = "Raka Pratama (Demo)",
        nim = "21051204012",
        studyProgram = "Teknik Informatika",
        email = "raka.pratama@mahasiswa.ac.id",
    )
    val project = store.createProject(
        studentId = student.id,
        request = CreateProjectRequest(
            title = "Pengembangan Aplikasi Bimbingan Tugas Akhir Berbasis Android Offline-First dengan Integrasi DOI Crossref",
            academicYear = "2025/2026",
            chaptersConfig = BimbinganConstants.DEFAULT_CHAPTERS,
        ),
    )
    val p1 = store.createAdvisor(
        project.id,
        CreateAdvisorRequest(
            role = BimbinganConstants.ADVISOR_ROLE_1,
            name = "Dr. Sari Wulandari, M.Kom.",
            nidnNip = "198104122006042001",
        ),
    )
    val p2 = store.createAdvisor(
        project.id,
        CreateAdvisorRequest(
            role = BimbinganConstants.ADVISOR_ROLE_2,
            name = "Ir. Budi Santoso, M.T.",
            nidnNip = "198509202010121003",
        ),
    )

    val ref1 = store.createReference(
        project.id,
        CreateReferenceRequest(
            doi = "10.1038/s41586-021-03292-x",
            title = "Highly accurate protein structure prediction with AlphaFold",
            authors = listOf(
                JournalAuthorDto(given = "John", family = "Jumper"),
                JournalAuthorDto(given = "Richard", family = "Evans"),
                JournalAuthorDto(given = "Alexander", family = "Pritzel"),
            ),
            containerTitle = "Nature",
            publishedYear = 2021,
            isManual = false,
        ),
    )
    val ref2 = store.createReference(
        project.id,
        CreateReferenceRequest(
            doi = null,
            title = "Metode Penelitian Kuantitatif, Kualitatif, dan R&D",
            authors = listOf(JournalAuthorDto(name = "Sugiyono")),
            containerTitle = "Alfabeta Bandung",
            publishedYear = 2023,
            isManual = true,
        ),
    )

    // Sesi 1: Diterima (ACC)
    val s1 = store.createSession(
        project.id,
        CreateSessionRequest(
            advisorId = p1.id,
            sessionDate = "2026-04-14",
            method = SessionMethod.OFFLINE,
            chapterFocus = "Bab 1 Pendahuluan",
            summaryNotes = "Latar belakang dan rumusan masalah sudah tajam; perjelas batasan aplikasi offline-first.",
        ),
    )
    val r1 = store.createRevision(
        s1.id,
        CreateRevisionRequest(
            chapter = "Bab 1 Pendahuluan",
            description = "Tambahkan poin batasan bahwa konfirmasi ACC bersifat internal dan pengesahan resmi tetap memakai TTD basah PDF.",
            priority = RevisionPriority.MEDIUM,
            status = RevisionStatus.COMPLETED,
            studentProgressNote = "Sudah ditambahkan pada Sub-bab 1.3 Batasan Masalah.",
        ),
    )
    store.recordSessionDecision(
        sessionId = s1.id,
        status = ApprovalStatus.APPROVED,
        advisorNote = "Bab 1 sudah sesuai, silakan lanjut ke penyusunan Bab 2 Tinjauan Pustaka.",
    )

    // Sesi 2: Perlu Perbaikan
    val s2 = store.createSession(
        project.id,
        CreateSessionRequest(
            advisorId = p1.id,
            sessionDate = "2026-04-28",
            method = SessionMethod.ONLINE,
            chapterFocus = "Bab 2 Tinjauan Pustaka",
            summaryNotes = "Perkuat tinjauan pustaka dengan rujukan jurnal bereputasi ber-DOI " +
                "dan lengkapi perbandingan penelitian terdahulu.",
        ),
    )
    val r2 = store.createRevision(
        s2.id,
        CreateRevisionRequest(
            chapter = "Bab 2 Tinjauan Pustaka",
            description = "Tautkan minimal 2 jurnal DOI Crossref terbaru sebagai landasan teori dan lengkapi tabel perbandingan.",
            priority = RevisionPriority.HIGH,
            status = RevisionStatus.IN_PROGRESS,
            studentProgressNote = "Sudah menautkan jurnal dari Crossref, sedang menyusun tabel matriks perbandingan.",
        ),
    )
    store.linkReferenceToRevision(r2.id, LinkReferenceRequest(journalReferenceId = ref1.id))
    store.recordSessionDecision(
        sessionId = s2.id,
        status = ApprovalStatus.NEEDS_REVISION,
        advisorNote = "Mohon lengkapi tabel matriks perbandingan 5 penelitian terdahulu sebelum ACC Bab 2.",
    )

    // Sesi 3: Menunggu Konfirmasi Dosen
    val s3 = store.createSession(
        project.id,
        CreateSessionRequest(
            advisorId = p2.id,
            sessionDate = "2026-05-06",
            method = SessionMethod.ASYNC,
            chapterFocus = "Bab 3 Metodologi Penelitian",
            summaryNotes = "Review diagram arsitektur lokal SQLite, alur sinkronisasi cache Crossref, serta skenario pengujian unit.",
        ),
    )
    val r3 = store.createRevision(
        s3.id,
        CreateRevisionRequest(
            chapter = "Bab 3 Metodologi Penelitian",
            description = "Jelaskan skema penyimpanan SQLite lokal dan strategi caching Crossref 30 hari pada diagram alur.",
            priority = RevisionPriority.HIGH,
            status = RevisionStatus.COMPLETED,
            studentProgressNote = "Diagram alur ERD dan flowchart cache Crossref sudah ditambahkan di Bab 3.2.",
        ),
    )
    store.linkReferenceToRevision(r3.id, LinkReferenceRequest(journalReferenceId = ref2.id))
    store.recordSessionDecision(sessionId = s3.id, status = ApprovalStatus.WAITING)

    // Silence unused variable warning while keeping r1 linked semantically
    check(r1.id.isNotBlank())
    return student
}
