# Product Requirements Document (PRD): BimbinganTA

| Atribut | Detail |
| :--- | :--- |
| **Nama Produk** | BimbinganTA |
| **Versi Dokumen** | 1.0 (Baseline Komprehensif Multi-Fase) |
| **Status** | Draft Final untuk Review & Persiapan Desain/Implementasi |
| **Target Platform** | Aplikasi Android Native (Kotlin + Jetpack Compose) untuk mahasiswa + Server Kotlin Ktor dengan halaman web mobile-first `/review/{token}` untuk dosen pembimbing |
| **Pengguna Utama** | Mahasiswa Tingkat Akhir (Skripsi / Tugas Akhir) & Dosen Pembimbing (Reviewer Ringan) |

---

## 1. Ringkasan Eksekutif & Konteks Masalah

### 1.1 Latar Belakang & Masalah
Mahasiswa tingkat akhir yang sedang menyusun skripsi atau Tugas Akhir (TA) menghadapi tiga hambatan berulang selama proses bimbingan:
1. **Catatan Bimbingan & Revisi Tercecer:** Arahan dosen pembimbing sering tersebar di chat WhatsApp, catatan kertas, atau komentar terpisah di dokumen sehingga mahasiswa sulit melacak item mana yang sudah selesai, sedang dikerjakan, atau tertinggal antar-bab.
2. **Ketidakpastian Status Penerimaan Revisi:** Mahasiswa sering ragu apakah perbaikan dari sesi sebelumnya sudah dianggap sesuai oleh Pembimbing 1 maupun Pembimbing 2, sementara dosen enggan memakai aplikasi manajemen proyek yang rumit dan mewajibkan pembuatan akun baru.
3. **Pengelolaan Referensi Jurnal yang Tidak Terstruktur:** Saat dosen menyarankan rujukan jurnal atau mahasiswa mencari literatur pendukung revisi, metadata sitasi (penulis, tahun, nama jurnal, DOI) sering dicatat manual secara tidak lengkap atau tidak terhubung langsung dengan poin revisi terkait.

### 1.2 Visi Produk & Proposisi Nilai
**BimbinganTA** hadir sebagai ruang kerja (*workspace*) terpusat bagi mahasiswa akhir untuk mencatat sesi bimbingan, memecah dan melacak progres revisi per bab, mencari serta menautkan jurnal valid melalui **DOI Crossref**, dan memverifikasi status penerimaan revisi dari dosen pembimbing melalui **Magic Link** tanpa perlu login.

### 1.3 Prinsip Desain Produk
1. **Mahasiswa-Sentris:** Seluruh inisiatif pencatatan, pembaruan progres revisi, dan pengelolaan pustaka referensi berada di kendali mahasiswa tanpa bergantung pada adopsi penuh sistem oleh kampus.
2. **Interaksi Minimal (*Low-Friction HCI*) untuk Dosen:** Dosen pembimbing tidak perlu mendaftar, membuat kata sandi, atau mempelajari dashboard. Dosen cukup membuka tautan review, membaca ringkasan dalam hitungan detik, lalu menekan **ACC** atau **Minta Perbaikan**.
3. **Kepatuhan Administratif Tanpa Risiko Legal:** Status **ACC** di aplikasi berfungsi sebagai **konfirmasi status penerimaan progres internal** (agar mahasiswa tahu apakah revisi/bab sudah diterima atau perlu diperbaiki), **bukan** tanda tangan digital resmi kampus. Pengesahan formal fakultas tetap memakai **tanda tangan fisik (basah)** pada lembar PDF Kartu Kendali Bimbingan yang diekspor dari aplikasi.

---

## 2. Target Pengguna, Persona & Hak Akses

### 2.1 Persona Pengguna

| Persona | Peran & Konteks | Kebutuhan Utama | Hambatan (*Pain Points*) |
| :--- | :--- | :--- | :--- |
| **Raka (22 th)** — Mahasiswa Tingkat Akhir | Sedang menyusun Bab 2–4 skripsi dengan 2 dosen pembimbing. Sering bimbingan daring dan tatap muka. | Mencatat poin arahan dosen dengan cepat, melacak status revisi per bab, mencari & merapikan sitasi jurnal via DOI, dan mengetahui apakah revisinya sudah diterima dosen. | Catatan revisi di chat tenggelam; lupa jurnal apa yang disarankan untuk revisi tertentu; khawatir salah format sitasi. |
| **Dr. Sari (45 th)** — Dosen Pembimbing 1 / 2 | Membimbing belasan mahasiswa sekaligus dengan jadwal mengajar dan riset padat. | Memastikan mahasiswa benar-benar menindaklanjuti revisi yang diminta sebelumnya tanpa harus membuka portal baru atau mengingat akun/password tambahan. | Enggan mengunduh aplikasi atau mengisi form panjang; membaca pesan WhatsApp panjang yang tidak terstruktur. |

### 2.2 Matriks Hak Akses

| Kapabilitas | Mahasiswa (Pemilik Proyek TA) | Dosen Pembimbing (Via Magic Link) |
| :--- | :---: | :---: |
| Registrasi & Login Akun | Ya | Tidak (Akses via token tautan aman) |
| Mengelola Profil TA & Data Pembimbing 1 & 2 | Ya | Lihat saja (konteks review) |
| Mencatat Sesi Bimbingan & Item Revisi | Ya | Lihat ringkasan sesi & item revisi |
| Mencari & Menautkan Jurnal DOI Crossref | Ya | Lihat metadata & tautan jurnal tertaut |
| Memberi Status **ACC / Minta Perbaikan** + Catatan | Tidak | Ya |
| Mencabut / Memperbarui Masa Berlaku Magic Link | Ya | Tidak |
| Ekspor PDF Kartu Kendali Bimbingan (Kolom TTD Fisik) | Ya | Tidak (opsional pratinjau) |

---

## 3. Ruang Lingkup Multi-Fase (MVP & Roadmap)

### 3.1 Matriks Fitur per Fase

| Modul / Area | Fase 1 (MVP) | Fase 2 (Kolaborasi & Otomasi) | Fase 3 (Analitik & Ekosistem) |
| :--- | :--- | :--- | :--- |
| **Autentikasi & Profil TA** | Registrasi/login mahasiswa, profil judul TA, bab default (Bab 1–5 + custom), data Pembimbing 1 & 2. | Multi-proyek (Proposal, Skripsi, Publikasi Jurnal). | Template struktur bab otomatis per prodi/fakultas. |
| **Pencatatan Sesi Bimbingan** | Catat tanggal, metode (luring/daring), pembimbing, topik/bab, ringkasan arahan. | Pengingat jadwal bimbingan & target revisi via Email / tautan kalender (`.ics`). | Ringkasan histori otomatis & timeline keseluruhan masa bimbingan. |
| **Tracker Item Revisi** | Pecah arahan jadi butir revisi, tag bab, prioritas, status progres, catatan perbaikan. | Tautan file draf eksternal (Google Drive/PDF link) & riwayat perubahan per iterasi. | Indikator keterlambatan (*overdue*) & statistik kecepatan penyelesaian revisi. |
| **Konfirmasi Dosen (Magic Link)** | Tautan aman bertoken per sesi/batch, opsi PIN ringan, aksi **ACC** atau **Minta Perbaikan + Catatan**, audit timestamp. | Pengingat tindak lanjut ringan (*nudge*) ke email dosen jika belum direspons dalam X hari. | Mode review batch multi-bab menjelang sidang/seminar hasil. |
| **Pencarian Jurnal DOI Crossref** | Cari lewat nomor DOI & kata kunci via Crossref REST API, pratinjau metadata, simpan ke pustaka proyek, salin sitasi (APA 7th & IEEE), tautkan ke item revisi/bab. | Impor/ekspor massal format `.bib` (BibTeX) dan `.ris`, filter duplikat DOI, catatan/anotasi pribadi per jurnal. | Rekomendasi jurnal terkait berbasis kata kunci topik skripsi & daftar pustaka bab otomatis. |
| **Ekspor Administratif** | Ekspor PDF Kartu Kendali Bimbingan lengkap dengan **kolom TTD fisik (basah)**. | Kustomisasi kop/header kampus & logo prodi pada PDF. | Paket arsip lengkap kesiapan sidang (log bimbingan + daftar pustaka + rekap revisi). |

### 3.2 Batasan & Non-Goals (Out-of-Scope)
Untuk menjaga fokus produk tetap tajam dan bebas risiko administratif:
- **Bukan Pengganti Tanda Tangan Resmi Fakultas:** Sistem tidak menerbitkan tanda tangan elektronik tersertifikasi (BSrE/PSrE). Pengesahan resmi kampus tetap dilakukan dengan tanda tangan basah pada dokumen PDF yang dicetak.
- **Bukan Portal Akademik Kampus (SIAKAD):** Tidak menyertakan role admin prodi/fakultas, penjadwalan ruang sidang, atau sinkronisasi nilai akademik pada Fase 1–3 awal.
- **Bukan Pengolah Kata (*Word Processor*):** Mahasiswa tetap menulis naskah di Microsoft Word, Google Docs, atau LaTeX; BimbinganTA mencatat arahan, progres revisi, dan referensi jurnalnya.

---

## 4. Alur Pengguna & Diagram Arsitektur

### 4.1 Alur Utama Bimbingan, Revisi & Konfirmasi Dosen

```mermaid
flowchart TD
    A["Mahasiswa selesai sesi bimbingan"] --> B["Catat sesi bimbingan (Pembimbing 1 / 2)"]
    B --> C["Pecah arahan menjadi Item Revisi per Bab"]
    C --> D{"Butuh rujukan jurnal?"}
    D -- "Ya" --> E["Cari jurnal via DOI / kata kunci (Crossref)"]
    E --> F["Simpan metadata & tautkan ke Item Revisi"]
    F --> G["Mahasiswa kerjakan revisi & perbarui status ke Selesai"]
    D -- "Tidak" --> G
    G --> H["Buat Magic Link Review untuk sesi/batch terkait"]
    H --> I["Kirim tautan ke Dosen Pembimbing"]
    I --> J["Dosen buka tautan tanpa login (< 1 menit)"]
    J --> K{"Keputusan Dosen"}
    K -- "ACC (Diterima)" --> L["Status sesi & revisi tercatat Diterima (ACC)"]
    K -- "Minta Perbaikan" --> M["Dosen tulis catatan perbaikan singkat"]
    M --> N["Status kembali ke Perlu Perbaikan di dashboard mahasiswa"]
    N --> G
    L --> O["Ekspor PDF Kartu Kendali Bimbingan (dengan kolom TTD fisik)"]
```

### 4.2 Alur Pencarian & Caching Jurnal via Crossref API

```mermaid
sequenceDiagram
    actor M as Mahasiswa
    participant FE as Frontend BimbinganTA
    participant BE as Backend Proxy & Cache
    participant DB as Database / Cache Store
    participant CR as Crossref REST API v1

    M->>FE: Masukkan DOI (mis. 10.xxxx/...) atau kata kunci
    FE->>BE: GET /api/journals/lookup?doi=... atau ?q=...
    BE->>BE: Normalisasi format DOI (hapus prefix https://doi.org/)
    BE->>DB: Cek cache metadata DOI
    alt Cache Hit (data tersedia & belum kadaluarsa)
        DB-->>BE: Kembalikan metadata tersimpan
        BE-->>FE: 200 OK (sumber: cache)
    else Cache Miss
        BE->>CR: GET /v1/works/{doi}?mailto=contact@bimbinganta.app
        Note over BE,CR: Header User-Agent diset untuk Polite Pool
        alt DOI Ditemukan (200 OK)
            CR-->>BE: JSON metadata (DOI, title, author, container-title, published/issued)
            BE->>BE: Mapping & normalisasi ke skema internal
            BE->>DB: Simpan ke cache metadata
            BE-->>FE: 200 OK (sumber: crossref)
        else DOI Tidak Ditemukan (404) atau Error/Rate Limit
            CR-->>BE: 404 / 429 / Timeout
            BE-->>FE: Pesan error ramah + opsi input metadata manual
        end
    end
    FE-->>M: Tampilkan pratinjau jurnal & tombol Simpan / Tautkan ke Revisi
```

---

## 5. Spesifikasi Fungsional & Acceptance Criteria

### Modul 1 — Manajemen Proyek Skripsi & Pembimbing (MVP)
- **Deskripsi:** Mahasiswa menyiapkan satu proyek TA aktif beserta struktur bab dan informasi pembimbing.
- **User Story:** Sebagai mahasiswa akhir, saya ingin mengatur judul skripsi, daftar bab, serta data Pembimbing 1 dan Pembimbing 2 agar setiap catatan bimbingan dan revisi langsung terkelompok rapi.
- **Acceptance Criteria:**
  1. Mahasiswa dapat membuat profil TA berisi: Judul Skripsi, Nama Mahasiswa, NIM, Program Studi/Fakultas, dan Tahun Akademik.
  2. Sistem otomatis menyediakan daftar bab default (`Bab 1 Pendahuluan` s.d. `Bab 5 Penutup` + `Abstrak / Daftar Pustaka`) yang dapat diubah namanya atau ditambah bab kustom.
  3. Mahasiswa dapat menambahkan minimal 1 dan maksimal 2 (atau lebih) dosen pembimbing dengan peran (`Pembimbing 1`, `Pembimbing 2`), nama lengkap beserta gelar, dan NIP/NIDN (opsional untuk kop Kartu Bimbingan).

### Modul 2 — Pencatatan Sesi Bimbingan (MVP)
- **Deskripsi:** Pencatatan log setiap pertemuan bimbingan (tatap muka maupun daring).
- **User Story:** Sebagai mahasiswa, saya ingin mencatat hasil setiap pertemuan bimbingan dengan cepat agar tidak lupa arahan yang diberikan dosen.
- **Acceptance Criteria:**
  1. Form sesi bimbingan mencakup: Tanggal & waktu, Pembimbing terkait (`Pembimbing 1` atau `Pembimbing 2`—satu pembimbing per entri sesi agar status konfirmasi ACC masing-masing tetap independen), Metode (`Luring`, `Daring`, `Asinkron/Chat`), Bab utama yang dibahas, dan Ringkasan arahan/catatan umum.
  2. Setiap sesi memiliki status persetujuan: `Draft Mahasiswa`, `Menunggu Konfirmasi Dosen`, `Perlu Perbaikan`, atau `Diterima (ACC)`.
  3. Daftar sesi dapat difilter berdasarkan Pembimbing, Bab, dan Status Konfirmasi.

### Modul 3 — Tracker Item Revisi per Bab (MVP)
- **Deskripsi:** Memecah catatan sesi bimbingan menjadi butir tindakan (*action items*) yang terukur.
- **User Story:** Sebagai mahasiswa, saya ingin memecah arahan dosen menjadi daftar item revisi per bab agar progres pengerjaan saya terpantau jelas.
- **Acceptance Criteria:**
  1. Satu sesi bimbingan dapat memiliki nol atau banyak `RevisionItem`.
  2. Setiap item revisi memiliki: Deskripsi revisi, Bab terkait, Prioritas (`Tinggi`, `Sedang`, `Rendah`), Status (`Belum Dikerjakan`, `Sedang Dikerjakan`, `Selesai`, `Perlu Perbaikan Ulang`, `Diterima`), serta kolom catatan respon mahasiswa (misalnya penjelasan bagian mana yang sudah diubah).
  3. Dashboard utama menampilkan ringkasan progres persentase penyelesaian revisi secara keseluruhan dan per bab.
  4. Mahasiswa dapat menautkan satu atau lebih `JournalReference` ke setiap item revisi.

### Modul 4 — Konfirmasi Persetujuan Dosen via Magic Link (MVP)
- **Deskripsi:** Tautan review instan tanpa login agar dosen pembimbing dapat mengonfirmasi status penerimaan revisi/bab dengan beban interaksi serendah mungkin.
- **User Story:** Sebagai mahasiswa, saya ingin mengirim satu tautan ringkas kepada dosen pembimbing agar beliau dapat langsung meninjau progres revisi saya dan menandai ACC atau meminta perbaikan tanpa harus membuat akun.
- **Acceptance Criteria:**
  1. Mahasiswa dapat men-generate Magic Link untuk satu sesi bimbingan (beserta item revisi yang berstatus `Selesai`), dengan pilihan:
     - Masa berlaku token (default 7 hari; opsi 3 / 7 / 14 hari).
     - Opsional PIN 4–6 digit yang dibagikan mahasiswa kepada dosen melalui kanal komunikasi terpisah (mis. WhatsApp).
  2. Mahasiswa dapat melihat teks pesan siap salin (*template* sopan berbahasa Indonesia untuk WhatsApp/Email) berisi tautan review.
  3. Halaman Magic Link (dioptimalkan untuk layar ponsel):
     - Menampilkan identitas mahasiswa, judul skripsi, nama dosen tujuan, tanggal sesi, daftar item revisi, catatan perbaikan mahasiswa, dan referensi jurnal DOI yang ditautkan.
     - Menyediakan tepat dua tombol aksi utama: **Terima / ACC (Sudah Sesuai)** dan **Minta Perbaikan**.
     - Jika dosen memilih **Minta Perbaikan**, kolom catatan tambahan muncul dan wajib diisi singkat sebelum dikirim; jika memilih **ACC**, catatan bersifat opsional.
  4. Setelah dosen mengirim keputusan, sistem mencatat `timestamp`, status baru pada sesi & item revisi terkait, serta menampilkan halaman konfirmasi selesai kepada dosen.
  5. Tautan yang sudah digunakan untuk aksi final atau sudah dicabut mahasiswa tidak dapat disalahgunakan untuk mengubah keputusan secara berulang tanpa pembuatan tautan baru.
  6. Antarmuka secara eksplisit mencantumkan keterangan bahwa status ini merupakan **konfirmasi progres bimbingan** dan bukan tanda tangan resmi institusi.

### Modul 5 — Pencarian & Manajemen Jurnal via Crossref DOI (MVP)
- **Deskripsi:** Integrasi langsung ke Crossref untuk mengambil metadata jurnal ilmiah secara akurat dan menautkannya ke proses revisi skripsi.
- **User Story:** Sebagai mahasiswa, saya ingin mencari jurnal menggunakan nomor DOI atau judulnya lewat Crossref agar metadata referensi saya akurat, siap disitasi, dan terhubung ke item revisi dosen.
- **Acceptance Criteria:**
  1. **Pencarian via DOI:** Menerima input DOI mentah (`10.1038/s41586-021-03292-x`) maupun URL penuh (`https://doi.org/10.1038/...`) dengan pembersihan prefix otomatis sebelum memanggil API.
  2. **Pencarian via Kata Kunci:** Jika mahasiswa belum memiliki DOI, tersedia tab pencarian kata kunci (judul/penulis/topik) yang menampilkan maksimal 10 hasil paling relevan dari Crossref beserta nomor DOI masing-masing.
  3. **Pratinjau Metadata:** Menampilkan judul artikel, daftar penulis, tahun terbit, nama jurnal/prosiding (`container-title`), nomor DOI, dan tautan eksternal `https://doi.org/{DOI}`.
  4. **Simpan & Tautkan:** Mahasiswa dapat menyimpan jurnal ke **Pustaka Referensi Proyek TA** (mencegah duplikasi DOI dalam satu proyek) dan menautkannya langsung ke satu/lebih item revisi atau bab.
  5. **Generator Sitasi Cepat:** Setiap referensi tersimpan memiliki tombol **Salin Sitasi** dalam format **APA 7th Edition** dan **IEEE**.
  6. **Fallback Manual:** Jika pencarian Crossref gagal atau referensi tidak memiliki DOI (mis. buku cetak/peraturan), mahasiswa tetap dapat menginput metadata referensi secara manual.

### Modul 6 — Ekspor Kartu Kendali Bimbingan PDF (MVP)
- **Deskripsi:** Dokumen cetak resmi pendukung administrasi mahasiswa dengan mempertahankan tanda tangan fisik.
- **User Story:** Sebagai mahasiswa, saya ingin mencetak rekap bimbingan ke format PDF yang rapi dan memiliki kolom tanda tangan basah agar bisa disahkan dosen pembimbing sesuai aturan kampus.
- **Acceptance Criteria:**
  1. Mahasiswa dapat memfilter data ekspor berdasarkan Pembimbing 1 atau Pembimbing 2 dan rentang tanggal.
  2. PDF berisi: Header identitas mahasiswa & judul skripsi, nama & NIP/NIDN pembimbing, tabel riwayat bimbingan (No, Tanggal, Bab/Topik & Ringkasan Revisi, Status Konfirmasi Progres Online), serta **kolom tanda tangan fisik (basah)** di setiap baris atau di blok pengesahan bawah halaman.

### Ringkasan Spesifikasi Fase 2 & Fase 3 (Roadmap)
- **Fase 2 — Kolaborasi & Otomasi:**
  - *Pengingat & Deadline Revisi:* Mahasiswa dapat menetapkan target tanggal selesai per item revisi dan menerima pengingat email otomatis.
  - *Tautan Draf & Iterasi:* Mahasiswa dapat menautkan URL dokumen draf (mis. Google Docs / PDF cloud) pada sesi review Magic Link dan menyimpan riwayat antar-iterasi revisi.
  - *Ekspor BibTeX & RIS:* Unduh seluruh pustaka referensi proyek TA dalam format `.bib` atau `.ris` untuk digunakan langsung di Zotero, Mendeley, atau LaTeX.
- **Fase 3 — Analitik & Ekosistem:**
  - *Dashboard Analitik TA:* Grafik tren penyelesaian revisi per minggu, distribusi jumlah revisi per bab, dan rata-rata waktu respons antar-bimbingan.
  - *Kustomisasi Template PDF Kampus:* Pilihan tata letak header/kolom Kartu Kendali Bimbingan yang dapat disesuaikan dengan format prodi masing-masing.

---

## 6. Model Data & Spesifikasi Integrasi Teknis

### 6.1 Model Data Inti (ERD)

```mermaid
erDiagram
    Student ||--o{ ThesisProject : owns
    ThesisProject ||--o{ Advisor : has
    ThesisProject ||--o{ SupervisionSession : tracks
    ThesisProject ||--o{ JournalReference : saves
    Advisor ||--o{ SupervisionSession : guides
    SupervisionSession ||--o{ RevisionItem : produces
    SupervisionSession ||--o{ ApprovalToken : generates
    Advisor ||--o{ ApprovalToken : targets
    ApprovalToken ||--o{ ApprovalLog : records
    RevisionItem ||--o{ RevisionReferenceLink : links
    JournalReference ||--o{ RevisionReferenceLink : referenced_in

    Student {
        uuid id PK
        string email
        string full_name
        string nim
        string study_program
    }
    ThesisProject {
        uuid id PK
        uuid student_id FK
        string title
        string academic_year
        json chapters_config
    }
    Advisor {
        uuid id PK
        uuid project_id FK
        string role
        string name
        string nidn_nip
    }
    SupervisionSession {
        uuid id PK
        uuid project_id FK
        uuid advisor_id FK
        date session_date
        string method
        string chapter_focus
        text summary_notes
        string approval_status
    }
    RevisionItem {
        uuid id PK
        uuid session_id FK
        string chapter
        text description
        string priority
        string status
        text student_progress_note
    }
    JournalReference {
        uuid id PK
        uuid project_id FK
        string doi
        string title
        json authors
        string container_title
        int published_year
        text raw_crossref_meta
        boolean is_manual
    }
    RevisionReferenceLink {
        uuid id PK
        uuid revision_item_id FK
        uuid journal_reference_id FK
        text context_note
    }
    ApprovalToken {
        uuid id PK
        uuid session_id FK
        uuid advisor_id FK
        string token_hash
        string pin_hash
        timestamp expires_at
        timestamp used_at
        boolean is_revoked
    }
    ApprovalLog {
        uuid id PK
        uuid approval_token_id FK
        string decision
        text advisor_note
        timestamp decided_at
    }
```

### 6.2 Kontrak API Internal (Ringkas)

| Endpoint | Metode | Tujuan |
| :--- | :---: | :--- |
| `/api/projects/{id}/sessions` | `GET`, `POST` | Mengambil daftar & mencatat sesi bimbingan baru |
| `/api/sessions/{id}/revisions` | `POST`, `PATCH` | Menambah atau memperbarui status item revisi |
| `/api/journals/lookup` | `GET` | Pencarian DOI / kata kunci lewat backend proxy + cache ke Crossref |
| `/api/projects/{id}/references` | `GET`, `POST`, `DELETE` | Mengelola pustaka jurnal tersimpan pada proyek TA |
| `/api/revisions/{id}/references` | `POST`, `DELETE` | Menautkan/melepas referensi jurnal pada item revisi |
| `/api/sessions/{id}/approval-links` | `POST`, `DELETE` | Membuat atau mencabut Magic Link konfirmasi dosen |
| `/api/review/{token}` | `GET`, `POST` | Endpoint publik berproteksi token/PIN untuk menampilkan ringkasan & mengirim keputusan dosen |
| `/api/projects/{id}/export/pdf` | `GET` | Menghasilkan PDF Kartu Kendali Bimbingan dengan kolom TTD fisik |

### 6.3 Spesifikasi Integrasi Crossref REST API v1
1. **Endpoint Crossref yang Digunakan:**
   - Lookup DOI spesifik: `GET https://api.crossref.org/v1/works/{doi}`
   - Pencarian kata kunci: `GET https://api.crossref.org/v1/works?query={keyword}&rows=10&select=DOI,title,author,container-title,published,issued`
2. **Kepatuhan *Polite Pool*:**
   - Setiap panggilan dari backend **wajib** menyertakan parameter `mailto` (mis. `?mailto=tech@bimbinganta.app`) dan header `User-Agent` deskriptif (mis. `BimbinganTA/1.0 (mailto:tech@bimbinganta.app)`).
   - Dengan Polite Pool, layanan mendapatkan kuota lebih tinggi dibanding Public Pool (Single DOI: hingga 10 permintaan/detik dengan konkurensi 3; Queries/Filters: 3–5 permintaan/detik dengan konkurensi 3–5).
3. **Pemetaan Field JSON Crossref:**
   - `DOI` (`string`) → `doi`
   - `title[0]` (`array of string`) → `title`
   - `author[]` (`given`, `family`, `sequence`) → `authors`
   - `container-title[0]` (`array of string`) → `container_title`
   - `published["date-parts"][0][0]` atau fallback `issued["date-parts"][0][0]` → `published_year`
4. **Strategi Caching & Penanganan Error:**
   - **Caching:** Respons Crossref untuk DOI yang sama disimpan pada lapisan cache backend (mis. Redis / tabel cache DB dengan TTL 30 hari) sehingga aplikasi tidak memukul endpoint Crossref berulang kali.
   - **Normalisasi Input:** Hapus whitespace, awalan `doi:`, `http://dx.doi.org/`, dan `https://doi.org/` sebelum lookup.
   - **Error Handling:**
     - `404 Not Found`: Tampilkan pesan *"DOI tidak ditemukan di Crossref. Periksa kembali nomor DOI atau gunakan input manual."*
     - `429 Too Many Requests` / `5xx` / Timeout (> 5 detik): Terapkan *exponential backoff* ringan (maks. 2 kali percobaan) lalu tawarkan penyimpanan metadata manual agar alur belajar mahasiswa tidak terblokir.

### 6.4 Keamanan Magic Link Dosen
- **Entropi Token:** Token dihasilkan menggunakan CSPRNG minimal 256-bit (URL-safe), dan hanya nilai *hash*-nya (`token_hash`) yang disimpan di basis data.
- **Proteksi PIN Opsional:** Jika mahasiswa mengaktifkan PIN 4–6 digit, server membatasi percobaan salah maksimal 5 kali per 15 menit sebelum mengunci sementara akses token tersebut.
- **Audit Trail:** Setiap aksi konfirmasi mencatat `decision`, `advisor_note`, dan `decided_at` tanpa mengizinkan mahasiswa menyunting catatan keputusan dosen secara manual.

---

## 7. Kebutuhan Non-Fungsional & Metrik Keberhasilan (KPI)

### 7.1 Kebutuhan Non-Fungsional
1. **Usability & HCI (Kritis untuk Dosen):**
   - Halaman Magic Link harus dapat dimuat pada perangkat seluler 4G dalam **≤ 2 detik** dan dapat dipahami serta diselesaikan dosen dalam **< 60 detik** tanpa instruksi tambahan.
   - Ukuran target tombol aksi (*touch target*) minimal `44×44 px` untuk kenyamanan penggunaan di ponsel.
2. **Performa Pencarian Jurnal:**
   - Waktu respons pencarian DOI pada kondisi *cache hit* **< 200 ms**, dan pada *cache miss* bergantung Crossref dengan batas timeout backend **5 detik**.
3. **Reliabilitas & Integritas Data:**
   - Data catatan bimbingan dan revisi tersimpan persisten dengan backup harian otomatis; perubahan status item revisi tidak kehilangan histori catatan sebelumnya.
4. **Keamanan & Privasi:**
   - Seluruh trafik menggunakan HTTPS/TLS; data proyek skripsi mahasiswa bersifat privat dan hanya fragmen sesi yang dipilih yang terekspos ke tautan review dosen yang aktif.

### 7.2 Metrik Keberhasilan Produk (KPI)

| Kategori | Metrik | Target Fase 1 (3 Bulan Awal) |
| :--- | :--- | :--- |
| **Efisiensi HCI Dosen** | Persentase tautan Magic Link yang mendapatkan respon (*ACC / Minta Perbaikan*) | ≥ 65% dari tautan yang dikirimkan |
| **Efisiensi HCI Dosen** | Median waktu dari dosen membuka tautan hingga submit keputusan | ≤ 60 detik |
| **Produktivitas Revisi** | Rata-rata tingkat penyelesaian item revisi per sesi bimbingan | ≥ 80% selesai sebelum sesi berikutnya |
| **Adopsi Fitur DOI Crossref** | Proporsi proyek TA aktif yang menautkan minimal 3 referensi DOI Crossref ke revisi/bab | ≥ 70% proyek TA aktif |
| **Keandalan Teknis** | *Cache hit ratio* untuk lookup DOI berulang & tingkat sukses ekspor PDF | Cache hit ≥ 50%; Ekspor PDF sukses ≥ 99% |

---

## 8. Risiko, Asumsi & Mitigasi

| Jenis | Deskripsi Risiko / Asumsi | Dampak | Strategi Mitigasi |
| :--- | :--- | :---: | :--- |
| **Asumsi Administratif** | Kampus mewajibkan tanda tangan fisik (basah) pada Kartu Kendali Bimbingan sebagai syarat seminar/sidang. | Rendah (Terkendali) | Status ACC di aplikasi diposisikan sebagai **konfirmasi progres internal**; PDF hasil ekspor tetap menyediakan **kolom tanda tangan fisik** untuk disahkan langsung oleh dosen. |
| **Risiko Keamanan Tautan** | Magic Link yang dikirim lewat chat diteruskan atau dibuka oleh pihak selain dosen pembimbing. | Sedang | Token acak 256-bit berbatas masa berlaku, opsi PIN 4–6 digit, tombol cabut tautan (*revoke*) oleh mahasiswa, dan penguncian otomatis setelah keputusan final dikirim. |
| **Risiko Dependensi Eksternal** | Crossref API mengalami perlambatan, *rate limit*, atau jurnal lokal tertentu belum mendaftarkan DOI ke Crossref. | Sedang | Selalu gunakan Polite Pool (`mailto` + `User-Agent`), aktifkan cache metadata persisten di backend, dan sediakan formulir input metadata referensi manual sebagai *fallback*. |
| **Risiko Adopsi Mahasiswa** | Mahasiswa malas memecah catatan panjang menjadi item revisi terstruktur setelah bimbingan. | Sedang | Desain form input cepat (*quick-add*) satu baris per poin revisi serta ekspor PDF otomatis yang langsung menyusun catatan tersebut menjadi Kartu Kendali Bimbingan agar terasa manfaat instan. |
