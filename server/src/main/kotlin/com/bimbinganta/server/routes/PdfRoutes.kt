package com.bimbinganta.server.routes

import com.bimbinganta.server.repository.AuthRepository
import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.server.service.PdfExportService
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.header
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.pdfRoutes(
    authRepository: AuthRepository,
    projectRepository: ProjectRepository,
    sessionRepository: SessionRepository,
    pdfExportService: PdfExportService,
) {
    authenticate("auth-jwt") {
        get("/api/projects/{id}/export/pdf") {
            val studentId = call.requireStudentId()
            val projectId = call.requirePathParam("id")
            val project = projectRepository.getProjectById(projectId)
                ?: throw ApiException(HttpStatusCode.NotFound, "Proyek TA tidak ditemukan.", "PROJECT_NOT_FOUND")
            if (project.studentId != studentId) {
                throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke proyek ini.", "FORBIDDEN")
            }

            val student = authRepository.findById(studentId)
                ?: throw ApiException(HttpStatusCode.Unauthorized, "Data mahasiswa tidak ditemukan.", "USER_NOT_FOUND")
            val advisorId = call.request.queryParameters["advisor_id"]?.trim()?.takeIf { it.isNotEmpty() }
            val fromDate = call.request.queryParameters["from"]?.trim()?.takeIf { it.isNotEmpty() }
            val toDate = call.request.queryParameters["to"]?.trim()?.takeIf { it.isNotEmpty() }

            val allAdvisors = projectRepository.listAdvisors(projectId)
            val selectedAdvisor = if (advisorId != null) {
                allAdvisors.firstOrNull { it.id == advisorId }
                    ?: throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Dosen pembimbing tidak ditemukan pada proyek ini.",
                        "INVALID_ADVISOR",
                    )
            } else {
                null
            }

            val sessions = sessionRepository.listSessions(
                projectId = projectId,
                advisorId = advisorId,
                fromDate = fromDate,
                toDate = toDate,
                chronologicalAsc = true,
            )

            val pdfBytes = pdfExportService.generateControlCardPdf(
                student = student,
                project = project,
                selectedAdvisor = selectedAdvisor,
                allAdvisors = allAdvisors,
                sessions = sessions,
                fromDate = fromDate,
                toDate = toDate,
            )

            val filename = "kartu-kendali-bimbingan-${student.nim.replace(Regex("[^A-Za-z0-9_-]"), "")}.pdf"
            call.response.header(
                HttpHeaders.ContentDisposition,
                ContentDisposition.Attachment.withParameter(
                    ContentDisposition.Parameters.FileName,
                    filename,
                ).toString(),
            )
            call.respondBytes(bytes = pdfBytes, contentType = ContentType.Application.Pdf, status = HttpStatusCode.OK)
        }
    }
}
