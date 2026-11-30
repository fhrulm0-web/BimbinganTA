package com.bimbinganta.server.repository

import com.bimbinganta.server.db.Database
import com.bimbinganta.server.db.prepareAndQuery
import com.bimbinganta.server.db.prepareAndUpdate
import com.bimbinganta.shared.model.StudentDto
import java.time.Instant
import java.util.UUID

data class StudentRecord(val dto: StudentDto, val passwordHash: String)

class AuthRepository(private val db: Database) {

    fun findByEmail(email: String): StudentRecord? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, email, password_hash, full_name, nim, study_program
                FROM students
                WHERE lower(email) = lower(?)
            """.trimIndent(),
            bind = { ps -> ps.setString(1, email.trim()) },
        ) { rs ->
            if (rs.next()) {
                StudentRecord(
                    dto = StudentDto(
                        id = rs.getString("id"),
                        email = rs.getString("email"),
                        fullName = rs.getString("full_name"),
                        nim = rs.getString("nim"),
                        studyProgram = rs.getString("study_program"),
                    ),
                    passwordHash = rs.getString("password_hash"),
                )
            } else {
                null
            }
        }
    }

    fun findById(id: String): StudentDto? = db.query { conn ->
        conn.prepareAndQuery(
            sql = """
                SELECT id, email, full_name, nim, study_program
                FROM students
                WHERE id = ?
            """.trimIndent(),
            bind = { ps -> ps.setString(1, id) },
        ) { rs ->
            if (rs.next()) {
                StudentDto(
                    id = rs.getString("id"),
                    email = rs.getString("email"),
                    fullName = rs.getString("full_name"),
                    nim = rs.getString("nim"),
                    studyProgram = rs.getString("study_program"),
                )
            } else {
                null
            }
        }
    }

    fun createStudent(email: String, passwordHash: String, fullName: String, nim: String, studyProgram: String): StudentDto {
        val id = UUID.randomUUID().toString()
        val normalizedEmail = email.trim().lowercase()
        val now = Instant.now().toString()

        db.query { conn ->
            conn.prepareAndUpdate(
                sql = """
                    INSERT INTO students (id, email, password_hash, full_name, nim, study_program, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, id)
                ps.setString(2, normalizedEmail)
                ps.setString(3, passwordHash)
                ps.setString(4, fullName.trim())
                ps.setString(5, nim.trim())
                ps.setString(6, studyProgram.trim())
                ps.setString(7, now)
            }
        }

        return StudentDto(
            id = id,
            email = normalizedEmail,
            fullName = fullName.trim(),
            nim = nim.trim(),
            studyProgram = studyProgram.trim(),
        )
    }
}
