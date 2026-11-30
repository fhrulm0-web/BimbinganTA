package com.bimbinganta.server.routes

import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.RevisionResponse
import com.bimbinganta.shared.model.SessionResponse
import com.bimbinganta.shared.model.SessionsListResponse
import com.bimbinganta.shared.model.UpdateRevisionRequest
import com.bimbinganta.shared.model.UpdateSessionRequest
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.sessionRoutes(projectRepository: ProjectRepository, sessionRepository: SessionRepository) {
    authenticate("auth-jwt") {
        route("/api/projects/{id}/sessions") {
            get {
                val studentId = call.requireStudentId()
                val projectId = call.requirePathParam("id")
                val project = projectRepository.getProjectById(projectId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Proyek TA tidak ditemukan.", "PROJECT_NOT_FOUND")
                if (project.studentId != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke proyek ini.",
                        "FORBIDDEN",
                    )
                }

                val advisorId = call.request.queryParameters["advisor_id"]?.trim()?.takeIf { it.isNotEmpty() }
                val chapter = call.request.queryParameters["chapter"]?.trim()?.takeIf { it.isNotEmpty() }
                val statusParam = call.request.queryParameters["status"]?.trim()?.takeIf { it.isNotEmpty() }
                val status = if (statusParam != null) {
                    ApprovalStatus.fromLabel(statusParam)
                        ?: throw ApiException(
                            HttpStatusCode.BadRequest,
                            "Filter status '$statusParam' tidak valid.",
                            "INVALID_STATUS",
                        )
                } else {
                    null
                }

                val sessions = sessionRepository.listSessions(
                    projectId = projectId,
                    advisorId = advisorId,
                    chapter = chapter,
                    status = status,
                )
                call.respond(HttpStatusCode.OK, SessionsListResponse(sessions = sessions))
            }

            post {
                val studentId = call.requireStudentId()
                val projectId = call.requirePathParam("id")
                val project = projectRepository.getProjectById(projectId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Proyek TA tidak ditemukan.", "PROJECT_NOT_FOUND")
                if (project.studentId != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke proyek ini.",
                        "FORBIDDEN",
                    )
                }

                val req = call.receive<CreateSessionRequest>()
                if (req.advisorId.isBlank() || req.sessionDate.isBlank() || req.chapterFocus.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Pembimbing, tanggal sesi, dan bab fokus wajib diisi.",
                        "MISSING_FIELDS",
                    )
                }

                val advisor = projectRepository.getAdvisorById(req.advisorId)
                if (advisor == null || advisor.projectId != projectId) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Dosen pembimbing tidak ditemukan pada proyek ini.",
                        "INVALID_ADVISOR",
                    )
                }

                val session = sessionRepository.createSession(
                    projectId = projectId,
                    advisorId = req.advisorId,
                    sessionDate = req.sessionDate,
                    method = req.method,
                    chapterFocus = req.chapterFocus,
                    summaryNotes = req.summaryNotes,
                )
                call.respond(HttpStatusCode.Created, SessionResponse(session = session))
            }
        }

        route("/api/sessions/{id}") {
            patch {
                val studentId = call.requireStudentId()
                val sessionId = call.requirePathParam("id")
                val ownerId = sessionRepository.getSessionOwnerStudentId(sessionId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Sesi bimbingan tidak ditemukan.",
                        "SESSION_NOT_FOUND",
                    )
                if (ownerId != studentId) {
                    throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke sesi ini.", "FORBIDDEN")
                }

                val existing = sessionRepository.getSessionById(sessionId)!!
                val req = call.receive<UpdateSessionRequest>()
                if (!req.advisorId.isNullOrBlank()) {
                    val adv = projectRepository.getAdvisorById(req.advisorId!!)
                    if (adv == null || adv.projectId != existing.projectId) {
                        throw ApiException(
                            HttpStatusCode.BadRequest,
                            "Dosen pembimbing tidak valid untuk proyek ini.",
                            "INVALID_ADVISOR",
                        )
                    }
                }

                val updated = sessionRepository.updateSession(
                    sessionId = sessionId,
                    advisorId = req.advisorId,
                    sessionDate = req.sessionDate,
                    method = req.method,
                    chapterFocus = req.chapterFocus,
                    summaryNotes = req.summaryNotes,
                ) ?: throw ApiException(HttpStatusCode.NotFound, "Sesi bimbingan tidak ditemukan.", "SESSION_NOT_FOUND")
                call.respond(HttpStatusCode.OK, SessionResponse(session = updated))
            }

            delete {
                val studentId = call.requireStudentId()
                val sessionId = call.requirePathParam("id")
                val ownerId = sessionRepository.getSessionOwnerStudentId(sessionId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Sesi bimbingan tidak ditemukan.",
                        "SESSION_NOT_FOUND",
                    )
                if (ownerId != studentId) {
                    throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke sesi ini.", "FORBIDDEN")
                }
                sessionRepository.deleteSession(sessionId)
                call.respond(HttpStatusCode.NoContent)
            }

            post("/revisions") {
                val studentId = call.requireStudentId()
                val sessionId = call.requirePathParam("id")
                val ownerId = sessionRepository.getSessionOwnerStudentId(sessionId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Sesi bimbingan tidak ditemukan.",
                        "SESSION_NOT_FOUND",
                    )
                if (ownerId != studentId) {
                    throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke sesi ini.", "FORBIDDEN")
                }

                val req = call.receive<CreateRevisionRequest>()
                if (req.chapter.isBlank() || req.description.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Bab terkait dan deskripsi revisi wajib diisi.",
                        "MISSING_FIELDS",
                    )
                }

                val revision = sessionRepository.createRevision(
                    sessionId = sessionId,
                    chapter = req.chapter,
                    description = req.description,
                    priority = req.priority,
                    status = req.status,
                    studentProgressNote = req.studentProgressNote,
                )
                call.respond(HttpStatusCode.Created, RevisionResponse(revision = revision))
            }
        }

        route("/api/revisions/{id}") {
            patch {
                val studentId = call.requireStudentId()
                val revisionId = call.requirePathParam("id")
                val ownerInfo = sessionRepository.getRevisionOwnerInfo(revisionId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Item revisi tidak ditemukan.", "REVISION_NOT_FOUND")
                if (ownerInfo.first != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke item revisi ini.",
                        "FORBIDDEN",
                    )
                }

                val req = call.receive<UpdateRevisionRequest>()
                val updated = sessionRepository.updateRevision(
                    revisionId = revisionId,
                    chapter = req.chapter,
                    description = req.description,
                    priority = req.priority,
                    status = req.status,
                    studentProgressNote = req.studentProgressNote,
                ) ?: throw ApiException(HttpStatusCode.NotFound, "Item revisi tidak ditemukan.", "REVISION_NOT_FOUND")
                call.respond(HttpStatusCode.OK, RevisionResponse(revision = updated))
            }

            delete {
                val studentId = call.requireStudentId()
                val revisionId = call.requirePathParam("id")
                val ownerInfo = sessionRepository.getRevisionOwnerInfo(revisionId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Item revisi tidak ditemukan.", "REVISION_NOT_FOUND")
                if (ownerInfo.first != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke item revisi ini.",
                        "FORBIDDEN",
                    )
                }
                sessionRepository.deleteRevision(revisionId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
