package com.bimbinganta.server.routes

import com.bimbinganta.server.repository.JournalRepository
import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.server.service.CrossrefService
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.ReferenceLinkResponse
import com.bimbinganta.shared.model.ReferenceResponse
import com.bimbinganta.shared.model.ReferencesListResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.journalRoutes(
    crossrefService: CrossrefService,
    projectRepository: ProjectRepository,
    sessionRepository: SessionRepository,
    journalRepository: JournalRepository,
) {
    authenticate("auth-jwt") {
        get("/api/journals/lookup") {
            call.requireStudentId()
            val doiParam = call.request.queryParameters["doi"]?.trim()?.takeIf { it.isNotEmpty() }
            val queryParam = call.request.queryParameters["q"]?.trim()?.takeIf { it.isNotEmpty() }

            val response = when {
                doiParam != null -> crossrefService.lookupByDoi(doiParam)
                queryParam != null -> crossrefService.lookupByQuery(queryParam)
                else -> throw ApiException(
                    HttpStatusCode.BadRequest,
                    "Masukkan parameter 'doi' atau kata kunci 'q' untuk mencari jurnal.",
                    "MISSING_LOOKUP_PARAM",
                )
            }
            call.respond(HttpStatusCode.OK, response)
        }

        route("/api/projects/{id}/references") {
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

                val references = journalRepository.listReferences(projectId)
                call.respond(HttpStatusCode.OK, ReferencesListResponse(references = references))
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

                val req = call.receive<CreateReferenceRequest>()
                if (req.title.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Judul referensi jurnal wajib diisi.",
                        "MISSING_TITLE",
                    )
                }

                val reference = journalRepository.createReference(
                    projectId = projectId,
                    rawDoi = req.doi,
                    title = req.title,
                    authors = req.authors,
                    containerTitle = req.containerTitle,
                    publishedYear = req.publishedYear,
                    isManual = req.isManual,
                )
                call.respond(HttpStatusCode.Created, ReferenceResponse(reference = reference))
            }
        }

        delete("/api/references/{id}") {
            val studentId = call.requireStudentId()
            val refId = call.requirePathParam("id")
            val ownerInfo = journalRepository.getReferenceOwnerInfo(refId)
                ?: throw ApiException(
                    HttpStatusCode.NotFound,
                    "Referensi jurnal tidak ditemukan.",
                    "REFERENCE_NOT_FOUND",
                )
            if (ownerInfo.first != studentId) {
                throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke referensi ini.", "FORBIDDEN")
            }
            journalRepository.deleteReference(refId)
            call.respond(HttpStatusCode.NoContent)
        }

        route("/api/revisions/{id}/references") {
            post {
                val studentId = call.requireStudentId()
                val revisionId = call.requirePathParam("id")
                val revOwner = sessionRepository.getRevisionOwnerInfo(revisionId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Item revisi tidak ditemukan.", "REVISION_NOT_FOUND")
                if (revOwner.first != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke item revisi ini.",
                        "FORBIDDEN",
                    )
                }

                val req = call.receive<LinkReferenceRequest>()
                if (req.journalReferenceId.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "ID referensi jurnal wajib diisi.",
                        "MISSING_REFERENCE_ID",
                    )
                }

                val refOwner = journalRepository.getReferenceOwnerInfo(req.journalReferenceId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Referensi jurnal tidak ditemukan.",
                        "REFERENCE_NOT_FOUND",
                    )
                if (refOwner.first != studentId || refOwner.second != revOwner.second) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Referensi jurnal tidak termasuk dalam proyek TA yang sama.",
                        "CROSS_PROJECT_LINK",
                    )
                }

                val link = journalRepository.linkReferenceToRevision(
                    revisionItemId = revisionId,
                    journalReferenceId = req.journalReferenceId,
                    contextNote = req.contextNote,
                )
                call.respond(HttpStatusCode.Created, ReferenceLinkResponse(link = link))
            }

            delete("/{referenceId}") {
                val studentId = call.requireStudentId()
                val revisionId = call.requirePathParam("id")
                val referenceId = call.requirePathParam("referenceId")
                val revOwner = sessionRepository.getRevisionOwnerInfo(revisionId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Item revisi tidak ditemukan.", "REVISION_NOT_FOUND")
                if (revOwner.first != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke item revisi ini.",
                        "FORBIDDEN",
                    )
                }
                journalRepository.unlinkReferenceFromRevision(revisionId, referenceId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
