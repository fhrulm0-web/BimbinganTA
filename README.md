# BimbinganTA

Ruang kerja (*workspace*) terpusat untuk mahasiswa tingkat akhir (Skripsi / Tugas Akhir) dalam mencatat sesi bimbingan, melacak item revisi per bab, mencari & menautkan jurnal ilmiah via **Crossref DOI**, mengonfirmasi progres bimbingan dosen melalui **Magic Link** tanpa login, dan mengekspor **Kartu Kendali Bimbingan PDF** dengan kolom tanda tangan fisik (basah).

Lihat dokumen kebutuhan lengkap di [`docs/PRD-BimbinganTA.md`](docs/PRD-BimbinganTA.md).

---

## Arsitektur Multi-Modul (100% Kotlin)

| Modul | Peran | Teknologi |
| :--- | :--- | :--- |
| `:shared` | Library Kotlin JVM bersama (DTO API `@Serializable`, enum PRD, `DoiNormalizer`, `CitationFormatter` APA 7th & IEEE) | Kotlin, `kotlinx.serialization` |
| `:server` | Backend API + halaman review dosen mobile-first `/review/{token}` + ekspor PDF + SQLite & cache Crossref | Kotlin, Ktor Netty, Ktor HTML DSL, SQLite JDBC, OpenPDF |
| `:android` | Aplikasi Android Native untuk mahasiswa (semua 6 modul MVP) | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Ktor Client |

---

## Prasyarat Lingkungan

Pastikan environment variable berikut diset saat menjalankan Gradle dari terminal:

```bash
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME=/home/fahrulm/Android/Sdk
export PATH="$JAVA_HOME/bin:$PATH"
```

File `local.properties` di root repo sudah berisi `sdk.dir=/home/fahrulm/Android/Sdk`.

---

## Perintah Build, Test & Run

### 1. Menjalankan Unit Test Modul `:shared`
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :shared:test
```

### 2. Menjalankan Backend Ktor Server (`:server`)
Default berjalan di port `8080` (dapat diubah via env `PORT`):
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :server:run
```

Menjalankan unit & integration test server:
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :server:test
```

Halaman review dosen (mobile-first, tanpa login) tersedia di:
`http://localhost:8080/review/{token}`

### 3. Build & Test Aplikasi Android (`:android`)
Unit test JVM:
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:testDebugUnitTest
```

Build APK Debug (default terhubung ke `http://10.0.2.2:8080` untuk Android Emulator):
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:assembleDebug
```
Output APK berada di `android/build/outputs/apk/debug/android-debug.apk`.

### 4. Linter & Code Style (`ktlint` + Android Lint)
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintCheck :android:lintDebug
```
Untuk auto-format kode Kotlin:
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintFormat
```

### 5. Verifikasi Menyeluruh (Semua Modul)
```bash
JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintCheck :android:lintDebug :shared:test :server:test :android:testDebugUnitTest :android:assembleDebug
```
