# BimbinganTA

Aplikasi Android Native **100% Standalone & Offline-First (Zero Server)** untuk mahasiswa tingkat akhir (Skripsi / Tugas Akhir) dalam mencatat sesi bimbingan, melacak item revisi per bab, mencari & menautkan jurnal ilmiah langsung via **Crossref DOI** (dengan cache SQLite lokal 30 hari), membagikan ringkasan progres ke dosen lewat **WhatsApp / Share**, mencatat keputusan dosen (**ACC / Perlu Perbaikan**), serta mengekspor **Kartu Kendali Bimbingan PDF A4** lengkap dengan kolom tanda tangan fisik (basah).

Lihat dokumen kebutuhan lengkap di [`docs/PRD-BimbinganTA.md`](docs/PRD-BimbinganTA.md).

---

## Arsitektur Multi-Modul (100% Kotlin, Tanpa Backend Server)

| Modul | Peran | Teknologi |
| :--- | :--- | :--- |
| `:shared` | Library Kotlin JVM bersama (model data `@Serializable`, enum PRD, `DoiNormalizer`, `CitationFormatter` APA 7th & IEEE) | Kotlin, `kotlinx.serialization` |
| `:android` | Aplikasi Android Native Offline-First (seluruh 6 modul MVP, SQLite lokal `bimbinganta.db`, direct Crossref REST API v1, Share WhatsApp, dan generator PDF A4 `PdfDocument` + `FileProvider`) | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Android `SQLiteOpenHelper`, Ktor Client (OkHttp), Android `PdfDocument` |

**Keunggulan Arsitektur Offline-First:**
- **Zero Server Setup:** Tidak perlu menjalankan backend, database server, atau akun login online—cukup buka proyek di Android Studio lalu klik **Run**.
- **Persistensi Lokal:** Seluruh data mahasiswa, proyek TA, pembimbing, sesi bimbingan, revisi, pustaka referensi, dan cache Crossref 30 hari tersimpan di SQLite lokal perangkat (`bimbinganta.db`).
- **Pencarian DOI Langsung ke Crossref:** Memanggil `https://api.crossref.org/v1/works` langsung dari aplikasi menggunakan header Polite Pool (`mailto=tech@bimbinganta.app` & `User-Agent: BimbinganTA/1.0`) dengan fallback input manual saat offline.
- **Konfirmasi Dosen Praktis:** Bagikan ringkasan sesi & revisi terstruktur via WhatsApp (`Intent.ACTION_SEND`) atau salin teks sopan, lalu catat keputusan dosen (`Diterima (ACC)` / `Perlu Perbaikan` + catatan dosen) langsung di aplikasi.
- **Ekspor PDF Lokal:** Menghasilkan PDF A4 Kartu Kendali Bimbingan secara langsung di perangkat menggunakan `android.graphics.pdf.PdfDocument` dan membagikannya lewat `FileProvider`.

---

## Cara Menjalankan (Paling Mudah — Android Studio)

1. Buka folder proyek `BimbinganTA` di **Android Studio**.
2. Tunggu Gradle sync selesai (Android Studio otomatis memakai JBR & Android SDK lokal).
3. Pilih emulator Android atau hubungkan perangkat Android via USB Debugging.
4. Klik tombol **Run ▶** pada konfigurasi `:android` — aplikasi langsung berjalan tanpa setup server apa pun.

---

## Cara Build, Install & Test via Terminal (CLI)

### Prasyarat Lingkungan
Pastikan environment variable berikut diset saat menjalankan Gradle dari terminal:

```bash
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME=/home/fahrulm/Android/Sdk
export PATH="$JAVA_HOME/bin:$PATH"
```

File `local.properties` di root repo sudah berisi `sdk.dir=/home/fahrulm/Android/Sdk`.

### 1. Build APK Debug & Install via `adb`
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:assembleDebug
```
Output APK berada di `android/build/outputs/apk/debug/android-debug.apk`.

Install langsung ke emulator atau perangkat Android yang terhubung:
```bash
adb install -r android/build/outputs/apk/debug/android-debug.apk
```

### 2. Menjalankan Unit Test (`:shared` & `:android`)
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :shared:test :android:testDebugUnitTest
```

### 3. Linter & Code Style (`ktlint` + Android Lint)
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintCheck :android:lintDebug
```
Untuk auto-format kode Kotlin:
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintFormat
```

### 4. Verifikasi Menyeluruh (Lint + Test + APK)
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintCheck :android:lintDebug :shared:test :android:testDebugUnitTest :android:assembleDebug
```
