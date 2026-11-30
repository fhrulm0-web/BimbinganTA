# Product Requirements Document (PRD): BimbinganTA

| Atribut | Detail |
| :--- | :--- |
| **Nama Produk** | BimbinganTA |
| **Versi Dokumen** | 1.1 (Standalone Offline-First Android MVP) |
| **Status** | Final — Arsitektur Standalone Android (Zero Server) |
| **Target Platform** | Aplikasi Android Native Offline-First (Kotlin + Jetpack Compose, 100% Standalone tanpa backend server) |
| **Pengguna Utama** | Mahasiswa Tingkat Akhir (Skripsi / Tugas Akhir) & Dosen Pembimbing (penerima ringkasan bimbingan via WhatsApp/Share) |

---

## 1. Ringkasan Eksekutif & Konteks Masalah

### 1.1 Latar Belakang & Masalah
Mahasiswa tingkat akhir yang sedang menyusun skripsi atau Tugas Akhir (TA) menghadapi tiga hambatan berulang selama proses bimbingan:
1. **Catatan Bimbingan & Revisi Tercecer:** Arahan dosen pembimbing sering tersebar di chat WhatsApp, catatan kertas, atau komentar terpisah di dokumen sehingga mahasiswa sulit melacak item mana yang sudah selesai, sedang dikerjakan, atau tertinggal antar-bab.
2. **Ketidakpastian Status Penerimaan Revisi:** Mahasiswa sering ragu apakah perbaikan dari sesi sebelumnya sudah dianggap sesuai oleh Pembimbing 1 maupun Pembimbing 2, sementara dosen enggan memakai aplikasi manajemen proyek yang rumit atau mewajibkan pembuatan akun baru.
3. **Pengelolaan Referensi Jurnal yang Tidak Terstruktur:** Saat dosen menyarankan rujukan jurnal atau mahasiswa mencari literatur pendukung revisi, metadata sitasi (penulis, tahun, nama jurnal, DOI) sering dicatat manual secara tidak lengkap atau tidak terhubung langsung dengan poin revisi terkait.

### 1.2 Visi Produk & Proposisi Nilai
**BimbinganTA** hadir sebagai ruang kerja (*workspace*) **Android native offline-first (100% standalone tanpa server)** bagi mahasiswa akhir untuk mencatat sesi bimbingan, memecah dan melacak progres revisi per bab di database SQLite lokal perangkat, mencari serta menautkan jurnal valid langsung melalui **Crossref REST API v1** (dengan cache lokal 30 hari), membagikan ringkasan progres bimbingan yang rapi ke dosen via **WhatsApp / Share** sekaligus mencatat keputusan dosen (**ACC / Perlu Perbaikan**) di aplikasi, serta mengekspor **Kartu Kendali Bimbingan PDF A4** secara lokal.

### 1.3 Prinsip Desain Produk
1. **Offline-First & Zero Server Setup:** Seluruh data proyek TA tersimpan lokal di perangkat Android (SQLite) tanpa perlu registrasi akun server, login password, atau menjalankan backend. Mahasiswa cukup memasang aplikasi (atau klik Run di Android Studio) dan langsung bekerja bahkan tanpa koneksi internet.
2. **Interaksi Minimal (*Low-Friction HCI*) untuk Dosen:** Dosen pembimbing tidak perlu mengunduh aplikasi, membuat akun, atau membuka portal web baru. Mahasiswa cukup mengirim ringkasan revisi terstruktur yang sopan lewat WhatsApp/Share, lalu mencatat status keputusan dosen (**ACC** atau **Perlu Perbaikan + catatan dosen**) langsung pada sesi terkait di aplikasi.
3. **Kepatuhan Administratif Tanpa Risiko Legal:** Status **ACC** di aplikasi berfungsi sebagai **pelacakan status penerimaan progres internal** mahasiswa, **bukan** tanda tangan digital resmi kampus. Pengesahan formal fakultas tetap memakai **tanda tangan fisik (basah)** pada lembar PDF Kartu Kendali Bimbingan A4 yang diekspor langsung dari perangkat.

---

## 2. Target Pengguna, Persona & Peran

### 2.1 Persona Pengguna

| Persona | Peran & Konteks | Kebutuhan Utama | Hambatan (*Pain Points*) |
| :--- | :--- | :--- | :--- |
| **Raka (22 th)** — Mahasiswa Tingkat Akhir | Sedang menyusun Bab 2–4 skripsi dengan 2 dosen pembimbing. Sering bimbingan daring dan tatap muka. | Mencatat poin arahan dosen dengan cepat secara offline, melacak status revisi per bab, mencari & merapikan sitasi jurnal via DOI Crossref, membagikan ringkasan bimbingan ke dosen, dan mencetak Kartu Kendali Bimbingan PDF. | Catatan revisi di chat tenggelam; lupa jurnal apa yang disarankan untuk revisi tertentu; khawatir salah format sitasi; ribet jika aplikasi wajib login/server. |
| **Dr. Sari (45 th)** — Dosen Pembimbing 1 / 2 | Membimbing belasan mahasiswa sekaligus dengan jadwal mengajar dan riset padat. | Menerima ringkasan progres revisi mahasiswa yang singkat, jelas, dan rapi lewat kanal komunikasi yang sudah dipakai sehari-hari (WhatsApp) serta menandatangani Kartu Kendali cetak saat pengesahan. | Enggan mengunduh aplikasi tambahan atau membaca pesan WhatsApp panjang yang tidak terstruktur. |

### 2.2 Matriks Kapabilitas

| Kapabilitas | Mahasiswa (Aplikasi Android Offline-First) | Dosen Pembimbing (Via WhatsApp / Kartu Kendali Cetak) |
| :--- | :---: | :---: |
| Onboarding Profil Lokal (Nama, NIM, Prodi — tanpa server/password) | Ya | Tidak diperlukan |
| Mengelola Profil TA, Bab & Data Pembimbing 1 & 2 | Ya | Melihat konteks pada ringkasan / PDF |
| Mencatat Sesi Bimbingan & Item Revisi (SQLite Lokal) | Ya | Menerima ringkasan terstruktur via WhatsApp |
| Mencari & Menautkan Jurnal DOI Crossref Langsung + Cache 30 Hari | Ya | Melihat daftar rujukan DOI tertaut pada ringkasan |
| Berbagi Ringkasan ke WhatsApp & Mencatat Keputusan Dosen (**ACC / Perlu Perbaikan**) | Ya (mencatat keputusan & catatan dosen) | Memberi arahan/konfirmasi secara langsung atau via chat |
| Ekspor PDF A4 Kartu Kendali Bimbingan Lokal (Kolom TTD Fisik) | Ya (`PdfDocument` + `FileProvider`) | Membubuhkan tanda tangan fisik (basah) |

---

## 3. Ruang Lingkup Multi-Fase (MVP & Roadmap)

### 3.1 Matriks Fitur per Fase

| Modul / Area | Fase 1 (MVP — Standalone Android Offline-First) | Fase 2 (Ekspor Lanjutan & Backup) | Fase 3 (Analitik & Ekosistem) |
| :--- | :--- | :--- | :--- |
| **Profil Lokal & Proyek TA** | Onboarding profil lokal mahasiswa (Nama, NIM, Prodi; opsi **Isi Data Contoh/Demo**), profil judul TA, bab default (Bab 1–5 + Abstrak/Daftar Pustaka + kustom), data Pembimbing 1 & 2. | Multi-proyek (Proposal, Skripsi, Publikasi Jurnal) & backup/restore lokal (`.json`/`.db`). | Template struktur bab otomatis per prodi/fakultas. |
| **Pencatatan Sesi Bimbingan** | Catat tanggal, metode (Luring/Daring/Asinkron), pembimbing, topik/bab, ringkasan arahan secara offline di SQLite. | Pengingat jadwal bimbingan & target revisi via notifikasi lokal / ekspor kalender (`.ics`). | Ringkasan histori otomatis & timeline keseluruhan masa bimbingan. |
| **Tracker Item Revisi** | Pecah arahan jadi butir revisi, tag bab, prioritas, status progres, catatan perbaikan mahasiswa, dan tautan referensi jurnal. | Tautan file draf lokal/cloud & riwayat perubahan per iterasi. | Indikator keterlambatan (*overdue*) & statistik kecepatan penyelesaian revisi. |
| **Berbagi Ringkasan & Konfirmasi Dosen** | Generator pesan ringkasan sopan Bahasa Indonesia (identitas, judul TA, sesi, item revisi + progres, jurnal DOI tertaut) siap **Bagikan ke WhatsApp / Share** (`Intent.ACTION_SEND`) atau salin teks, serta pencatatan langsung keputusan dosen (**Menunggu Konfirmasi**, **Perlu Perbaikan + catatan wajib**, **Diterima (ACC)**) yang menyinkronkan status item revisi `Selesai`. | Template pesan kustom per dosen & pengingat tindak lanjut lokal. | Rekap konfirmasi lintas bab menjelang seminar hasil / sidang. |
| **Pencarian Jurnal DOI Crossref** | Panggilan langsung dari Android ke Crossref REST API v1 (DOI & kata kunci, Polite Pool `mailto` + `User-Agent`), cache SQLite lokal 30 hari, pratinjau metadata, simpan ke pustaka proyek, salin sitasi (APA 7th & IEEE), tautkan ke item revisi, dan input manual fallback saat offline. | Impor/ekspor massal format `.bib` (BibTeX) dan `.ris`, anotasi pribadi per jurnal. | Rekomendasi jurnal terkait berbasis kata kunci topik skripsi & daftar pustaka bab otomatis. |
| **Ekspor Administratif** | Ekspor PDF A4 Kartu Kendali Bimbingan secara lokal (`PdfDocument` + `FileProvider`) lengkap dengan **kolom TTD fisik (basah)** & disclaimer. | Kustomisasi kop/header kampus & logo prodi pada PDF. | Paket arsip lengkap kesiapan sidang (log bimbingan + daftar pustaka + rekap revisi). |

### 3.2 Batasan & Non-Goals (Out-of-Scope)
Untuk menjaga fokus produk tetap tajam, ringan, dan bebas risiko administratif:
- **Tanpa Backend Server di MVP:** Tidak membutuhkan server cloud, autentikasi password jarak jauh, atau web portal Magic Link agar mahasiswa dapat memakai aplikasi secara mandiri dan offline.
- **Bukan Pengganti Tanda Tangan Resmi Fakultas:** Sistem tidak menerbitkan tanda tangan elektronik tersertifikasi (BSrE/PSrE). Pengesahan resmi kampus tetap dilakukan dengan tanda tangan basah pada dokumen PDF yang dicetak.
- **Bukan Portal Akademik Kampus (SIAKAD):** Tidak menyertakan role admin prodi/fakultas, penjadwalan ruang sidang, atau sinkronisasi nilai akademik.
- **Bukan Pengolah Kata (*Word Processor*):** Mahasiswa tetap menulis naskah di Microsoft Word, Google Docs, atau LaTeX; BimbinganTA mencatat arahan, progres revisi, dan referensi jurnalnya.

---

## 4. Alur Pengguna & Diagram Arsitektur

### 4.1 Alur Utama Bimbingan, Revisi & Konfirmasi Dosen (Offline-First)

```mermaid
flowchart TD
    A["Mahasiswa selesai sesi bimbingan"] --> B["Catat sesi bimbingan di aplikasi (SQLite lokal)"]
    B --> C["Pecah arahan menjadi Item Revisi per Bab"]
    C --> D{"Butuh rujukan jurnal?"}
    D -- "Ya" --> E["Cari jurnal langsung via Crossref DOI / kata kunci (atau input manual)"]
    E --> F["Simpan ke Pustaka TA & tautkan ke Item Revisi"]
    F --> G["Mahasiswa kerjakan revisi & perbarui status ke Selesai"]
    D -- "Tidak" --> G
    G --> H["Bagikan ringkasan terstruktur ke Dosen via WhatsApp / Share"]
    H --> I["Dosen meninjau ringkasan & memberi arahan / ACC"]
    I --> J["Mahasiswa catat keputusan dosen di aplikasi"]
    J --> K{"Keputusan Dosen"}
    K -- "Diterima (ACC)" --> L["Status sesi -> Diterima (ACC) & revisi Selesai -> Diterima"]
    K -- "Perlu Perbaikan" --> M["Wajib isi catatan dosen; status revisi Selesai -> Perlu Perbaikan Ulang"]
    M --> G
    L --> O["Ekspor PDF A4 Kartu Kendali Bimbingan secara lokal (dengan kolom TTD fisik)"]
```

### 4.2 Alur Pencarian & Caching Jurnal Langsung ke Crossref API (Android Offline-First)

```mermaid
sequenceDiagram
    actor M as Mahasiswa
    participant APP as Aplikasi Android BimbinganTA
    participant DB as SQLite Lokal (crossref_cache)
    participant CR as Crossref REST API v1

    M->>APP: Masukkan DOI (mis. 10.xxxx/...) atau kata kunci
    APP->>APP: Normalisasi format DOI via :shared DoiNormalizer
    APP->>DB: Cek cache lokal crossref_cache (TTL 30 hari)
    alt Cache Hit (data tersedia & belum kadaluarsa)
        DB-->>APP: Kembalikan metadata tersimpan
        APP-->>M: Tampilkan pratinjau jurnal (badge: Cache)
    else Cache Miss
        APP->>CR: GET /v1/works/{doi}?mailto=tech@bimbinganta.app
        Note over APP,CR: Header User-Agent diset untuk Polite Pool, timeout 5 detik, retry 2x (429/5xx)
        alt DOI Ditemukan (200 OK)
            CR-->>APP: JSON metadata (DOI, title, author, container-title, published/issued)
            APP->>APP: Mapping & normalisasi ke DTO :shared
            APP->>DB: Simpan ke crossref_cache lokal (TTL 30 hari)
            APP-->>M: Tampilkan pratinjau jurnal (badge: Crossref) & tombol Simpan / Tautkan
        else Offline / 404 / Rate Limit / Timeout
            CR-->>APP: Error jaringan / 404 / 429 / Timeout
            APP-->>M: Pesan error Bahasa Indonesia yang ramah + opsi Input Referensi Manual
        end
    end
```

---

## 5. Spesifikasi Fungsional & Acceptance Criteria

### Modul 1 — Profil Lokal Mahasiswa, Proyek Skripsi & Pembimbing (MVP)
- **Deskripsi:** Mahasiswa menyiapkan profil lokal dan satu proyek TA aktif beserta struktur bab dan informasi pembimbing langsung di perangkat tanpa server login.
- **User Story:** Sebagai mahasiswa akhir, saya ingin langsung masuk dengan memasukkan Nama, NIM, dan Program Studi lalu mengatur judul skripsi, daftar bab, serta data Pembimbing 1 dan Pembimbing 2 agar aplikasi langsung bisa dipakai offline.
- **Acceptance Criteria:**
  1. Onboarding profil lokal meminta **Nama Lengkap, NIM, dan Program Studi** (email opsional / default lokal, tanpa password & tanpa server), disertai pilihan memuat profil lokal tersimpan atau tombol **"Isi Data Contoh (Demo)"** untuk pratinjau cepat.
  2. Mahasiswa dapat membuat/mengubah profil TA berisi: Judul Skripsi, Tahun Akademik, serta daftar bab default (`Bab 1 Pendahuluan` s.d. `Bab 5 Penutup` + `Abstrak & Daftar Pustaka`) yang dapat ditambah atau disesuaikan.
  3. Mahasiswa dapat menambahkan dan mengelola dosen pembimbing dengan peran (`Pembimbing 1`, `Pembimbing 2`), nama lengkap beserta gelar, dan NIP/NIDN (opsional untuk kop Kartu Kendali PDF).

### Modul 2 — Pencatatan Sesi Bimbingan (MVP)
- **Deskripsi:** Pencatatan log setiap pertemuan bimbingan (tatap muka maupun daring) di database SQLite lokal.
- **User Story:** Sebagai mahasiswa, saya ingin mencatat hasil setiap pertemuan bimbingan dengan cepat secara offline agar tidak lupa arahan yang diberikan dosen.
- **Acceptance Criteria:**
  1. Form sesi bimbingan mencakup: Tanggal, Pembimbing terkait (`Pembimbing 1` atau `Pembimbing 2`), Metode (`Luring`, `Daring`, `Asinkron/Chat`), Bab utama yang dibahas, dan Ringkasan arahan/catatan umum.
  2. Setiap sesi memiliki status persetujuan: `Draft Mahasiswa`, `Menunggu Konfirmasi Dosen`, `Perlu Perbaikan`, atau `Diterima (ACC)`.
  3. Daftar sesi dapat difilter berdasarkan Pembimbing, Bab, dan Status Konfirmasi.

### Modul 3 — Tracker Item Revisi per Bab (MVP)
- **Deskripsi:** Memecah catatan sesi bimbingan menjadi butir tindakan (*action items*) yang terukur.
- **User Story:** Sebagai mahasiswa, saya ingin memecah arahan dosen menjadi daftar item revisi per bab agar progres pengerjaan saya terpantau jelas.
- **Acceptance Criteria:**
  1. Satu sesi bimbingan dapat memiliki nol atau banyak `RevisionItem`.
  2. Setiap item revisi memiliki: Deskripsi revisi, Bab terkait, Prioritas (`Tinggi`, `Sedang`, `Rendah`), Status (`Belum Dikerjakan`, `Sedang Dikerjakan`, `Selesai`, `Perlu Perbaikan Ulang`, `Diterima`), serta kolom catatan progres mahasiswa.
  3. Dashboard utama menampilkan ringkasan progres persentase penyelesaian revisi secara keseluruhan dan per bab.
  4. Mahasiswa dapat menautkan satu atau lebih `JournalReference` ke setiap item revisi.

### Modul 4 — Berbagi Ringkasan ke WhatsApp & Pencatatan Keputusan Dosen (MVP)
- **Deskripsi:** Alur konfirmasi bimbingan tanpa server dengan membagikan ringkasan terstruktur ke dosen via WhatsApp/Share lalu mencatat keputusan dosen langsung di aplikasi.
- **User Story:** Sebagai mahasiswa, saya ingin membagikan ringkasan progres revisi yang sopan dan rapi ke dosen pembimbing via WhatsApp, lalu mencatat apakah sesi sudah ACC atau perlu perbaikan beserta catatan dosennya di aplikasi.
- **Acceptance Criteria:**
  1. Pada detail sesi bimbingan, aplikasi menyusun teks pesan sopan berbahasa Indonesia berisi: identitas mahasiswa (nama & NIM), judul skripsi, nama pembimbing, tanggal sesi, fokus bab, daftar item revisi beserta catatan progres mahasiswa, serta referensi jurnal DOI yang ditautkan.
  2. Mahasiswa dapat menyalin pesan ke clipboard (*ClipboardManager*) atau langsung menekan **Bagikan ke WhatsApp / Share** menggunakan Android `Intent.ACTION_SEND`.
  3. Mahasiswa dapat memperbarui status sesi langsung pada layar detail/sheet konfirmasi:
     - **Menunggu Konfirmasi Dosen** (mis. setelah ringkasan dikirim ke dosen).
     - **Diterima (ACC)** dengan catatan dosen opsional (otomatis mengubah item revisi berstatus `Selesai` menjadi `Diterima` dan mencatat timestamp keputusan).
     - **Perlu Perbaikan** dengan kolom catatan dosen **wajib diisi** (otomatis mengubah item revisi berstatus `Selesai` menjadi `Perlu Perbaikan Ulang` dan mencatat timestamp keputusan).
  4. Catatan dosen & timestamp keputusan terakhir ditampilkan jelas pada detail sesi.
  5. Antarmuka secara eksplisit mencantumkan keterangan bahwa status ini merupakan **konfirmasi progres bimbingan internal** dan bukan pengganti tanda tangan fisik (basah) resmi institusi.

### Modul 5 — Pencarian & Manajemen Jurnal Langsung via Crossref DOI (MVP)
- **Deskripsi:** Integrasi langsung dari aplikasi Android ke Crossref REST API v1 dengan cache SQLite lokal 30 hari untuk mengambil metadata jurnal ilmiah secara akurat dan menautkannya ke proses revisi skripsi.
- **User Story:** Sebagai mahasiswa, saya ingin mencari jurnal menggunakan nomor DOI atau judulnya langsung lewat Crossref agar metadata referensi saya akurat, tersimpan di cache lokal, siap disitasi, dan terhubung ke item revisi.
- **Acceptance Criteria:**
  1. **Pencarian via DOI:** Menerima input DOI mentah (`10.1038/s41586-021-03292-x`) maupun URL penuh (`https://doi.org/10.1038/...`) dengan pembersihan prefix otomatis via `:shared` `DoiNormalizer`.
  2. **Pencarian via Kata Kunci:** Tab pencarian kata kunci (judul/penulis/topik) yang menampilkan maksimal 10 hasil paling relevan dari Crossref beserta nomor DOI masing-masing.
  3. **Cache Lokal 30 Hari & Pratinjau Metadata:** Menyimpan hasil lookup di tabel SQLite `crossref_cache` (TTL 30 hari), menampilkan badge sumber (`Crossref` vs `Cache`), judul artikel, daftar penulis, tahun terbit, nama jurnal/prosiding (`container-title`), nomor DOI, dan tautan eksternal `https://doi.org/{DOI}`.
  4. **Simpan & Tautkan:** Mahasiswa dapat menyimpan jurnal ke **Pustaka Referensi Proyek TA** (mencegah duplikasi DOI dalam satu proyek) dan menautkannya langsung ke satu/lebih item revisi.
  5. **Generator Sitasi Cepat:** Setiap referensi tersimpan memiliki tombol **Salin Sitasi** dalam format **APA 7th Edition** dan **IEEE** (via `:shared` `CitationFormatter`).
  6. **Fallback Manual (Offline-Safe):** Jika perangkat sedang offline, Crossref gagal/timeout, atau referensi tidak memiliki DOI (mis. buku cetak/peraturan), mahasiswa tetap dapat menginput metadata referensi secara manual.

### Modul 6 — Ekspor Kartu Kendali Bimbingan PDF Lokal (MVP)
- **Deskripsi:** Dokumen cetak resmi pendukung administrasi mahasiswa yang dihasilkan langsung di perangkat Android dengan mempertahankan kolom tanda tangan fisik.
- **User Story:** Sebagai mahasiswa, saya ingin mencetak rekap bimbingan ke format PDF A4 langsung dari HP saya (tanpa server) dengan kolom tanda tangan basah agar bisa disahkan dosen pembimbing sesuai aturan kampus.
- **Acceptance Criteria:**
  1. Mahasiswa dapat memfilter data ekspor berdasarkan Pembimbing 1 atau Pembimbing 2 dan rentang tanggal.
  2. PDF A4 dihasilkan langsung secara lokal menggunakan Android `PdfDocument` dan dibagikan/dibuka melalui `FileProvider` + `Intent.ACTION_SEND` / `Intent.ACTION_VIEW`.
  3. PDF berisi: Header identitas mahasiswa & judul skripsi, nama & NIP/NIDN pembimbing, tabel riwayat bimbingan (No, Tanggal, Bab/Topik & Ringkasan Revisi, Status Konfirmasi Progres), **kolom tanda tangan fisik (basah)** di setiap baris/blok pengesahan bawah halaman, serta catatan disclaimer resmi.

---

## 6. Model Data & Spesifikasi Integrasi Teknis

### 6.1 Model Data Inti (SQLite Lokal Perangkat — `bimbinganta.db`)

```mermaid
erDiagram
    Student ||--o{ ThesisProject : owns
    ThesisProject ||--o{ Advisor : has
    ThesisProject ||--o{ SupervisionSession : tracks
    ThesisProject ||--o{ JournalReference : saves
    Advisor ||--o{ SupervisionSession : guides
    SupervisionSession ||--o{ RevisionItem : produces
    RevisionItem ||--o{ RevisionReferenceLink : links
    JournalReference ||--o{ RevisionReferenceLink : referenced_in

    Student {
        string id PK
        string email
        string full_name
        string nim
        string study_program
    }
    ThesisProject {
        string id PK
        string student_id FK
        string title
        string academic_year
        json chapters_config
    }
    Advisor {
        string id PK
        string project_id FK
        string role
        string name
        string nidn_nip
    }
    SupervisionSession {
        string id PK
        string project_id FK
        string advisor_id FK
        string session_date
        string method
        string chapter_focus
        text summary_notes
        string approval_status
        text advisor_note
        string decided_at
    }
    RevisionItem {
        string id PK
        string session_id FK
        string chapter
        text description
        string priority
        string status
        text student_progress_note
    }
    JournalReference {
        string id PK
        string project_id FK
        string doi
        string doi_canonical
        string title
        json authors
        string container_title
        int published_year
        boolean is_manual
    }
    RevisionReferenceLink {
        string id PK
        string revision_item_id FK
        string journal_reference_id FK
        text context_note
    }
    CrossrefCache {
        string cache_key PK
        text payload_json
        long fetched_at_epoch_ms
    }
```

### 6.2 Arsitektur Data Lokal & Modul Kotlin

Aplikasi menggunakan arsitektur **100% Kotlin Multi-Modul (`:shared` + `:android`)** tanpa backend server:
- **`:shared` (`com.bimbinganta.shared`):** Model DTO `@Serializable`, enum status/prioritas/metode PRD, `DoiNormalizer`, dan `CitationFormatter` (APA 7th & IEEE).
- **`:android` (`com.bimbinganta.android`):**
  - `LocalBimbinganStore` + `SqliteBimbinganStore` (`android.database.sqlite.SQLiteOpenHelper`, `bimbinganta.db`) untuk persistensi offline-first seluruh tabel ERD + `crossref_cache`.
  - `CrossrefDirectClient` (Ktor Client OkHttp) untuk panggilan langsung ke Crossref REST API v1.
  - `LocalBimbinganApi` + `BimbinganRepository` untuk operasi domain lokal & sinkronisasi status revisi.
  - `AndroidLocalPdfGenerator` (`android.graphics.pdf.PdfDocument` + `FileProvider`) untuk ekspor PDF A4 lokal.
  - Jetpack Compose + Material 3 + Navigation Compose untuk antarmuka pengguna berbahasa Indonesia.

### 6.3 Spesifikasi Integrasi Langsung Crossref REST API v1
1. **Endpoint Crossref yang Digunakan:**
   - Lookup DOI spesifik: `GET https://api.crossref.org/v1/works/{doi}?mailto=tech@bimbinganta.app`
   - Pencarian kata kunci: `GET https://api.crossref.org/v1/works?query={keyword}&rows=10&select=DOI,title,author,container-title,published,issued&mailto=tech@bimbinganta.app`
2. **Kepatuhan *Polite Pool*:**
   - Setiap panggilan dari aplikasi Android **wajib** menyertakan parameter `mailto=tech@bimbinganta.app` dan header `User-Agent: BimbinganTA/1.0 (mailto:tech@bimbinganta.app)`.
3. **Pemetaan Field JSON Crossref:**
   - `DOI` (`string`) → `doi`
   - `title[0]` (`array of string`) → `title`
   - `author[]` (`given`, `family`, `sequence`, `name`) → `authors`
   - `container-title[0]` (`array of string`) → `container_title`
   - `published["date-parts"][0][0]` atau fallback `issued["date-parts"][0][0]` → `published_year`
4. **Strategi Caching Lokal & Penanganan Error:**
   - **Caching Lokal:** Respons Crossref disimpan pada tabel SQLite `crossref_cache` dengan TTL **30 hari** sehingga lookup DOI/kata kunci yang sama bekerja instan dan tetap tersedia saat offline.
   - **Normalisasi Input:** Hapus whitespace, awalan `doi:`, `http://dx.doi.org/`, dan `https://doi.org/` melalui `DoiNormalizer` sebelum lookup dan sebelum pengecekan duplikat di pustaka proyek.
   - **Error Handling:**
     - `404 Not Found`: Tampilkan pesan *"DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual."*
     - Offline / `429 Too Many Requests` / `5xx` / Timeout (> 5 detik): Terapkan *exponential backoff* ringan (maks. 2 kali percobaan pada 429/5xx) lalu tampilkan pesan ramah Bahasa Indonesia beserta akses cepat ke formulir **Input Referensi Manual**.

### 6.4 Privasi & Integritas Data Lokal
- **Penyimpanan Privat di Perangkat:** Seluruh data proyek skripsi, catatan bimbingan, dan referensi disimpan secara lokal pada direktori privat aplikasi Android (`bimbinganta.db`) tanpa dikirim ke server pihak ketiga (kecuali query DOI/kata kunci ke Crossref API saat mahasiswa melakukan pencarian jurnal).
- **Integritas Pencatatan Keputusan:** Perubahan status sesi ke `Diterima (ACC)` atau `Perlu Perbaikan` mencatat catatan dosen dan `timestamp` keputusan secara terstruktur serta menjaga konsistensi status item revisi terkait.

---

## 7. Kebutuhan Non-Fungsional & Metrik Keberhasilan (KPI)

### 7.1 Kebutuhan Non-Fungsional
1. **Keandalan Offline-First:**
   - Seluruh alur utama (profil, proyek TA, sesi bimbingan, tracker revisi, pustaka referensi tersimpan, salin sitasi, berbagi ringkasan WhatsApp, pencatatan keputusan dosen, dan ekspor PDF) harus berjalan **100% offline** tanpa koneksi internet.
2. **Performa Pencarian Jurnal:**
   - Waktu respons pencarian DOI pada kondisi *cache hit* lokal **< 100 ms**, dan pada *cache miss* menggunakan batas timeout **5 detik** ke Crossref API.
3. **Usability & Kemudahan Instalasi:**
   - Rekan tim atau mahasiswa dapat membuka proyek di Android Studio dan menekan **Run** langsung tanpa konfigurasi server/database eksternal.
   - Ukuran target tombol aksi utama minimal `48×48 dp` mengikuti pedoman aksesibilitas Material 3.

### 7.2 Metrik Keberhasilan Produk (KPI)

| Kategori | Metrik | Target Fase 1 (3 Bulan Awal) |
| :--- | :--- | :--- |
| **Kesiapan Offline-First** | Keberhasilan seluruh fitur inti saat perangkat tanpa koneksi internet | 100% fitur inti (kecuali lookup Crossref baru) berjalan lancar |
| **Produktivitas Revisi** | Rata-rata tingkat penyelesaian item revisi per sesi bimbingan | ≥ 80% selesai sebelum sesi berikutnya |
| **Adopsi Fitur DOI Crossref** | Proporsi proyek TA aktif yang menautkan minimal 3 referensi DOI Crossref ke revisi/bab | ≥ 70% proyek TA aktif |
| **Keandalan Teknis** | *Cache hit ratio* untuk lookup DOI berulang & tingkat sukses ekspor PDF lokal | Cache hit ≥ 50%; Ekspor PDF sukses ≥ 99% |

---

## 8. Risiko, Asumsi & Mitigasi

| Jenis | Deskripsi Risiko / Asumsi | Dampak | Strategi Mitigasi |
| :--- | :--- | :---: | :--- |
| **Asumsi Administratif** | Kampus mewajibkan tanda tangan fisik (basah) pada Kartu Kendali Bimbingan sebagai syarat seminar/sidang. | Rendah (Terkendali) | Status ACC di aplikasi diposisikan sebagai **pelacakan progres internal**; PDF hasil ekspor lokal tetap menyediakan **kolom tanda tangan fisik** untuk disahkan langsung oleh dosen. |
| **Risiko Dependensi Eksternal** | Perangkat sedang offline, Crossref API mengalami perlambatan/*rate limit*, atau jurnal lokal belum mendaftarkan DOI. | Sedang | Gunakan Polite Pool (`mailto` + `User-Agent`), simpan cache metadata 30 hari di SQLite lokal, dan sediakan formulir input metadata referensi manual sebagai *fallback*. |
| **Risiko Kehilangan Data Perangkat** | Data hanya berada di perangkat lokal jika aplikasi dihapus (uninstall). | Sedang | Sediakan ekspor Kartu Kendali PDF rutin pada MVP dan rencanakan fitur ekspor/impor backup database lokal di Fase 2. |
| **Risiko Adopsi Mahasiswa** | Mahasiswa malas memecah catatan panjang menjadi item revisi terstruktur setelah bimbingan. | Sedang | Desain form input cepat (*quick-add*) satu baris per poin revisi, tombol data contoh (Demo), berbagi ringkasan otomatis ke WhatsApp, serta ekspor PDF instan agar manfaatnya langsung terasa. |
