package com.bimbinganta.server.web

import com.bimbinganta.shared.model.ApprovalLogDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.ReviewResponse
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import kotlinx.html.ButtonType
import kotlinx.html.FormEncType
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.style
import kotlinx.html.textArea
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe

object AdvisorReviewHtml {

    private val PAGE_CSS = """
        :root {
            --indigo: #1e3a8a;
            --indigo-soft: #eef2ff;
            --slate-900: #0f172a;
            --slate-700: #334155;
            --slate-500: #64748b;
            --slate-200: #e2e8f0;
            --slate-50: #f8fafc;
            --emerald: #059669;
            --emerald-dark: #047857;
            --emerald-soft: #ecfdf5;
            --amber: #d97706;
            --amber-dark: #b45309;
            --amber-soft: #fffbeb;
            --red: #dc2626;
            --red-soft: #fef2f2;
        }
        * { box-sizing: border-box; }
        body {
            margin: 0;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
            background: var(--slate-50);
            color: var(--slate-900);
            line-height: 1.5;
            -webkit-font-smoothing: antialiased;
        }
        .topbar {
            background: var(--indigo);
            color: #fff;
            padding: 16px;
        }
        .topbar-inner {
            max-width: 640px;
            margin: 0 auto;
        }
        .brand {
            font-size: 13px;
            letter-spacing: 0.04em;
            text-transform: uppercase;
            opacity: 0.85;
            margin: 0 0 4px 0;
        }
        .topbar h1 {
            margin: 0;
            font-size: 20px;
            font-weight: 700;
        }
        .container {
            max-width: 640px;
            margin: 0 auto;
            padding: 16px 14px 40px;
        }
        .card {
            background: #fff;
            border: 1px solid var(--slate-200);
            border-radius: 14px;
            padding: 16px;
            margin-bottom: 14px;
            box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
        }
        .card h2 {
            margin: 0 0 10px 0;
            font-size: 15px;
            color: var(--indigo);
            font-weight: 700;
        }
        .disclaimer {
            background: var(--amber-soft);
            border: 1px solid #f59e0b;
            border-radius: 12px;
            padding: 12px 14px;
            margin-bottom: 14px;
            font-size: 13px;
            color: #78350f;
        }
        .alert-error {
            background: var(--red-soft);
            border: 1px solid #fca5a5;
            color: #991b1b;
            border-radius: 12px;
            padding: 12px 14px;
            margin-bottom: 14px;
            font-size: 14px;
            font-weight: 500;
        }
        .alert-success {
            background: var(--emerald-soft);
            border: 1px solid #6ee7b7;
            color: #065f46;
            border-radius: 12px;
            padding: 16px;
            margin-bottom: 14px;
        }
        .meta-grid {
            display: grid;
            grid-template-columns: 1fr;
            gap: 8px;
            font-size: 14px;
        }
        .meta-row {
            display: flex;
            flex-direction: column;
            border-bottom: 1px solid var(--slate-50);
            padding-bottom: 6px;
        }
        .meta-label {
            font-size: 12px;
            color: var(--slate-500);
            font-weight: 600;
        }
        .meta-value {
            color: var(--slate-900);
            font-weight: 500;
        }
        .pill {
            display: inline-block;
            padding: 3px 10px;
            border-radius: 999px;
            font-size: 12px;
            font-weight: 600;
            margin-right: 6px;
            margin-bottom: 4px;
        }
        .pill-indigo { background: var(--indigo-soft); color: var(--indigo); }
        .pill-emerald { background: var(--emerald-soft); color: var(--emerald-dark); }
        .pill-amber { background: var(--amber-soft); color: var(--amber-dark); }
        .pill-red { background: var(--red-soft); color: var(--red); }
        .pill-slate { background: var(--slate-200); color: var(--slate-700); }
        .rev-item {
            border: 1px solid var(--slate-200);
            border-radius: 12px;
            padding: 12px;
            margin-bottom: 10px;
            background: var(--slate-50);
        }
        .rev-desc {
            margin: 6px 0;
            font-size: 14px;
            font-weight: 600;
        }
        .rev-note {
            margin: 6px 0 0;
            font-size: 13px;
            color: var(--slate-700);
            background: #fff;
            border-left: 3px solid var(--indigo);
            padding: 8px 10px;
            border-radius: 6px;
        }
        .ref-list {
            list-style: none;
            padding: 0;
            margin: 8px 0 0;
        }
        .ref-list li {
            font-size: 13px;
            padding: 8px 10px;
            background: #fff;
            border: 1px solid var(--slate-200);
            border-radius: 8px;
            margin-top: 6px;
        }
        .ref-list a {
            color: var(--indigo);
            font-weight: 600;
            word-break: break-all;
        }
        label.field-label {
            display: block;
            font-size: 14px;
            font-weight: 600;
            margin-bottom: 6px;
            color: var(--slate-900);
        }
        input.pin-input, textarea.note-input {
            width: 100%;
            font-size: 16px;
            padding: 12px 14px;
            border: 1.5px solid #cbd5e1;
            border-radius: 12px;
            background: #fff;
            color: var(--slate-900);
            min-height: 48px;
            font-family: inherit;
        }
        input.pin-input {
            letter-spacing: 0.25em;
            text-align: center;
            font-weight: 700;
            font-size: 20px;
        }
        textarea.note-input {
            min-height: 96px;
            resize: vertical;
        }
        .btn-stack {
            display: flex;
            flex-direction: column;
            gap: 12px;
            margin-top: 14px;
        }
        .btn {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            width: 100%;
            min-height: 52px;
            padding: 12px 18px;
            border: none;
            border-radius: 12px;
            font-size: 16px;
            font-weight: 700;
            cursor: pointer;
            text-decoration: none;
            transition: opacity 0.15s ease;
        }
        .btn:active { opacity: 0.85; }
        .btn-acc {
            background: var(--emerald);
            color: #fff;
        }
        .btn-revise {
            background: var(--amber);
            color: #fff;
        }
        .btn-primary {
            background: var(--indigo);
            color: #fff;
        }
        .hint {
            font-size: 12px;
            color: var(--slate-500);
            margin: 6px 0 0;
        }
    """.trimIndent()

    fun HTML.renderErrorPage(titleText: String, message: String) {
        basePage(titleText) {
            div("card") {
                h2 { +titleText }
                p { +message }
            }
            disclaimerBox()
        }
    }

    fun HTML.renderPinChallengePage(token: String, review: ReviewResponse, errorMessage: String? = null, isRateLimited: Boolean = false) {
        val meta = review.meta
        basePage("Verifikasi PIN — BimbinganTA") {
            disclaimerBox()
            if (errorMessage != null) {
                div("alert-error") { +errorMessage }
            }
            div("card") {
                h2 { +"Konfirmasi Bimbingan Mahasiswa" }
                div("meta-grid") {
                    metaRow("Mahasiswa", "${meta.studentName} (${meta.studentNim})")
                    metaRow("Judul Tugas Akhir", meta.thesisTitle)
                    metaRow("Dosen Pembimbing", "${meta.advisorName} (${meta.advisorRole})")
                    metaRow("Sesi", "${meta.sessionDate} • ${meta.chapterFocus}")
                }
            }
            if (!isRateLimited) {
                div("card") {
                    h2 { +"Masukkan PIN Keamanan" }
                    p("hint") {
                        +"Mahasiswa melindungi tautan ini dengan PIN 4–6 digit. Masukkan PIN yang dikirimkan melalui chat."
                    }
                    form(
                        action = "/review/$token",
                        method = FormMethod.post,
                        encType = FormEncType.applicationXWwwFormUrlEncoded,
                    ) {
                        input(type = InputType.hidden, name = "action") { value = "unlock" }
                        div {
                            label("field-label") {
                                htmlFor = "pin"
                                +"PIN (4–6 digit angka)"
                            }
                            input(type = InputType.password, name = "pin", classes = "pin-input") {
                                id = "pin"
                                required = true
                                attributes["inputmode"] = "numeric"
                                attributes["pattern"] = "[0-9]{4,6}"
                                attributes["maxlength"] = "6"
                                attributes["autocomplete"] = "one-time-code"
                                placeholder = "••••"
                            }
                        }
                        div("btn-stack") {
                            button(type = ButtonType.submit, classes = "btn btn-primary") {
                                +"Buka Ringkasan Revisi"
                            }
                        }
                    }
                }
            }
        }
    }

    fun HTML.renderCompletedPage(review: ReviewResponse, log: ApprovalLogDto?, bannerMessage: String? = null) {
        val meta = review.meta
        basePage("Konfirmasi Tercatat — BimbinganTA") {
            div("alert-success") {
                h2 {
                    style = "margin:0 0 6px; font-size:17px; color:#065f46;"
                    +(bannerMessage ?: "Konfirmasi Progres Bimbingan Sudah Tercatat")
                }
                if (log != null) {
                    p {
                        style = "margin:4px 0; font-size:14px;"
                        strong { +"Keputusan: " }
                        +if (log.decision == ReviewDecision.ACC) {
                            "Terima / ACC (Sudah Sesuai)"
                        } else {
                            "Minta Perbaikan"
                        }
                    }
                    if (!log.advisorNote.isNullOrBlank()) {
                        p {
                            style = "margin:4px 0; font-size:14px;"
                            strong { +"Catatan Dosen: " }
                            +log.advisorNote!!
                        }
                    }
                    p {
                        style = "margin:4px 0; font-size:12px; opacity:0.85;"
                        +"Waktu tercatat: ${log.decidedAt}"
                    }
                }
                p("hint") {
                    +"Tautan ini telah dikunci (satu kali aksi) untuk menjaga integritas catatan bimbingan."
                }
            }

            div("card") {
                h2 { +"Ringkasan Sesi" }
                div("meta-grid") {
                    metaRow("Mahasiswa", "${meta.studentName} (${meta.studentNim})")
                    metaRow("Judul Tugas Akhir", meta.thesisTitle)
                    metaRow("Dosen Pembimbing", "${meta.advisorName} (${meta.advisorRole})")
                    metaRow("Tanggal & Bab Fokus", "${meta.sessionDate} • ${meta.chapterFocus}")
                    metaRow("Status Sesi Terkini", meta.approvalStatus.label)
                }
            }

            disclaimerBox()
        }
    }

    fun HTML.renderReviewPage(token: String, review: ReviewResponse, verifiedPin: String? = null, errorMessage: String? = null) {
        val meta = review.meta
        basePage("Review Bimbingan — ${meta.studentName}") {
            disclaimerBox()

            if (errorMessage != null) {
                div("alert-error") { +errorMessage }
            }

            // Student & Thesis Card
            section("card") {
                h2 { +"Identitas Mahasiswa & Tugas Akhir" }
                div("meta-grid") {
                    metaRow("Mahasiswa", "${meta.studentName} — NIM ${meta.studentNim}")
                    metaRow("Program Studi", meta.studyProgram)
                    metaRow("Judul Tugas Akhir", meta.thesisTitle)
                    metaRow("Dosen Pembimbing", "${meta.advisorName} (${meta.advisorRole})")
                }
            }

            // Session Summary Card
            section("card") {
                h2 { +"Ringkasan Sesi Bimbingan" }
                div {
                    span("pill pill-indigo") { +meta.chapterFocus }
                    span("pill pill-slate") { +meta.sessionMethod.label }
                    span("pill pill-amber") { +meta.sessionDate }
                }
                p {
                    style = "margin:10px 0 0; font-size:14px; color:#334155;"
                    +meta.summaryNotes
                }
            }

            // Revision Items & Linked DOI Journals
            section("card") {
                h2 { +"Daftar Item Revisi (${review.revisions.size})" }
                if (review.revisions.isEmpty()) {
                    p("hint") { +"Belum ada butir revisi yang dilampirkan pada sesi ini." }
                } else {
                    review.revisions.forEach { rev ->
                        revisionCard(rev)
                    }
                }
            }

            // Decision Form (< 60s Mobile HCI)
            section("card") {
                h2 { +"Keputusan Konfirmasi Progres" }
                form(
                    action = "/review/$token",
                    method = FormMethod.post,
                    encType = FormEncType.applicationXWwwFormUrlEncoded,
                ) {
                    id = "decision-form"
                    input(type = InputType.hidden, name = "action") { value = "decide" }
                    if (!verifiedPin.isNullOrBlank()) {
                        input(type = InputType.hidden, name = "pin") { value = verifiedPin }
                    }

                    div {
                        label("field-label") {
                            htmlFor = "advisor_note"
                            +"Catatan Dosen (opsional untuk ACC, wajib untuk Minta Perbaikan)"
                        }
                        textArea(classes = "note-input") {
                            id = "advisor_note"
                            name = "advisor_note"
                            placeholder = "Tulis catatan singkat atau arahan perbaikan..."
                        }
                        p("hint") {
                            id = "note-hint"
                            +"Catatan singkat membantu mahasiswa menindaklanjuti revisi dengan tepat."
                        }
                    }

                    div("btn-stack") {
                        button(type = ButtonType.submit, name = "decision", classes = "btn btn-acc") {
                            value = ReviewDecision.ACC.label
                            +"✓ Terima / ACC (Sudah Sesuai)"
                        }
                        button(type = ButtonType.submit, name = "decision", classes = "btn btn-revise") {
                            id = "btn-request-revision"
                            value = ReviewDecision.REQUEST_REVISION.label
                            +"✎ Minta Perbaikan"
                        }
                    }
                }
            }

            // Tiny progressive enhancement script for immediate mobile feedback
            script {
                unsafe {
                    +"""
                    (function() {
                        var btnRev = document.getElementById('btn-request-revision');
                        var note = document.getElementById('advisor_note');
                        var hint = document.getElementById('note-hint');
                        if (btnRev && note) {
                            btnRev.addEventListener('click', function(e) {
                                if (!note.value || !note.value.trim()) {
                                    e.preventDefault();
                                    note.focus();
                                    note.style.borderColor = '#dc2626';
                                    if (hint) {
                                        hint.textContent = 'Catatan perbaikan wajib diisi singkat sebelum mengirim Minta Perbaikan.';
                                        hint.style.color = '#dc2626';
                                    }
                                }
                            });
                        }
                    })();
                    """.trimIndent()
                }
            }
        }
    }

    private fun HTML.basePage(pageTitle: String, content: kotlinx.html.MAIN.() -> Unit) {
        lang = "id"
        head {
            meta(charset = "utf-8")
            meta(name = "viewport", content = "width=device-width, initial-scale=1")
            title(pageTitle)
            style {
                unsafe { +PAGE_CSS }
            }
        }
        body {
            header("topbar") {
                div("topbar-inner") {
                    p("brand") { +"BimbinganTA • Konfirmasi Dosen Tanpa Login" }
                    h1 { +"Review Progres Bimbingan" }
                }
            }
            main("container") {
                content()
            }
        }
    }

    private fun kotlinx.html.FlowContent.disclaimerBox() {
        div("disclaimer") {
            strong { +"Penting (Konfirmasi Progres Internal): " }
            +BimbinganConstants.APPROVAL_DISCLAIMER
        }
    }

    private fun kotlinx.html.FlowContent.metaRow(labelText: String, valueText: String) {
        div("meta-row") {
            span("meta-label") { +labelText }
            span("meta-value") { +valueText }
        }
    }

    private fun kotlinx.html.FlowContent.revisionCard(rev: RevisionItemDto) {
        div("rev-item") {
            div {
                span("pill pill-indigo") { +rev.chapter }
                val priorityClass = when (rev.priority) {
                    RevisionPriority.HIGH -> "pill pill-red"
                    RevisionPriority.MEDIUM -> "pill pill-amber"
                    RevisionPriority.LOW -> "pill pill-slate"
                }
                span(priorityClass) { +"Prioritas: ${rev.priority.label}" }

                val statusClass = when (rev.status) {
                    RevisionStatus.COMPLETED, RevisionStatus.ACCEPTED -> "pill pill-emerald"
                    RevisionStatus.NEEDS_REWORK -> "pill pill-red"
                    else -> "pill pill-slate"
                }
                span(statusClass) { +rev.status.label }
            }
            p("rev-desc") { +rev.description }
            if (!rev.studentProgressNote.isNullOrBlank()) {
                div("rev-note") {
                    strong { +"Catatan Mahasiswa: " }
                    +rev.studentProgressNote!!
                }
            }
            if (rev.references.isNotEmpty()) {
                ul("ref-list") {
                    rev.references.forEach { ref ->
                        referenceListItem(ref)
                    }
                }
            }
        }
    }

    private fun kotlinx.html.UL.referenceListItem(ref: JournalReferenceDto) {
        li {
            strong { +ref.title }
            val metaParts = buildList {
                val authorSummary = ref.authors.take(3).mapNotNull { a ->
                    a.family ?: a.name ?: a.given
                }.joinToString(", ")
                if (authorSummary.isNotBlank()) add(authorSummary)
                ref.publishedYear?.let { add(it.toString()) }
                ref.containerTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            if (metaParts.isNotEmpty()) {
                p("hint") { +metaParts.joinToString(" • ") }
            }
            val linkUrl = ref.url ?: ref.doi?.takeIf { it.isNotBlank() }?.let { "https://doi.org/$it" }
            if (linkUrl != null) {
                a(href = linkUrl, target = "_blank") {
                    attributes["rel"] = "noopener noreferrer"
                    +"DOI: ${ref.doi ?: linkUrl}"
                }
            }
        }
    }
}
