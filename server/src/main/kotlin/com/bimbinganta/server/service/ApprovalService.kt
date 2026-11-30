package com.bimbinganta.server.service

import com.bimbinganta.server.repository.ApprovalRepository
import com.bimbinganta.server.repository.ApprovalTokenContext
import com.bimbinganta.server.repository.SessionRepository
import com.bimbinganta.server.security.SecurityUtils
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateApprovalLinkRequest
import com.bimbinganta.shared.model.CreateApprovalLinkResponse
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.ReviewResponse
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SubmitReviewRequest
import com.bimbinganta.shared.model.SubmitReviewResponse
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto
import io.ktor.http.HttpStatusCode

class ApprovalService(private val approvalRepository: ApprovalRepository, private val sessionRepository: SessionRepository) {
    companion object {
        const val MAX_FAILED_PIN_ATTEMPTS = 5
        private val PIN_REGEX = Regex("^\\d{4,6}$")
    }

    fun createApprovalLink(
        session: SupervisionSessionDto,
        student: StudentDto,
        project: ThesisProjectDto,
        advisor: AdvisorDto,
        request: CreateApprovalLinkRequest,
        publicBaseUrl: String,
    ): CreateApprovalLinkResponse {
        val days = request.expiresInDays
        if (days !in 1..30) {
            throw ApiException(
                HttpStatusCode.BadRequest,
                "Masa berlaku tautan harus antara 1 hingga 30 hari (disarankan 3, 7, atau 14 hari).",
                "INVALID_EXPIRY",
            )
        }

        val cleanPin = request.pin?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPin != null && !PIN_REGEX.matches(cleanPin)) {
            throw ApiException(
                HttpStatusCode.BadRequest,
                "PIN harus terdiri dari 4 hingga 6 digit angka.",
                "INVALID_PIN_FORMAT",
            )
        }

        val rawToken = SecurityUtils.generateMagicToken()
        val tokenHash = SecurityUtils.sha256Hex(rawToken)
        val pinHash = cleanPin?.let { SecurityUtils.hashPin(it) }

        val linkDto = approvalRepository.createApprovalToken(
            sessionId = session.id,
            advisorId = advisor.id,
            tokenHash = tokenHash,
            pinHash = pinHash,
            expiresInDays = days,
        )

        val reviewUrl = "${publicBaseUrl.trimEnd('/')}/review/$rawToken"
        val pinNotice = if (cleanPin != null) {
            "\nTautan ini dilindungi PIN keamanan yang akan saya sampaikan pada pesan terpisah."
        } else {
            ""
        }

        val whatsappTemplate = buildString {
            append("Assalamu'alaikum / Selamat pagi/siang Bapak/Ibu ${advisor.name},\n\n")
            append("Saya ${student.fullName} (NIM: ${student.nim}, ${student.studyProgram}) ")
            append("izin menyampaikan pembaruan progres revisi bimbingan Tugas Akhir ")
            append("untuk sesi tanggal ${session.sessionDate} (${session.chapterFocus}).\n\n")
            append("Judul TA: ${project.title}\n\n")
            append(
                "Bapak/Ibu dapat meninjau ringkasan revisi dan memberikan konfirmasi progres (ACC / Minta Perbaikan) ",
            )
            append("tanpa perlu login melalui tautan berikut (berlaku $days hari):\n")
            append("$reviewUrl$pinNotice\n\n")
            append("Catatan: Konfirmasi pada tautan ini hanya mencatat status progres internal; ")
            append("pengesahan resmi tetap menggunakan tanda tangan basah pada Kartu Kendali Bimbingan.\n\n")
            append("Terima kasih atas waktu dan bimbingan Bapak/Ibu.")
        }

        return CreateApprovalLinkResponse(
            link = linkDto,
            token = rawToken,
            reviewUrl = reviewUrl,
            whatsappTemplate = whatsappTemplate,
        )
    }

    fun getReview(rawToken: String, pin: String?): ReviewResponse {
        val ctx = requireTokenContext(rawToken)

        if (ctx.isRevoked || ctx.meta.isExpired) {
            return ReviewResponse(
                meta = ctx.meta,
                revisions = emptyList(),
                approvalLog = ctx.approvalLog,
                disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
            )
        }

        if (ctx.meta.isUsed) {
            return ReviewResponse(
                meta = ctx.meta,
                revisions = if (!ctx.meta.requiresPin) {
                    sessionRepository.loadRevisionsForSession(
                        ctx.sessionId,
                    )
                } else {
                    emptyList()
                },
                approvalLog = ctx.approvalLog,
                disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
            )
        }

        if (ctx.meta.requiresPin) {
            ensureNotRateLimited(ctx.tokenHash)
            val cleanPin = pin?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanPin == null) {
                return ReviewResponse(
                    meta = ctx.meta,
                    revisions = emptyList(),
                    approvalLog = ctx.approvalLog,
                    disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
                )
            }
            verifyPinOrThrow(ctx, cleanPin)
        }

        val revisions = sessionRepository.loadRevisionsForSession(ctx.sessionId)
        return ReviewResponse(
            meta = ctx.meta,
            revisions = revisions,
            approvalLog = ctx.approvalLog,
            disclaimer = BimbinganConstants.APPROVAL_DISCLAIMER,
        )
    }

    fun submitDecision(rawToken: String, request: SubmitReviewRequest): SubmitReviewResponse {
        val ctx = requireTokenContext(rawToken)

        if (ctx.isRevoked) {
            throw ApiException(
                HttpStatusCode.Gone,
                "Tautan review ini telah dicabut oleh mahasiswa dan tidak lagi berlaku.",
                "TOKEN_REVOKED",
            )
        }
        if (ctx.meta.isExpired) {
            throw ApiException(
                HttpStatusCode.Gone,
                "Tautan review ini telah kedaluwarsa. Minta mahasiswa untuk membuat tautan baru.",
                "TOKEN_EXPIRED",
            )
        }
        if (ctx.meta.isUsed) {
            throw ApiException(
                HttpStatusCode.Conflict,
                "Keputusan untuk tautan review ini sudah tercatat dan terkunci (satu kali aksi).",
                "TOKEN_ALREADY_USED",
            )
        }

        if (ctx.meta.requiresPin) {
            ensureNotRateLimited(ctx.tokenHash)
            val cleanPin = request.pin?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw ApiException(
                    HttpStatusCode.Unauthorized,
                    "PIN keamanan wajib diisi untuk mengirim keputusan.",
                    "PIN_REQUIRED",
                )
            verifyPinOrThrow(ctx, cleanPin)
        }

        if (request.decision == ReviewDecision.REQUEST_REVISION && request.advisorNote.isNullOrBlank()) {
            throw ApiException(
                HttpStatusCode.BadRequest,
                "Catatan perbaikan wajib diisi singkat saat memilih Minta Perbaikan.",
                "ADVISOR_NOTE_REQUIRED",
            )
        }

        val (log, newStatus) = approvalRepository.recordDecisionAtomically(
            tokenId = ctx.id,
            sessionId = ctx.sessionId,
            decision = request.decision,
            advisorNote = request.advisorNote,
        )

        val message = when (request.decision) {
            ReviewDecision.ACC -> "Terima kasih. Konfirmasi progres ACC telah tercatat."
            ReviewDecision.REQUEST_REVISION -> "Terima kasih. Permintaan perbaikan beserta catatan telah dikirim ke mahasiswa."
        }

        return SubmitReviewResponse(
            log = log,
            approvalStatus = newStatus,
            message = message,
        )
    }

    fun getContextOrNull(rawToken: String): ApprovalTokenContext? {
        if (rawToken.isBlank()) return null
        return approvalRepository.findByTokenHash(SecurityUtils.sha256Hex(rawToken))
    }

    private fun requireTokenContext(rawToken: String): ApprovalTokenContext {
        if (rawToken.isBlank()) {
            throw ApiException(HttpStatusCode.NotFound, "Tautan review tidak ditemukan.", "TOKEN_NOT_FOUND")
        }
        val tokenHash = SecurityUtils.sha256Hex(rawToken)
        return approvalRepository.findByTokenHash(tokenHash)
            ?: throw ApiException(HttpStatusCode.NotFound, "Tautan review tidak ditemukan.", "TOKEN_NOT_FOUND")
    }

    private fun ensureNotRateLimited(tokenHash: String) {
        val recentFailures = approvalRepository.countRecentFailedPinAttempts(tokenHash)
        if (recentFailures >= MAX_FAILED_PIN_ATTEMPTS) {
            throw ApiException(
                HttpStatusCode.TooManyRequests,
                "Terlalu banyak percobaan PIN salah (maksimal 5 kali per 15 menit). Akses token dikunci sementara.",
                "PIN_RATE_LIMITED",
            )
        }
    }

    private fun verifyPinOrThrow(ctx: ApprovalTokenContext, pin: String) {
        val hash = ctx.pinHash ?: return
        if (!SecurityUtils.verifyPin(pin, hash)) {
            val count = approvalRepository.recordFailedPinAttempt(ctx.tokenHash)
            if (count >= MAX_FAILED_PIN_ATTEMPTS) {
                throw ApiException(
                    HttpStatusCode.TooManyRequests,
                    "Terlalu banyak percobaan PIN salah (5 kali dalam 15 menit). Akses token dikunci sementara.",
                    "PIN_RATE_LIMITED",
                )
            }
            val remaining = MAX_FAILED_PIN_ATTEMPTS - count
            throw ApiException(
                HttpStatusCode.Unauthorized,
                "PIN tidak sesuai. Sisa percobaan: $remaining kali.",
                "INVALID_PIN",
            )
        }
        approvalRepository.clearPinAttempts(ctx.tokenHash)
    }
}
