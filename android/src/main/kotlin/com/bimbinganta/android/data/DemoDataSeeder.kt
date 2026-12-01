package com.bimbinganta.android.data

import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.CreateAdvisorRequest
import com.bimbinganta.shared.model.CreateProjectRequest
import com.bimbinganta.shared.model.CreateReferenceRequest
import com.bimbinganta.shared.model.CreateRevisionRequest
import com.bimbinganta.shared.model.CreateSessionRequest
import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.LinkReferenceRequest
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto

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

    check(r1.id.isNotBlank())
    return student
}
