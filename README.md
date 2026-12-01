# BimbinganTA

Aplikasi Android Native **100% Standalone & Offline-First (Zero Server)** untuk membantu mahasiswa tingkat akhir (Skripsi / Tugas Akhir) mencatat sesi bimbingan, melacak item revisi per bab, mencari & menautkan jurnal ilmiah langsung via **Crossref DOI** (dengan cache SQLite lokal 30 hari), membagikan ringkasan progres ke dosen lewat **WhatsApp / Share**, mencatat keputusan dosen (**ACC / Perlu Perbaikan**), serta mengekspor **Kartu Kendali Bimbingan PDF A4** lengkap dengan kolom tanda tangan fisik (basah).

- Dokumen kebutuhan produk: [`docs/PRD-BimbinganTA.md`](docs/PRD-BimbinganTA.md)
- Kontrak sistem desain & UI/UX: [`design.md`](design.md)

---

## Fitur Utama

1. **Profil Mahasiswa Lokal & Data Demo (`AuthScreen`)**
   - Manajemen profil mahasiswa secara lokal tanpa registrasi/login server (tersimpan di SQLite dan preferensi aktif via `DataStore Preferences`).
   - Tersedia fitur **Coba Data Demo** (`DemoDataSeeder`) untuk langsung menjelajahi contoh proyek TA, sesi bimbingan, revisi, dan referensi jurnal.
2. **Setup Proyek TA & Dosen Pembimbing (`ProjectSetupScreen`)**
   - Pengaturan judul Tugas Akhir serta daftar dosen pembimbing (Pembimbing 1 / 2 beserta NIP/NIDN).
3. **Beranda & Ringkasan Progres (`DashboardScreen`)**
   - Ringkasan status TA, progres per bab, statistik sesi bimbingan, dan item revisi aktif.
4. **Catatan Sesi Bimbingan & Konfirmasi Dosen (`SessionsScreen`, `SessionDetailScreen`, `AdvisorConfirmationSheet`)**
   - Pencatatan sesi bimbingan (luring/daring, bab, topik, catatan).
   - Bagikan ringkasan sesi & revisi terstruktur ke WhatsApp (`Intent.ACTION_SEND`) atau salin teks sopan, lalu catat keputusan dosen (`Diterima (ACC)` / `Perlu Perbaikan` beserta catatan dosen).
5. **Pelacakan Item Revisi (`RevisionsScreen`)**
   - Daftar item revisi per bab dengan filter status (`Draf`, `Menunggu`, `Sedang Dikerjakan`, `Selesai`, dll.), prioritas (`Rendah`, `Sedang`, `Tinggi`), serta tautan ke referensi jurnal pendukung.
6. **Pustaka Jurnal & Sitasi Otomatis (`JournalsScreen`, `ReferencePickerDialog`)**
   - Pencarian metadata jurnal langsung ke **Crossref REST API v1** (`https://api.crossref.org/v1/works`) dengan normalisasi DOI (`DoiNormalizer`), cache SQLite lokal 30 hari, serta fallback input manual saat offline.
   - Format sitasi otomatis standar **APA 7th** & **IEEE** (`CitationFormatter`).
7. **Ekspor Kartu Kendali PDF A4 (`ExportPdfScreen`)**
   - Pembuatan dokumen PDF A4 Kartu Kendali Bimbingan langsung di perangkat menggunakan `android.graphics.pdf.PdfDocument` (`LocalPdfGenerator`) dan dibagikan lewat `FileProvider`.

---

## Desain & Arsitektur

### Sistem Desain (*Scholarly Editorial*)
Antarmuka dirancang tenang, terstruktur, dan berorientasi kertas (*paper-first*) sesuai kontrak di [`design.md`](design.md), serta otomatis mengikuti tema sistem (`isSystemInDarkTheme()`) untuk **Light Mode (*Scholarly Paper*)** dan **Dark Mode (*Night Study*)** dengan *edge-to-edge system bar* dinamis.

### Arsitektur Multi-Modul (100% Kotlin, Tanpa Backend Server)

| Modul | Peran | Komponen & Teknologi Utama |
| :--- | :--- | :--- |
| `:shared` | Library Kotlin JVM bersama | Model data `@Serializable` (`StudentDto`, `ProjectDtos`, `SessionDtos`, `JournalDtos`, `ApprovalLogDto`, `Enums`), `DoiNormalizer`, `CitationFormatter` (APA 7th & IEEE), `kotlinx.serialization` |
| `:android` | Aplikasi Android Native Offline-First | Jetpack Compose (Material 3), Navigation Compose, `LocalBimbinganStore` (SQLite `bimbinganta.db`), `BimbinganRepository`, `SessionPreferences` (`DataStore`), `CrossrefDirectClient` (Ktor + OkHttp), `LocalPdfGenerator` (`PdfDocument` + `FileProvider`) |

### Spesifikasi Teknis
- **Bahasa & Build:** Kotlin `2.4.21`, Android Gradle Plugin `9.5.3`
- **Android SDK:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`, Java `17`
- **UI & Navigasi:** Jetpack Compose BOM `2026.02.01`, Material 3, Navigation Compose `2.10.2`
- **Networking & Storage:** Ktor Client `3.6.2` (OkHttp), Android `SQLiteOpenHelper`, DataStore Preferences `1.3.0`
- **Linter:** `ktlint` Gradle Plugin `14.2.0`

---

## Cara Menjalankan (Android Studio)

1. Buka folder proyek `BimbinganTA` di **Android Studio**.
2. Tunggu Gradle sync selesai.
3. Pilih emulator Android (API 26+) atau hubungkan perangkat Android via USB Debugging.
4. Klik **Run ▶** pada konfigurasi `:android` — aplikasi langsung berjalan tanpa perlu menjalankan server backend.

---

## Cara Build, Install & Test via Terminal (CLI)

### Prasyarat Lingkungan
Sesuaikan `JAVA_HOME` dan `ANDROID_HOME` dengan lokasi JDK 17+ / Android Studio JBR dan Android SDK di mesin Anda (file `local.properties` di root repo mendefinisikan `sdk.dir`):

```bash
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME=/home/fahrulm/Android/Sdk
export PATH="$JAVA_HOME/bin:$PATH"
```

### 1. Build APK Debug & Install via `adb`
```bash
./gradlew :android:assembleDebug
```
Output APK berada di `android/build/outputs/apk/debug/android-debug.apk`.

Install langsung ke emulator atau perangkat Android yang terhubung:
```bash
adb install -r android/build/outputs/apk/debug/android-debug.apk
```

### 2. Menjalankan Unit Test (`:shared` & `:android`)
```bash
./gradlew :shared:test :android:testDebugUnitTest
```

### 3. Linter & Code Style (`ktlint` + Android Lint)
```bash
./gradlew ktlintCheck :android:lintDebug
```
Untuk auto-format kode Kotlin:
```bash
./gradlew ktlintFormat
```

### 4. Verifikasi Menyeluruh (Lint + Test + APK)
```bash
./gradlew ktlintCheck :android:lintDebug :shared:test :android:testDebugUnitTest :android:assembleDebug
```
