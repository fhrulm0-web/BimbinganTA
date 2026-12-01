# BimbinganTA Frontend UI Redesign & Stitch Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Merombak total antarmuka pengguna `BimbinganTA` (`:android`) dengan gaya *Scholarly Editorial* melalui dua fase terstruktur: mendesain Design System dan seluruh halaman/overlay di Stitch (`projects/8249188797877014936`) untuk direview pengguna, lalu merombak kode Jetpack Compose layer per layer (`Theme/Tokens` → `Components/Badges` → `Navigation Shell` → `8 Screens + 2 Overlays`) dengan dukungan Light/Dark otomatis mengikuti sistem.

**Architecture:** Fase 1 mengunci bahasa visual *Scholarly Paper* (`#FAF9F6`) + *Oxford Navy* (`#1E2B58`) + *Forest Emerald* (`#047857`) di Stitch (`Newsreader` + `Plus Jakarta Sans`) untuk seluruh 8 layar dan 2 overlay, kemudian berhenti di gerbang review pengguna. Setelah disetujui, Fase 2 memecah tema Compose menjadi modul token (`Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`, `Theme.kt`), memperbarui `MainActivity.kt` & `themes.xml` untuk *Night Study* (`isSystemInDarkTheme()`), menstandarkan komponen bersama tanpa warna hardcoded, memperbarui `BimbinganNavHost.kt`, dan merombak seluruh 8 screen + 2 overlay sambil mempertahankan 100% signature ViewModel/callback.

**Tech Stack:** Kotlin `2.4.21`, Jetpack Compose BOM `2026.02.01`, Material 3, Navigation Compose `2.10.2`, `material-icons-extended`, Stitch MCP (`8249188797877014936`), Gradle (`ktlintCheck`, `:android:lintDebug`, `:shared:test`, `:android:testDebugUnitTest`, `:android:assembleDebug`).

**Spec:** [2026-11-30-frontend-ui-redesign-design.md](file:///home/fahrulm/Videos/client-project/BimbinganTA/docs/superpowers/specs/2026-11-30-frontend-ui-redesign-design.md)

## Global Constraints

- **Offline-First Typography**: Tidak boleh memuat font dari jaringan saat runtime; Android menggunakan `FontFamily.Serif` (display/headline) + `FontFamily.SansSerif` (`tnum` untuk metrik/tanggal/NIM).
- **Mandatory Stitch Review Gate**: Dilarang mengubah kode Kotlin/XML sebelum desain Stitch (Fase 1) direview dan disetujui oleh pengguna.
- **Zero Self-Explanatory Clutter**: Hapus seluruh teks penjelas (*self-explanatory copy*), paragraf instruksi di bawah judul/form, kotak info SQLite di onboarding, tip/kiat dekoratif, subtitle `SectionHeader` yang redundan, dan banner penjelas yang tidak esensial baik di Stitch maupun saat implementasi Compose Fase 2.
- **Zero Business Logic / Contract Drift**: Tidak mengubah `:shared`, skema SQLite, repository, Ktor client, PDF generator, ViewModel, maupun rute `BimbinganRoutes`.
- **Dark Mode Otomatis**: `BimbinganTaTheme` wajib mendukung `isSystemInDarkTheme()` (*Night Study*), termasuk sinkronisasi `SystemBarStyle.auto` di `MainActivity.kt` dan pembaruan `themes.xml`.
- **Accessibility & Contrast**: Kontras teks ≥ 4.5:1 di Light & Dark mode, target sentuh kontrol interaktif ≥ `48.dp`, tidak ada warna hardcoded di luar token tema di komponen/layar.
- **Verification Environment**: Seluruh perintah Gradle dijalankan dengan `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk`.

## Review Focus

1. **WCAG AA Contrast < 4.5:1 di Light (`Scholarly Paper`) atau Dark (`Night Study`)**: Diverifikasi oleh unit test kontras otomatis di Task 5 (`ThemeTokensTest.kt`) untuk seluruh pasangan `onPrimary`, `onSurface`, `onSurfaceVariant`, container badge, dan semantic colors.
2. **Teks Panjang Meluap (Judul TA, Nama Pembimbing, Bab Kustom, DOI)**: Diverifikasi di setiap screen Layer 4 (Tasks 8–10) dengan `maxLines` + `TextOverflow.Ellipsis`, `FlowRow`, dan `softWrap = false` pada `StatusPill`.
3. **Empty State & Filter Kosong**: Diverifikasi pada `DashboardScreen`, `SessionsScreen`, `RevisionsScreen`, `JournalsScreen`, `ExportPdfScreen`, dan `ReferencePickerDialog` agar selalu menampilkan `EmptyStateCard` dengan tombol recovery/reset yang fungsional.
4. **Hardcoded Light-Only Colors Bocor ke Dark Mode**: Diverifikasi via audit grep terhadap `Academic*` / `Color(0x` di `ui/components/` dan `ui/screens/` pada Task 6–10 & Task 11.
5. **Regresi Signature Composable / Navigasi / Lint**: Diverifikasi di setiap task Compose dengan `./gradlew :android:compileDebugKotlin ktlintCheck` dan di akhir dengan suite verifikasi lengkap Task 11.

---

## File Structure Map

- **Stitch Artifacts (Fase 1)**:
  - `docs/stitch-exports/` — Screenshot PNG & HTML referensi hasil `download_file` untuk review pengguna (opsional/referensi lokal; pastikan tidak mengganggu build Gradle).
- **Layer 1 (`ui/theme/`, `MainActivity.kt`, `res/values*/themes.xml`)**:
  - Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Color.kt`
  - Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Type.kt`
  - Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Shape.kt`
  - Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Spacing.kt`
  - Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Theme.kt`
  - Modify: `android/src/main/kotlin/com/bimbinganta/android/MainActivity.kt`
  - Modify: `android/src/main/res/values/themes.xml`
  - Create: `android/src/main/res/values-night/themes.xml`
  - Test: `android/src/test/kotlin/com/bimbinganta/android/ThemeTokensTest.kt`
- **Layer 2 (`ui/components/`)**:
  - Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/components/CommonComponents.kt`
  - Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/components/StatusBadges.kt`
- **Layer 3 (`ui/navigation/`)**:
  - Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/navigation/BimbinganNavHost.kt`
- **Layer 4 (`ui/screens/`)**:
  - Modify: `AuthScreen.kt`, `ProjectSetupScreen.kt` (Task 8)
  - Modify: `DashboardScreen.kt`, `SessionsScreen.kt`, `SessionDetailScreen.kt`, `AdvisorConfirmationSheet.kt` (Task 9)
  - Modify: `RevisionsScreen.kt`, `JournalsScreen.kt`, `ExportPdfScreen.kt`, `ReferencePickerDialog.kt` (Task 10)

---

## FASE 1 — Stitch Design System & Page-by-Page Design

### Task 1: Buat & Terapkan Stitch Design System (`Scholarly Editorial`)

**Files:**
- Stitch Project: `projects/8249188797877014936`

**Interfaces:**
- Produces: `designSystemAssetName` (format `assets/<id>`) untuk dipakai semua pemanggilan `generate_screen_from_text` di Task 2 & Task 3.

- [ ] **Step 1: Buat Design System di Stitch via `create_design_system`**

Panggil MCP `stitch:create_design_system` dengan `projectId = "8249188797877014936"`, `displayName = "BimbinganTA Scholarly Editorial"`, dan `theme`:
- `colorMode = "LIGHT"`, `colorVariant = "FIDELITY"`
- `customColor = "#1E2B58"`, `overridePrimaryColor = "#1E2B58"`, `overrideSecondaryColor = "#475569"`, `overrideTertiaryColor = "#047857"`, `overrideNeutralColor = "#FAF9F6"`
- `headlineFont = "NEWSREADER"`, `bodyFont = "PLUS_JAKARTA_SANS"`, `labelFont = "PLUS_JAKARTA_SANS"`
- `roundness = "ROUND_TWELVE"`
- `designMd`: Instruksi bahasa desain *Scholarly Paper* (latar `#FAF9F6`, kartu `#FFFFFF` + hairline `#E6E1D6`, blok tonal `#F2EFE9`, hero `#1E2B58`, aksen status Amber `#B45309` / Emerald `#047857` / Crimson `#BE123C`, bahasa antarmuka Bahasa Indonesia akademik).

- [ ] **Step 2: Terapkan Design System ke project via `update_design_system`**

Segera panggil `stitch:update_design_system` menggunakan `name` asset yang dikembalikan Step 1 dan `projectId = "8249188797877014936"` (sesuai instruksi wajib di schema `create_design_system`).

- [ ] **Step 3: Verifikasi dengan `list_design_systems`**

Pastikan `BimbinganTA Scholarly Editorial` terdaftar pada `projects/8249188797877014936` dan catat resource name `assets/<id>`.

---

### Task 2: Generate Layar Stitch S1–S4 (Onboarding, Setup, Dashboard, Sesi)

**Files:**
- Stitch Project: `projects/8249188797877014936`

**Interfaces:**
- Consumes: `assets/<id>` dari Task 1.
- Produces: 4 Stitch screen IDs (`S1`–`S4`).

- [ ] **Step 1: Generate S1 (`Auth & Profile Picker`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt Bahasa Indonesia berisi: header monogram akademik + judul serif "BimbinganTA" + pill "Offline-First", daftar "Lanjutkan Profil Tersimpan" dengan avatar inisial bulat, kartu form "Buat Profil Mahasiswa Baru" (Nama Lengkap, NIM, Program Studi, Email), tombol utama "Mulai Ruang Kerja TA", tombol sekunder "Isi Data Contoh (Demo)", dan footer tonal SQLite offline.

- [ ] **Step 2: Generate S2 (`Project Setup & Advisors`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt berisi: TopAppBar "Profil Proyek TA & Pembimbing", kartu tonal identitas mahasiswa, kartu formulir "Detail Tugas Akhir / Skripsi" (judul, tahun akademik, chip bab Bab 1–5 + tambah bab kustom, tombol simpan), dan kartu "Dosen Pembimbing 1 & 2" dengan badge peran, NIP/NIDN, aksi edit/hapus, serta tombol tambah pembimbing.

- [ ] **Step 3: Generate S3 (`Dashboard Beranda`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt berisi: TopAppBar "Beranda" + subjudul mahasiswa, Hero Card Oxford Navy (`#1E2B58`) dengan tahun akademik, judul TA serif, chip Pembimbing 1 & 2; sepasang CTA ("Catat Sesi" & "Kartu PDF"); kartu progres keseluruhan berpersentase besar tabular + 3 bento metric tiles (`Sesi Bimbingan`, `Prioritas Tinggi`, `Pustaka Jurnal`); kartu "Progres per Bab"; seksi "Revisi Prioritas Tinggi" & "Sesi Bimbingan Terbaru"; bottom navigation 5 tab (`Beranda`, `Bimbingan`, `Revisi`, `Jurnal`, `Kartu PDF`).

- [ ] **Step 4: Generate S4 (`Sesi Bimbingan`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt berisi: TopAppBar "Sesi Bimbingan", panel filter chip horizontal (Pembimbing, Status Konfirmasi, Bab), daftar kartu sesi bergaya timeline (tanggal, badge status ACC/Menunggu/Perbaikan/Draf, tag bab & metode Tatap Muka/Online, pembimbing, ringkasan 2 baris, footer progres revisi), `ExtendedFloatingActionButton` "Catat Sesi", dan bottom navigation 5 tab.

- [ ] **Step 5: Verifikasi S1–S4 via `list_screens`**

Pastikan seluruh 4 layar berhasil dibuat (jika ada timeout, lakukan polling `get_screen` sesuai instruksi tool Stitch tanpa retry duplikat).

---

### Task 3: Generate Layar Stitch S5–S8 & Overlay (Detail Sesi, Revisi, Jurnal, Export PDF)

**Files:**
- Stitch Project: `projects/8249188797877014936`

**Interfaces:**
- Consumes: `assets/<id>` dari Task 1.
- Produces: Stitch screen IDs (`S5`, `S5b` sheet, `S6`, `S7`, `S8`, `S8b` dialog).

- [ ] **Step 1: Generate S5 (`Detail Sesi`) & S5b (`Advisor Confirmation Sheet`) via `generate_screen_from_text`**

- S5 (`MOBILE`): TopAppBar "Detail Sesi Bimbingan" + edit/hapus, kartu ringkasan sesi, blok keputusan dosen dengan catatan & CTA utama "Bagikan & Konfirmasi Dosen", dan daftar item revisi sesi dengan tombol "+ Tambah Revisi" + chip referensi jurnal tertaut.
- S5b (`MOBILE`): Tampilan *ModalBottomSheet* "Bagikan & Konfirmasi Dosen" berisi status badge, DisclaimerBanner, Blok 1 ("Kirim Ringkasan Progres" + box quote WA + "Salin Pesan" & "Kirim WhatsApp"), dan Blok 2 ("Catat Keputusan Dosen" + input catatan + 3 tombol keputusan: ACC Emerald, Perlu Perbaikan Rose, Menunggu Amber).

- [ ] **Step 2: Generate S6 (`Tracker Revisi`) & Overlay `ReferencePickerDialog` via `generate_screen_from_text`**

- S6 (`MOBILE`): TopAppBar "Tracker Revisi (12)", filter Bab / Prioritas / Status, kartu revisi dengan badge prioritas + status + bab, deskripsi revisi, link sesi asal, catatan progres mahasiswa, chip jurnal tertaut, tombol aksi cepat, dan bottom navigation 5 tab.
- S6b (`MOBILE`): Dialog "Tautkan Referensi Jurnal" berisi kotak pencarian Pustaka TA, daftar kartu jurnal checkable dengan indikator centang Emerald & DOI, serta tautan "+ Cari Jurnal Baru di Crossref".

- [ ] **Step 3: Generate S7 (`Jurnal Crossref & Pustaka`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt berisi: TopAppBar "Jurnal DOI Crossref & Pustaka" + "+ Manual", 3 tab (`Cari DOI`, `Kata Kunci`, `Pustaka (N)`), kartu pencarian DOI dengan pratinjau DOI ternormalisasi, kartu hasil Crossref (`SourceBadge`, judul, penulis/tahun, jurnal, DOI, tombol "Simpan ke Pustaka" / "Tersimpan" & "Buka DOI"), serta contoh kartu Pustaka dengan tombol salin sitasi "APA 7th" & "IEEE".

- [ ] **Step 4: Generate S8 (`Kartu Kendali PDF`) via `generate_screen_from_text`**

`deviceType = "MOBILE"`, `designSystem = "assets/<id>"`, prompt berisi: TopAppBar "Kartu Kendali Bimbingan PDF", DisclaimerBanner kuning lembut soal TTD basah, kartu "Pengaturan Cetak Kartu Kendali" (chip pilih pembimbing, input Dari/Sampai Tanggal, tombol "Ekspor & Bagikan" & "Buka PDF"), kartu tonal "PRATINJAU KOP KARTU KENDALI" bergaya kertas surat resmi, dan daftar pratinjau baris sesi bernomor `#1`, `#2` dengan status badge.

- [ ] **Step 5: Verifikasi semua layar via `list_screens`**

Pastikan semua layar S1–S8 + overlay tersedia lengkap di project Stitch `8249188797877014936`.

---

### Task 4: Unduh Referensi Visual Stitch & Gerbang Review Pengguna

**Files:**
- Artifact / Scratch: `<appDataDir>/brain/<conversation-id>/stitch-review/` (atau `docs/stitch-exports/` jika pengguna ingin disimpan di repo; gunakan direktori artifact agar tidak mengotori repo sebelum persetujuan)

- [ ] **Step 1: Ambil detail & unduh screenshot setiap layar via `get_screen` + `download_file`**

Untuk setiap screen dari `list_screens`, panggil `download_file` pada `screenshot.name` dan simpan gambar PNG ke direktori artifact percakapan agar dapat langsung ditampilkan ke pengguna.

- [ ] **Step 2: Buat ringkasan visual & BERHENTI untuk persetujuan pengguna (MANDATORY GATE)**

Sajikan seluruh hasil screenshot Stitch halaman per halaman (S1–S8 + overlay) dalam carousel/artifact ke pengguna. **JANGAN sentuh file `.kt` atau `.xml` apa pun** sebelum pengguna memberi konfirmasi/revisi atas desain Stitch. Jika pengguna meminta perubahan pada layar tertentu di Stitch, gunakan `edit_screens` lalu konfirmasi ulang.

---

## FASE 2 — Perombakan Compose Layer-by-Layer (Dimulai Setelah Review Stitch Disetujui)

### Task 5 (Layer 1): Design Tokens, Theme, `MainActivity`, & `themes.xml`

**Files:**
- Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Color.kt`
- Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Type.kt`
- Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Shape.kt`
- Create: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Spacing.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/theme/Theme.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/MainActivity.kt`
- Modify: `android/src/main/res/values/themes.xml`
- Create: `android/src/main/res/values-night/themes.xml`
- Test: `android/src/test/kotlin/com/bimbinganta/android/ThemeTokensTest.kt`

**Interfaces:**
- Produces:
  - `BimbinganColorTokens` (light & dark schemes + semantic `BimbinganSemanticColors`: `warning`, `warningContainer`, `onWarningContainer`, `info`, `infoContainer`, `onInfoContainer`, `success`, `successContainer`, `onSuccessContainer`, `tonalSurface`, `tonalSurfaceHigh`)
  - `BimbinganTypography` + `TextStyle.tabularNumbers()`
  - `BimbinganShapes` (`extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 18.dp`, `extraLarge = 24.dp`)
  - `BimbinganSpacing` (`xxs = 4.dp`, `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 20.dp`, `xl = 24.dp`, `xxl = 32.dp`)
  - `BimbinganThemeTokens.colors` & `BimbinganThemeTokens.spacing`
  - `BimbinganTaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`

- [ ] **Step 1: Tulis unit test gagal untuk invariant kontras WCAG AA & skala spacing (`ThemeTokensTest.kt`)**

```kotlin
package com.bimbinganta.android

import com.bimbinganta.android.ui.theme.BimbinganSpacing
import com.bimbinganta.android.ui.theme.DarkBimbinganColorScheme
import com.bimbinganta.android.ui.theme.DarkSemanticColors
import com.bimbinganta.android.ui.theme.LightBimbinganColorScheme
import com.bimbinganta.android.ui.theme.LightSemanticColors
import kotlin.test.Test
import kotlin.test.assertTrue

class ThemeTokensTest {
    @Test
    fun `light and dark schemes satisfy WCAG AA 4_5 contrast for text pairs`() {
        val pairs = listOf(
            LightBimbinganColorScheme.onBackground to LightBimbinganColorScheme.background,
            LightBimbinganColorScheme.onSurface to LightBimbinganColorScheme.surface,
            LightBimbinganColorScheme.onSurfaceVariant to LightBimbinganColorScheme.surface,
            LightBimbinganColorScheme.onPrimary to LightBimbinganColorScheme.primary,
            LightBimbinganColorScheme.onPrimaryContainer to LightBimbinganColorScheme.primaryContainer,
            LightSemanticColors.onWarningContainer to LightSemanticColors.warningContainer,
            LightSemanticColors.onSuccessContainer to LightSemanticColors.successContainer,
            LightSemanticColors.onInfoContainer to LightSemanticColors.infoContainer,
            DarkBimbinganColorScheme.onBackground to DarkBimbinganColorScheme.background,
            DarkBimbinganColorScheme.onSurface to DarkBimbinganColorScheme.surface,
            DarkBimbinganColorScheme.onSurfaceVariant to DarkBimbinganColorScheme.surface,
            DarkBimbinganColorScheme.onPrimary to DarkBimbinganColorScheme.primary,
            DarkBimbinganColorScheme.onPrimaryContainer to DarkBimbinganColorScheme.primaryContainer,
            DarkSemanticColors.onWarningContainer to DarkSemanticColors.warningContainer,
            DarkSemanticColors.onSuccessContainer to DarkSemanticColors.successContainer,
            DarkSemanticColors.onInfoContainer to DarkSemanticColors.infoContainer,
        )
        pairs.forEach { (fg, bg) ->
            assertTrue(contrastRatio(fg.value, bg.value) >= 4.5)
        }
    }

    @Test
    fun `spacing scale increases strictly`() {
        val s = BimbinganSpacing()
        assertTrue(s.xxs < s.xs && s.xs < s.sm && s.sm < s.md && s.md < s.lg && s.lg < s.xl && s.xl < s.xxl)
    }
}
```
(Sertakan helper `contrastRatio` berbasis luminance sRGB standar di file test).

- [ ] **Step 2: Jalankan test untuk memverifikasi gagal**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:testDebugUnitTest --tests "com.bimbinganta.android.ThemeTokensTest"`
Expected: FAIL (symbol `LightBimbinganColorScheme`, `DarkSemanticColors`, `BimbinganSpacing` belum ada).

- [ ] **Step 3: Implementasikan `Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`, dan `Theme.kt`**

Buat 4 file token sesuai nilai tepat di Spec § 5.B (`PaperCream = #FAF9F6`, `OxfordNavy = #1E2B58`, `ForestEmerald = #047857`, dst. + skema *Night Study*), perbarui `Theme.kt` dengan `BimbinganTaTheme(darkTheme: Boolean = isSystemInDarkTheme())` dan `BimbinganThemeTokens`, sambil tetap menyediakan alias kompatibilitas sementara jika diperlukan sebelum Layer 2/4 dirombak (atau hapus alias saat Layer 2–4 selesai).

- [ ] **Step 4: Perbarui `MainActivity.kt` dan `themes.xml` / `values-night/themes.xml`**

Di `MainActivity.kt`, tentukan `val darkTheme = isSystemInDarkTheme()` di `setContent` (atau gunakan `DisposableEffect(darkTheme)` + `enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme }, navigationBarStyle = ...)`). Perbarui `res/values/themes.xml` (`#1E2B58` / `#FAF9F6`) dan tambah `res/values-night/themes.xml` (`Theme.Material.NoActionBar`, `#0F1420`).

- [ ] **Step 5: Jalankan test & lint untuk memverifikasi Layer 1 lulus**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:testDebugUnitTest ktlintCheck`
Expected: PASS pada `ThemeTokensTest` dan seluruh unit test yang ada.

- [ ] **Step 6: Commit Layer 1**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/theme/ android/src/main/kotlin/com/bimbinganta/android/MainActivity.kt android/src/main/res/values/themes.xml android/src/main/res/values-night/themes.xml android/src/test/kotlin/com/bimbinganta/android/ThemeTokensTest.kt
git commit -m "refactor(ui-theme): introduce scholarly editorial design tokens and system dark theme"
```

---

### Task 6 (Layer 2): Shared Components & Status Badges

**Files:**
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/components/CommonComponents.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/components/StatusBadges.kt`

**Interfaces:**
- Consumes: `BimbinganThemeTokens`, `MaterialTheme`, `tabularNumbers()` dari Task 5.
- Produces (signature publik wajib dipertahankan + komponen baru):
  - Existing preserved: `SectionHeader(...)`, `StatMetricCard(...)`, `ChapterProgressRow(...)`, `DisclaimerBanner(...)`, `ErrorBanner(...)`, `EmptyStateCard(...)`, `LoadingView(...)`, `ConfirmDeleteDialog(...)`, `StatusPill(...)`, `ApprovalStatusBadge(...)`, `RevisionStatusBadge(...)`, `PriorityBadge(...)`, `MethodBadge(...)`, `SourceBadge(...)`, `ChapterTag(...)`
  - New: `BimbinganTopBar(...)`, `ScholarCard(...)`, `HeroEditorialCard(...)`, `TonalSectionCard(...)`, `FilterChipStrip(...)`

- [ ] **Step 1: Refactor `StatusBadges.kt` memakai `BimbinganThemeTokens.colors`**

Hilangkan seluruh import warna hardcoded `Academic*`; arahkan `ApprovalStatusBadge`, `RevisionStatusBadge`, `PriorityBadge`, `MethodBadge`, `SourceBadge`, dan `ChapterTag` ke `BimbinganThemeTokens.colors` & `MaterialTheme.colorScheme`. Pastikan `StatusPill` memakai `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis` agar tidak pernah pecah dua baris.

- [ ] **Step 2: Refactor `CommonComponents.kt` dan tambah komponen hierarki kartu & filter**

Implementasikan `BimbinganTopBar`, `ScholarCard`, `HeroEditorialCard`, `TonalSectionCard`, `FilterChipStrip`; tingkatkan `ChapterProgressRow` (animasi `animateFloatAsState` + `tabularNumbers()`), `StatMetricCard`, `EmptyStateCard`, `DisclaimerBanner`, `ErrorBanner`, dan `ConfirmDeleteDialog` dengan target sentuh ≥ `48.dp` dan warna berbasis `BimbinganThemeTokens`.

- [ ] **Step 3: Verifikasi kompilasi, lint, dan tidak ada warna hardcoded di `ui/components/`**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:compileDebugKotlin ktlintCheck`
Expected: PASS tanpa error kompilasi maupun ktlint.

- [ ] **Step 4: Commit Layer 2**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/components/
git commit -m "refactor(ui-components): overhaul shared cards, filter strips, and theme-aware status badges"
```

---

### Task 7 (Layer 3): Navigation & App Shell

**Files:**
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/navigation/BimbinganNavHost.kt`

**Interfaces:**
- Consumes: `BimbinganThemeTokens` (Task 5) dan komponen dari Task 6.
- Produces: `BimbinganRoutes` & `BimbinganAppRoot(...)` dengan signature identik.

- [ ] **Step 1: Perbarui `BottomNavTab` dengan pasangan ikon `Filled` (aktif) & `Outlined` (non-aktif)**

Perbarui daftar `BOTTOM_TABS` untuk menyimpan `selectedIcon` dan `unselectedIcon` bagi semua 5 tab (`Beranda`, `Bimbingan`, `Revisi`, `Jurnal`, `Kartu PDF`).

- [ ] **Step 2: Rombak `Scaffold` & `NavigationBar` serta transisi `NavHost` di `BimbinganNavHost.kt`**

Tambahkan `HorizontalDivider` tipis (`outlineVariant`) di atas `NavigationBar`, atur warna indikator `primaryContainer` / `onPrimaryContainer` dan container `MaterialTheme.colorScheme.surface`, set `containerColor = MaterialTheme.colorScheme.background` pada `Scaffold`, dan tambahkan `enterTransition`/`exitTransition` `fadeIn(tween(200))` / `fadeOut(tween(150))` pada `NavHost`.

- [ ] **Step 3: Verifikasi kompilasi & lint**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:compileDebugKotlin ktlintCheck`
Expected: PASS.

- [ ] **Step 4: Commit Layer 3**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/navigation/BimbinganNavHost.kt
git commit -m "refactor(ui-nav): refine bottom navigation shell and screen transitions"
```

---

### Task 8 (Layer 4a): Rombak `AuthScreen.kt` & `ProjectSetupScreen.kt`

**Files:**
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/AuthScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/ProjectSetupScreen.kt`

**Interfaces:**
- Consumes: Komponen Layer 1–2 (`BimbinganTopBar`, `ScholarCard`, `TonalSectionCard`, `BimbinganThemeTokens`) dan desain Stitch S1 & S2.
- Produces: Signature `AuthScreen(...)` dan `ProjectSetupScreen(...)` identik dengan pemanggilan di `BimbinganNavHost.kt`.

- [ ] **Step 1: Rombak `AuthScreen.kt` mengacu pada Stitch S1**

Terapkan header editorial dengan monogram emblem + judul serif + pill `"Offline-First"`, kartu profil tersimpan dengan avatar inisial bulat, `ScholarCard` formulir profil baru, tombol primer `50.dp`, dan `TonalSectionCard` jaminan offline di footer.

- [ ] **Step 2: Rombak `ProjectSetupScreen.kt` mengacu pada Stitch S2**

Terapkan `BimbinganTopBar`, `TonalSectionCard` identitas mahasiswa, `ScholarCard` detail skripsi & editor chip bab kustom, serta `ScholarCard` manajemen Pembimbing 1 & 2 (dengan target sentuh edit/hapus ≥ `48.dp` dan dialog form yang konsisten).

- [ ] **Step 3: Verifikasi kompilasi & lint**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:compileDebugKotlin ktlintCheck`
Expected: PASS.

- [ ] **Step 4: Commit Task 8**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/screens/AuthScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/ProjectSetupScreen.kt
git commit -m "feat(ui-screens): redesign AuthScreen and ProjectSetupScreen to match Stitch S1-S2"
```

---

### Task 9 (Layer 4b): Rombak `DashboardScreen.kt`, `SessionsScreen.kt`, `SessionDetailScreen.kt`, & `AdvisorConfirmationSheet.kt`

**Files:**
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/DashboardScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/SessionsScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/SessionDetailScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/AdvisorConfirmationSheet.kt`

**Interfaces:**
- Consumes: Komponen Layer 1–2 (`HeroEditorialCard`, `ScholarCard`, `TonalSectionCard`, `FilterChipStrip`, `StatMetricCard`, `ChapterProgressRow`, badges) dan desain Stitch S3, S4, S5, S5b.
- Produces: Signature publik keempat file tetap identik; zero hardcoded `Academic*` colors.

- [ ] **Step 1: Rombak `DashboardScreen.kt` mengacu pada Stitch S3**

Gunakan `BimbinganTopBar`, `HeroEditorialCard` proyek TA (judul *serif* + chip pembimbing), sepasang CTA `48.dp`, kartu progres keseluruhan dengan angka besar `tabularNumbers()` + bento 3 `StatMetricCard`, kartu progres per bab, serta daftar revisi mendesak & sesi terbaru berbasis `ScholarCard`.

- [ ] **Step 2: Rombak `SessionsScreen.kt` mengacu pada Stitch S4**

Gunakan `BimbinganTopBar`, `ExtendedFloatingActionButton` bertema `OxfordNavy`, `TonalSectionCard` + `FilterChipStrip` untuk filter Pembimbing/Status/Bab, serta timeline-style `ScholarCard` untuk tiap sesi beserta footer progres revisi (`tnum`).

- [ ] **Step 3: Rombak `SessionDetailScreen.kt` & `AdvisorConfirmationSheet.kt` mengacu pada Stitch S5 & S5b**

Di `SessionDetailScreen.kt`, rapikan kartu ringkasan sesi, blok keputusan dosen dengan `TonalSectionCard` & CTA utama konfirmasi, serta daftar item revisi interaktif; di `AdvisorConfirmationSheet.kt`, susun alur 2 langkah bernomor memakai `BimbinganThemeTokens.colors` (menggantikan seluruh `Academic*` hardcoded) dengan tombol keputusan `48.dp`+.

- [ ] **Step 4: Verifikasi kompilasi & lint**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:compileDebugKotlin ktlintCheck`
Expected: PASS.

- [ ] **Step 5: Commit Task 9**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/screens/DashboardScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/SessionsScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/SessionDetailScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/AdvisorConfirmationSheet.kt
git commit -m "feat(ui-screens): redesign dashboard, sessions, session detail, and advisor confirmation sheet"
```

---

### Task 10 (Layer 4c): Rombak `RevisionsScreen.kt`, `JournalsScreen.kt`, `ExportPdfScreen.kt`, & `ReferencePickerDialog.kt`

**Files:**
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/RevisionsScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/JournalsScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/ExportPdfScreen.kt`
- Modify: `android/src/main/kotlin/com/bimbinganta/android/ui/screens/ReferencePickerDialog.kt`

**Interfaces:**
- Consumes: Komponen Layer 1–2 (`BimbinganTopBar`, `ScholarCard`, `TonalSectionCard`, `FilterChipStrip`, badges) dan desain Stitch S6, S6b, S7, S8.
- Produces: Signature publik keempat file tetap identik; zero hardcoded `Academic*` colors.

- [ ] **Step 1: Rombak `RevisionsScreen.kt` & `ReferencePickerDialog.kt` mengacu pada Stitch S6 & S6b**

Terapkan `TonalSectionCard` + `FilterChipStrip` untuk filter Bab/Prioritas/Status, rapikan `RevisionItemCard` (badges rapi, info sesi klikable, callout catatan progres, chip jurnal tertaut, tombol aksi cepat `48.dp`+), dan perbarui `ReferencePickerDialog.kt` memakai token tema.

- [ ] **Step 2: Rombak `JournalsScreen.kt` mengacu pada Stitch S7**

Pertahankan 3 tab (`Cari DOI`, `Kata Kunci`, `Pustaka (N)`), rapikan kartu pencarian DOI/keyword dengan pratinjau DOI ternormalisasi, kartu hasil Crossref berbasis `ScholarCard`, dan kartu Pustaka dengan tombol salin APA 7th / IEEE bertarget sentuh nyaman.

- [ ] **Step 3: Rombak `ExportPdfScreen.kt` mengacu pada Stitch S8**

Terapkan `DisclaimerBanner`, `ScholarCard` pengaturan cetak (dengan `FilterChipStrip` pembimbing & input tanggal), `TonalSectionCard` pratinjau kop dokumen bergaya kertas surat resmi (judul TA *serif*), dan daftar pratinjau sesi bernomor `tabularNumbers()`.

- [ ] **Step 4: Verifikasi kompilasi & lint**

Run: `JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew :android:compileDebugKotlin ktlintCheck`
Expected: PASS.

- [ ] **Step 5: Commit Task 10**

```bash
git add android/src/main/kotlin/com/bimbinganta/android/ui/screens/RevisionsScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/JournalsScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/ExportPdfScreen.kt android/src/main/kotlin/com/bimbinganta/android/ui/screens/ReferencePickerDialog.kt
git commit -m "feat(ui-screens): redesign revisions, journals, export pdf, and reference picker"
```

---

### Task 11: Audit Akhir & Full Verification Gate

**Files:**
- Check all under: `android/src/main/kotlin/com/bimbinganta/android/ui/`

- [ ] **Step 1: Audit tidak ada sisa warna hardcoded `Academic*` atau `Color(0x` di `ui/components/`, `ui/navigation/`, dan `ui/screens/`**

Run: `grep -rnE "Academic|Color\(0x" android/src/main/kotlin/com/bimbinganta/android/ui/components android/src/main/kotlin/com/bimbinganta/android/ui/navigation android/src/main/kotlin/com/bimbinganta/android/ui/screens`
Expected: Zero matches (seluruh warna berasal dari `MaterialTheme.colorScheme` atau `BimbinganThemeTokens.colors`).

- [ ] **Step 2: Jalankan verifikasi menyeluruh sesuai README**

Run:
`JAVA_HOME=/opt/android-studio/jbr ANDROID_HOME=/home/fahrulm/Android/Sdk ./gradlew ktlintCheck :android:lintDebug :shared:test :android:testDebugUnitTest :android:assembleDebug`
Expected: `BUILD SUCCESSFUL` dengan 0 error lint, 0 kegagalan unit test (`:shared:test`, `:android:testDebugUnitTest`), dan APK debug berhasil terbentuk di `android/build/outputs/apk/debug/android-debug.apk`.

- [ ] **Step 3: Commit perbaikan akhir jika ada**

Jika ada perbaikan kecil akibat lint/formatting, commit dengan pesan `chore(ui): fix final lint and formatting checks`.
