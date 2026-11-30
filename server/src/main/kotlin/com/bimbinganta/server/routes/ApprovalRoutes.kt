package com.bimbinganta.server.routes

import com.bimbinganta.server.config.ServerConfig
import com.bimbinganta.server.repository.ApprovalRepository
import com.bimbinganta.server.repository.AuthRepository
import com.bimbinganta.server.repository.ProjectRepository
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.service.ApiException
import com.bimbinganta.server.service.ApprovalService
import com.bimbinganta.server.web.AdvisorReviewHtml
import com.bimbinganta.shared.model.ApprovalLinksListResponse
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.ReviewResponse
import com.bimbinganta.shared.model.SubmitReviewRequest
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receive
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.approvalRoutes(
    config: ServerConfig,
    authRepository: AuthRepository,
    projectRepository: ProjectRepository,
    sessionRepository: SessionRepository,
    approvalRepository: ApprovalRepository,
    approvalService: ApprovalService,
) {
    // Student-authenticated endpoints
    authenticate("auth-jwt") {
        route("/api/sessions/{id}/approval-links") {
            post {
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

                val session = sessionRepository.getSessionById(sessionId)!!
                val student = authRepository.findById(studentId)!!
                val project = projectRepository.getProjectById(session.projectId)!!
                val advisor = projectRepository.getAdvisorById(session.advisorId)!!

                val req = runCatching { call.receive<CreateApprovalLinkRequest>() }
                    .getOrDefault(CreateApprovalLinkRequest())

                val baseUrl = call.resolvePublicBaseUrl(config)
                val response = approvalService.createApprovalLink(
                    session = session,
                    student = student,
                    project = project,
                    advisor = advisor,
                    request = req,
                    publicBaseUrl = baseUrl,
                )
                call.respond(HttpStatusCode.Created, response)
            }

            get {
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

                val links = approvalRepository.listTokensBySession(sessionId)
                call.respond(HttpStatusCode.OK, ApprovalLinksListResponse(links = links))
            }
        }

        delete("/api/approval-links/{tokenId}") {
            val studentId = call.requireStudentId()
            val tokenId = call.requirePathParam("tokenId")
            val ownerId = approvalRepository.getTokenOwnerStudentId(tokenId)
                ?: throw ApiException(HttpStatusCode.NotFound, "Tautan review tidak ditemukan.", "TOKEN_NOT_FOUND")
            if (ownerId != studentId) {
                throw ApiException(HttpStatusCode.Forbidden, "Anda tidak memiliki akses ke tautan ini.", "FORBIDDEN")
            }
            approvalRepository.revokeToken(tokenId)
            call.respond(HttpStatusCode.NoContent)
        }
    }

    // Public JSON endpoints for Magic Link review
    route("/api/review/{token}") {
        get {
            val token = call.requirePathParam("token")
            val pin = call.request.queryParameters["pin"] ?: call.request.headers["X-Review-Pin"]
            val review = approvalService.getReview(token, pin)
            call.respond(HttpStatusCode.OK, review)
        }

        post {
            val token = call.requirePathParam("token")
            val req = call.receive<SubmitReviewRequest>()
            val result = approvalService.submitDecision(token, req)
            call.respond(HttpStatusCode.OK, result)
        }
    }

    // Public Mobile-First HTML DSL page for advisors (< 60s HCI, zero login)
    route("/review/{token}") {
        get {
            val token = call.parameters["token"]?.trim().orEmpty()
            val pin = call.request.queryParameters["pin"]?.trim()?.takeIf { it.isNotEmpty() }

            val ctx = approvalService.getContextOrNull(token)
            if (ctx == null) {
                call.respondHtml(HttpStatusCode.NotFound) {
                    with(AdvisorReviewHtml) {
                        renderErrorPage(
                            "Tautan Tidak Ditemukan",
                            "Tautan review bimbingan ini tidak valid atau sudah dihapus. Silakan konfirmasi tautan terbaru kepada mahasiswa.",
                        )
                    }
                }
                return@get
            }

            if (ctx.isRevoked) {
                call.respondHtml(HttpStatusCode.Gone) {
                    with(AdvisorReviewHtml) {
                        renderErrorPage(
                            "Tautan Telah Dicabut",
                            "Mahasiswa telah mencabut tautan review ini sehingga tidak dapat digunakan lagi.",
                        )
                    }
                }
                return@get
            }

            if (ctx.meta.isExpired) {
                call.respondHtml(HttpStatusCode.Gone) {
                    with(AdvisorReviewHtml) {
                        renderErrorPage(
                            "Tautan Kedaluwarsa",
                            "Masa berlaku tautan review ini telah habis. Minta mahasiswa untuk membuat tautan baru.",
                        )
                    }
                }
                return@get
            }

            if (ctx.meta.isUsed) {
                val baseReview = ReviewResponse(
                    meta = ctx.meta,
                    revisions = emptyList(),
                    approvalLog = ctx.approvalLog,
                    disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                )
                call.respondHtml(HttpStatusCode.OK) {
                    with(AdvisorReviewHtml) {
                        renderCompletedPage(baseReview, ctx.approvalLog)
                    }
                }
                return@get
            }

            try {
                val review = approvalService.getReview(token, pin)
                if (review.meta.requiresPin && pin == null) {
                    call.respondHtml(HttpStatusCode.OK) {
                        with(AdvisorReviewHtml) {
                            renderPinChallengePage(token, review)
                        }
                    }
                } else {
                    call.respondHtml(HttpStatusCode.OK) {
                        with(AdvisorReviewHtml) {
                            renderReviewPage(token, review, verifiedPin = pin)
                        }
                    }
                }
            } catch (e: ApiException) {
                val baseReview = ReviewResponse(
                    meta = ctx.meta,
                    revisions = emptyList(),
                    approvalLog = ctx.approvalLog,
                    disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                )
                call.respondHtml(e.status) {
                    with(AdvisorReviewHtml) {
                        renderPinChallengePage(
                            token = token,
                            review = baseReview,
                            errorMessage = e.message,
                            isRateLimited = e.status == HttpStatusCode.TooManyRequests,
                        )
                    }
                }
            }
        }

        post {
            val token = call.parameters["token"]?.trim().orEmpty()
            val form = call.receiveParameters()
            val action = form["action"]?.trim().orEmpty()
            val pin = form["pin"]?.trim()?.takeIf { it.isNotEmpty() }
            val decisionParam = form["decision"]?.trim()?.takeIf { it.isNotEmpty() }
            val advisorNote = form["advisor_note"]?.trim()?.takeIf { it.isNotEmpty() }

            val ctx = approvalService.getContextOrNull(token)
            if (ctx == null) {
                call.respondHtml(HttpStatusCode.NotFound) {
                    with(AdvisorReviewHtml) {
                        renderErrorPage(
                            "Tautan Tidak Ditemukan",
                            "Tautan review bimbingan ini tidak valid.",
                        )
                    }
                }
                return@post
            }

            if (action == "unlock" || decisionParam == null) {
                try {
                    val review = approvalService.getReview(token, pin)
                    if (review.meta.requiresPin && pin == null) {
                        call.respondHtml(HttpStatusCode.Unauthorized) {
                            with(AdvisorReviewHtml) {
                                renderPinChallengePage(
                                    token = token,
                                    review = review,
                                    errorMessage = "Masukkan PIN 4–6 digit dari mahasiswa.",
                                )
                            }
                        }
                    } else {
                        call.respondHtml(HttpStatusCode.OK) {
                            with(AdvisorReviewHtml) {
                                renderReviewPage(token, review, verifiedPin = pin)
                            }
                        }
                    }
                } catch (e: ApiException) {
                    val baseReview = ReviewResponse(
                        meta = ctx.meta,
                        revisions = emptyList(),
                        approvalLog = ctx.approvalLog,
                        disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                    )
                    call.respondHtml(e.status) {
                        with(AdvisorReviewHtml) {
                            renderPinChallengePage(
                                token = token,
                                review = baseReview,
                                errorMessage = e.message,
                                isRateLimited = e.status == HttpStatusCode.TooManyRequests,
                            )
                        }
                    }
                }
                return@post
            }

            val decision = ReviewDecision.fromLabel(decisionParam)
            if (decision == null) {
                val review = runCatching { approvalService.getReview(token, pin) }.getOrElse {
                    ReviewResponse(meta = ctx.meta, revisions = emptyList())
                }
                call.respondHtml(HttpStatusCode.BadRequest) {
                    with(AdvisorReviewHtml) {
                        renderReviewPage(
                            token = token,
                            review = review,
                            verifiedPin = pin,
                            errorMessage = "Pilihan keputusan tidak valid.",
                        )
                    }
                }
                return@post
            }

            try {
                val submitted = approvalService.submitDecision(
                    rawToken = token,
                    request = SubmitReviewRequest(
                        decision = decision,
                        advisorNote = advisorNote,
                        pin = pin,
                    ),
                )
                val updatedCtx = approvalService.getContextOrNull(token) ?: ctx
                val review = ReviewResponse(
                    meta = updatedCtx.meta,
                    revisions = emptyList(),
                    approvalLog = submitted.log,
                    disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                )
                call.respondHtml(HttpStatusCode.OK) {
                    with(AdvisorReviewHtml) {
                        renderCompletedPage(review, submitted.log, bannerMessage = submitted.message)
                    }
                }
            } catch (e: ApiException) {
                val baseReview = ReviewResponse(
                    meta = ctx.meta,
                    revisions = emptyList(),
                    approvalLog = ctx.approvalLog,
                    disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                )
                when (e.status) {
                    HttpStatusCode.Unauthorized, HttpStatusCode.TooManyRequests -> {
                        call.respondHtml(e.status) {
                            with(AdvisorReviewHtml) {
                                renderPinChallengePage(
                                    token = token,
                                    review = baseReview,
                                    errorMessage = e.message,
                                    isRateLimited = e.status == HttpStatusCode.TooManyRequests,
                                )
                            }
                        }
                    }
                    HttpStatusCode.BadRequest -> {
                        val fullReview = runCatching { approvalService.getReview(token, pin) }.getOrDefault(baseReview)
                        call.respondHtml(HttpStatusCode.BadRequest) {
                            with(AdvisorReviewHtml) {
                                renderReviewPage(
                                    token = token,
                                    review = fullReview,
                                    verifiedPin = pin,
                                    errorMessage = e.message,
                                )
                            }
                        }
                    }
                    HttpStatusCode.Conflict -> {
                        call.respondHtml(HttpStatusCode.Conflict) {
                            with(AdvisorReviewHtml) {
                                renderCompletedPage(baseReview, ctx.approvalLog, bannerMessage = e.message)
                            }
                        }
                    }
                    else -> {
                        call.respondHtml(e.status) {
                            with(AdvisorReviewHtml) {
                                renderErrorPage("Tidak Dapat Memproses Keputusan", e.message)
                            }
                        }
                    }
                }
            }
        }
    }
}
