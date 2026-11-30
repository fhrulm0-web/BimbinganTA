package com.bimbinganta.server.routes

import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.shared.model.AdvisorResponse
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.ProjectCurrentResponse
import com.bimbinganta.shared.model.ProjectResponse
import com.bimbinganta.shared.model.ProjectStatsDto
import com.bimbinganta.shared.model.UpdateAdvisorRequest
import com.bimbinganta.shared.model.UpdateProjectRequest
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

fun Route.projectRoutes(projectRepository: ProjectRepository) {
    authenticate("auth-jwt") {
        route("/api/projects") {
            get("/current") {
                val studentId = call.requireStudentId()
                val project = projectRepository.getCurrentProjectByStudent(studentId)
                if (project == null) {
                    call.respond(
                        HttpStatusCode.OK,
                        ProjectCurrentResponse(project = null, advisors = emptyList(), stats = ProjectStatsDto()),
                    )
                    return@get
                }
                val advisors = projectRepository.listAdvisors(project.id)
                val stats = projectRepository.computeProjectStats(project)
                call.respond(
                    HttpStatusCode.OK,
                    ProjectCurrentResponse(project = project, advisors = advisors, stats = stats),
                )
            }

            post {
                val studentId = call.requireStudentId()
                val req = call.receive<CreateProjectRequest>()
                if (req.title.isBlank() || req.academicYear.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Judul skripsi dan tahun akademik wajib diisi.",
                        "MISSING_FIELDS",
                    )
                }
                val project = projectRepository.createProject(
                    studentId = studentId,
                    title = req.title,
                    academicYear = req.academicYear,
                    chaptersConfig = req.chaptersConfig,
                )
                call.respond(HttpStatusCode.Created, ProjectResponse(project = project))
            }

            patch("/{id}") {
                val studentId = call.requireStudentId()
                val projectId = call.requirePathParam("id")
                val existing = projectRepository.getProjectById(projectId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "Proyek TA tidak ditemukan.", "PROJECT_NOT_FOUND")
                if (existing.studentId != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke proyek ini.",
                        "FORBIDDEN",
                    )
                }

                val req = call.receive<UpdateProjectRequest>()
                val updated = projectRepository.updateProject(
                    projectId = projectId,
                    title = req.title,
                    academicYear = req.academicYear,
                    chaptersConfig = req.chaptersConfig,
                ) ?: throw ApiException(HttpStatusCode.NotFound, "Proyek TA tidak ditemukan.", "PROJECT_NOT_FOUND")
                call.respond(HttpStatusCode.OK, ProjectResponse(project = updated))
            }

            post("/{id}/advisors") {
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

                val req = call.receive<CreateAdvisorRequest>()
                if (req.role.isBlank() || req.name.isBlank()) {
                    throw ApiException(
                        HttpStatusCode.BadRequest,
                        "Peran pembimbing dan nama dosen wajib diisi.",
                        "MISSING_FIELDS",
                    )
                }

                val advisor = projectRepository.createAdvisor(
                    projectId = projectId,
                    role = req.role,
                    name = req.name,
                    nidnNip = req.nidnNip,
                )
                call.respond(HttpStatusCode.Created, AdvisorResponse(advisor = advisor))
            }
        }

        route("/api/advisors/{id}") {
            patch {
                val studentId = call.requireStudentId()
                val advisorId = call.requirePathParam("id")
                val advisor = projectRepository.getAdvisorById(advisorId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Data pembimbing tidak ditemukan.",
                        "ADVISOR_NOT_FOUND",
                    )
                val project = projectRepository.getProjectById(advisor.projectId)
                if (project == null || project.studentId != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke data pembimbing ini.",
                        "FORBIDDEN",
                    )
                }

                val req = call.receive<UpdateAdvisorRequest>()
                val updated = projectRepository.updateAdvisor(
                    advisorId = advisorId,
                    role = req.role,
                    name = req.name,
                    nidnNip = req.nidnNip,
                )
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Data pembimbing tidak ditemukan.",
                        "ADVISOR_NOT_FOUND",
                    )
                call.respond(HttpStatusCode.OK, AdvisorResponse(advisor = updated))
            }

            delete {
                val studentId = call.requireStudentId()
                val advisorId = call.requirePathParam("id")
                val advisor = projectRepository.getAdvisorById(advisorId)
                    ?: throw ApiException(
                        HttpStatusCode.NotFound,
                        "Data pembimbing tidak ditemukan.",
                        "ADVISOR_NOT_FOUND",
                    )
                val project = projectRepository.getProjectById(advisor.projectId)
                if (project == null || project.studentId != studentId) {
                    throw ApiException(
                        HttpStatusCode.Forbidden,
                        "Anda tidak memiliki akses ke data pembimbing ini.",
                        "FORBIDDEN",
                    )
                }
                projectRepository.deleteAdvisor(advisorId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
