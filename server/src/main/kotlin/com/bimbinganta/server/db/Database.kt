package com.bimbinganta.server.db

import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class Database(private val databasePath: String) : Closeable {
    private val lock = ReentrantLock()
    private val connection: Connection

    init {
        Class.forName("org.sqlite.JDBC")
        val jdbcUrl = if (databasePath == ":memory:" || databasePath.startsWith("file:")) {
            "jdbc:sqlite:$databasePath"
        } else {
            val file = File(databasePath).absoluteFile
            file.parentFile?.mkdirs()
            "jdbc:sqlite:${file.path}"
        }
        connection = DriverManager.getConnection(jdbcUrl)
        connection.autoCommit = true
        configurePragmas()
        initializeSchema()
    }

    private fun configurePragmas() {
        connection.createStatement().use { stmt ->
            stmt.execute("PRAGMA foreign_keys = ON;")
            stmt.execute("PRAGMA busy_timeout = 5000;")
            if (databasePath != ":memory:") {
                stmt.execute("PRAGMA journal_mode = WAL;")
            }
        }
    }

    private fun initializeSchema() {
        val statements = listOf(
            """
            CREATE TABLE IF NOT EXISTS students (
                id TEXT PRIMARY KEY,
                email TEXT UNIQUE NOT NULL,
                password_hash TEXT NOT NULL,
                full_name TEXT NOT NULL,
                nim TEXT NOT NULL,
                study_program TEXT NOT NULL,
                created_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS thesis_projects (
                id TEXT PRIMARY KEY,
                student_id TEXT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
                title TEXT NOT NULL,
                academic_year TEXT NOT NULL,
                chapters_config TEXT NOT NULL,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_projects_student_id ON thesis_projects(student_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS advisors (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL REFERENCES thesis_projects(id) ON DELETE CASCADE,
                role TEXT NOT NULL,
                name TEXT NOT NULL,
                nidn_nip TEXT,
                created_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_advisors_project_id ON advisors(project_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS supervision_sessions (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL REFERENCES thesis_projects(id) ON DELETE CASCADE,
                advisor_id TEXT NOT NULL REFERENCES advisors(id) ON DELETE CASCADE,
                session_date TEXT NOT NULL,
                method TEXT NOT NULL,
                chapter_focus TEXT NOT NULL,
                summary_notes TEXT NOT NULL,
                approval_status TEXT NOT NULL,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_sessions_project_id ON supervision_sessions(project_id);
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_sessions_advisor_id ON supervision_sessions(advisor_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS revision_items (
                id TEXT PRIMARY KEY,
                session_id TEXT NOT NULL REFERENCES supervision_sessions(id) ON DELETE CASCADE,
                chapter TEXT NOT NULL,
                description TEXT NOT NULL,
                priority TEXT NOT NULL,
                status TEXT NOT NULL,
                student_progress_note TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_revisions_session_id ON revision_items(session_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS journal_references (
                id TEXT PRIMARY KEY,
                project_id TEXT NOT NULL REFERENCES thesis_projects(id) ON DELETE CASCADE,
                doi TEXT,
                doi_canonical TEXT,
                title TEXT NOT NULL,
                authors TEXT NOT NULL,
                container_title TEXT,
                published_year INTEGER,
                raw_crossref_meta TEXT,
                is_manual INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_journal_refs_project_id ON journal_references(project_id);
            """.trimIndent(),
            """
            CREATE UNIQUE INDEX IF NOT EXISTS idx_journal_refs_project_doi
                ON journal_references(project_id, doi_canonical)
                WHERE doi_canonical IS NOT NULL AND doi_canonical != '';
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS revision_reference_links (
                id TEXT PRIMARY KEY,
                revision_item_id TEXT NOT NULL REFERENCES revision_items(id) ON DELETE CASCADE,
                journal_reference_id TEXT NOT NULL REFERENCES journal_references(id) ON DELETE CASCADE,
                context_note TEXT,
                created_at TEXT NOT NULL,
                UNIQUE(revision_item_id, journal_reference_id)
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_rev_ref_links_revision ON revision_reference_links(revision_item_id);
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_rev_ref_links_reference ON revision_reference_links(journal_reference_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS approval_tokens (
                id TEXT PRIMARY KEY,
                session_id TEXT NOT NULL REFERENCES supervision_sessions(id) ON DELETE CASCADE,
                advisor_id TEXT NOT NULL REFERENCES advisors(id) ON DELETE CASCADE,
                token_hash TEXT UNIQUE NOT NULL,
                pin_hash TEXT,
                expires_at TEXT NOT NULL,
                used_at TEXT,
                is_revoked INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_approval_tokens_session ON approval_tokens(session_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS approval_logs (
                id TEXT PRIMARY KEY,
                approval_token_id TEXT NOT NULL REFERENCES approval_tokens(id) ON DELETE CASCADE,
                decision TEXT NOT NULL,
                advisor_note TEXT,
                decided_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_approval_logs_token ON approval_logs(approval_token_id);
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS crossref_cache (
                cache_key TEXT PRIMARY KEY,
                cache_type TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                fetched_at TEXT NOT NULL,
                expires_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS pin_attempts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                token_hash TEXT NOT NULL,
                attempted_at TEXT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_pin_attempts_token_time ON pin_attempts(token_hash, attempted_at);
            """.trimIndent(),
        )

        lock.withLock {
            connection.createStatement().use { stmt ->
                statements.forEach { sql -> stmt.execute(sql) }
            }
        }
    }

    fun <T> query(block: (Connection) -> T): T = lock.withLock {
        block(connection)
    }

    fun <T> transaction(block: (Connection) -> T): T = lock.withLock {
        val originalAutoCommit = connection.autoCommit
        connection.autoCommit = false
        try {
            val result = block(connection)
            connection.commit()
            result
        } catch (t: Throwable) {
            runCatching { connection.rollback() }
            throw t
        } finally {
            connection.autoCommit = originalAutoCommit
        }
    }

    override fun close() {
        lock.withLock {
            if (!connection.isClosed) {
                connection.close()
            }
        }
    }
}

inline fun <T> Connection.prepareAndQuery(sql: String, bind: (PreparedStatement) -> Unit = {}, map: (ResultSet) -> T): T =
    prepareStatement(sql).use { ps ->
        bind(ps)
        ps.executeQuery().use { rs -> map(rs) }
    }

inline fun Connection.prepareAndUpdate(sql: String, bind: (PreparedStatement) -> Unit = {}): Int = prepareStatement(sql).use { ps ->
    bind(ps)
    ps.executeUpdate()
}
