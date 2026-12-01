package com.bimbinganta.shared.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ApprovalStatus(val label: String) {
    @SerialName("Draft Mahasiswa")
    DRAFT("Draft Mahasiswa"),

    @SerialName("Menunggu Konfirmasi Dosen")
    WAITING("Menunggu Konfirmasi Dosen"),

    @SerialName("Perlu Perbaikan")
    NEEDS_REVISION("Perlu Perbaikan"),

    @SerialName("Diterima (ACC)")
    APPROVED("Diterima (ACC)"),
    ;

    companion object {
        fun fromLabel(value: String?): ApprovalStatus? = entries.firstOrNull {
            it.label.equals(value?.trim(), ignoreCase = true) ||
                it.name.equals(value?.trim(), ignoreCase = true)
        }
    }
}

@Serializable
enum class RevisionPriority(val label: String) {
    @SerialName("Tinggi")
    HIGH("Tinggi"),

    @SerialName("Sedang")
    MEDIUM("Sedang"),

    @SerialName("Rendah")
    LOW("Rendah"),
    ;

    companion object {
        fun fromLabel(value: String?): RevisionPriority? = entries.firstOrNull {
            it.label.equals(value?.trim(), ignoreCase = true) ||
                it.name.equals(value?.trim(), ignoreCase = true)
        }
    }
}

@Serializable
enum class RevisionStatus(val label: String) {
    @SerialName("Belum Dikerjakan")
    NOT_STARTED("Belum Dikerjakan"),

    @SerialName("Sedang Dikerjakan")
    IN_PROGRESS("Sedang Dikerjakan"),

    @SerialName("Selesai")
    COMPLETED("Selesai"),

    @SerialName("Perlu Perbaikan Ulang")
    NEEDS_REWORK("Perlu Perbaikan Ulang"),

    @SerialName("Diterima")
    ACCEPTED("Diterima"),
    ;

    val isDone: Boolean
        get() = this == COMPLETED || this == ACCEPTED

    companion object {
        fun fromLabel(value: String?): RevisionStatus? = entries.firstOrNull {
            it.label.equals(value?.trim(), ignoreCase = true) ||
                it.name.equals(value?.trim(), ignoreCase = true)
        }
    }
}

@Serializable
enum class SessionMethod(val label: String) {
    @SerialName("Luring")
    OFFLINE("Luring"),

    @SerialName("Daring")
    ONLINE("Daring"),

    @SerialName("Asinkron/Chat")
    ASYNC("Asinkron/Chat"),
    ;

    companion object {
        fun fromLabel(value: String?): SessionMethod? = entries.firstOrNull {
            it.label.equals(value?.trim(), ignoreCase = true) ||
                it.name.equals(value?.trim(), ignoreCase = true)
        }
    }
}

@Serializable
enum class ReviewDecision(val label: String) {
    @SerialName("ACC")
    ACC("ACC"),

    @SerialName("Minta Perbaikan")
    REQUEST_REVISION("Minta Perbaikan"),
    ;

    companion object {
        fun fromLabel(value: String?): ReviewDecision? = entries.firstOrNull {
            it.label.equals(value?.trim(), ignoreCase = true) ||
                it.name.equals(value?.trim(), ignoreCase = true)
        }
    }
}

object BimbinganConstants {
    const val ADVISOR_ROLE_1 = "Pembimbing 1"
    const val ADVISOR_ROLE_2 = "Pembimbing 2"
    const val MAX_ADVISORS_PER_PROJECT = 2

    val DEFAULT_CHAPTERS: List<String> = listOf(
        "Bab 1 Pendahuluan",
        "Bab 2 Tinjauan Pustaka",
        "Bab 3 Metodologi Penelitian",
        "Bab 4 Hasil dan Pembahasan",
        "Bab 5 Penutup",
        "Abstrak & Daftar Pustaka",
    )

    const val APPROVAL_DISCLAIMER =
        "Status ACC di aplikasi merupakan konfirmasi progres bimbingan internal dan bukan pengganti tanda tangan resmi (basah) institusi."
}
