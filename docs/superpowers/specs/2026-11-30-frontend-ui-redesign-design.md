# Desain Perombakan Frontend UI & Desain Stitch — BimbinganTA

**Tanggal:** 2026-11-30  
**Status:** Menunggu Persetujuan Desain Doc (Builder Check selesai)  
**Target:** Aplikasi Android Native Offline-First `BimbinganTA` (`:android`) & Project Stitch `projects/8249188797877014936`

---

## 1. Tujuan & Latar Belakang (Intent & Why)

`BimbinganTA` adalah aplikasi pendamping skripsi / Tugas Akhir (TA) 100% *offline-first* untuk mahasiswa tingkat akhir (mencatat sesi bimbingan, melacak item revisi per bab, mencari referensi jurnal lewat Crossref DOI, membagikan ringkasan ke dosen via WhatsApp, mencatat status ACC, dan mengekspor Kartu Kendali PDF A4).

Saat ini seluruh UI Compose (`~5.342` baris di 14 file) masih terlihat seperti form Material standar yang monoton:
- Hampir semua kartu memakai bentuk seragam (`RoundedCornerShape(16.dp)` + border `1.dp`), tanpa pembedaan hierarki antara *hero card*, *interactive list card*, dan *tonal callout*.
- Tipografi hanya memakai `FontFamily.SansSerif` default tanpa karakter akademik/editorial maupun angka tabular (`tnum`) untuk metrik dan progres bab.
- Tidak ada token terpusat untuk *spacing*, *shape*, dan *elevation/surface hierarchy*.
- Belum ada desain visual terpadu di Stitch sebagai patokan antarmuka halaman per halaman.

Perombakan ini bertujuan menghadirkan pengalaman **Scholarly Editorial** yang tenang, dewasa, kredibel, dan mudah dipindai—mengurangi beban kognitif mahasiswa saat mengelola revisi skripsi—dengan **2 fase bertahap**:
1. **Fase 1 (Stitch Design & Review Gate):** Menyusun Design System + 8 halaman + 2 overlay di Stitch, lalu berhenti untuk review & persetujuan pengguna.
2. **Fase 2 (Compose Layer-by-Layer):** Setelah desain Stitch disetujui, merombak kode Jetpack Compose secara terstruktur dari Layer 1 ke Layer 4 (termasuk aktivasi tema sistem di `MainActivity.kt` & `themes.xml`).

---

## 2. Goals, Non-Goals, dan Anti-Goals

### Goals
1. Membangun **Stitch Design System** (`Scholarly Editorial`) dan menghasilkan desain halaman per halaman di project Stitch `8249188797877014936` untuk seluruh alur utama aplikasi (8 halaman + 2 overlay), lalu melakukan review bersama pengguna sebelum menyentuh kode Compose.
2. Merombak UI `:android` layer per layer:
   - **Layer 1**: Design Tokens & Theme (`Color`, `Typography`, `Shape`, `Spacing`, `Theme`) + integrasi tema sistem di `MainActivity.kt` & `res/values/themes.xml`
   - **Layer 2**: Shared Components & Status Badges (`ui/components/*`)
   - **Layer 3**: Navigation & App Shell (`ui/navigation/BimbinganNavHost.kt`)
   - **Layer 4**: 8 Halaman & 2 Overlay (`ui/screens/*`)
3. Mengaktifkan **Dark Mode (`Night Study`) otomatis mengikuti pengaturan sistem (`isSystemInDarkTheme()`)** beserta *edge-to-edge system bar* dinamis di `MainActivity.kt`.
4. Mempertahankan 100% kontrak bisnis, ViewModel (`AuthViewModel`, `MainWorkspaceViewModel`, `JournalsViewModel`, `ExportPdfViewModel`), navigasi rute (`BimbinganRoutes`), serta kelulusan seluruh unit test & linter (`ktlintCheck`, `:android:lintDebug`, `:shared:test`, `:android:testDebugUnitTest`, `:android:assembleDebug`).
5. Memenuhi standar aksesibilitas & UX mobile (kontras teks minimal `4.5:1` di Light & Dark mode, target sentuh minimum `48dp` pada tombol/kontrol interaktif, tanpa dependensi font jaringan saat runtime agar tetap 100% *offline-first*).

### Non-Goals
- Mengubah skema SQLite, repository, Ktor Crossref client, generator PDF A4 (`LocalPdfGenerator`), atau logika ViewModel.
- Menambah toggle/preferensi tema manual di dalam aplikasi (tema mengikuti sistem perangkat).
- Menambah fitur domain baru di luar fitur yang sudah didukung state & callback saat ini (mis. tidak menambah backend sync, push notification, atau autentikasi online).
- Mengubah modul `:shared`.

### Anti-Goals
- **Jangan** mulai mengubah kode Kotlin/XML sebelum fase Stitch direview dan disetujui pengguna.
- **Jangan** menyertakan teks penjelas yang sudah jelas (*self-explanatory copy*), paragraf instruksi/bantuan di bawah judul, kotak tips/kiat, banner info SQLite di onboarding, maupun subtitle redundan di header kartu. Biarkan label input, ikon, badge status, dan tombol berbicara sendiri.
- **Jangan** memakai gaya *playful/kids* (warna neon berlebihan, sudut terlalu bulat seperti mainan, atau ilustrasi kekanak-kanakan).
- **Jangan** membuat aplikasi bergantung pada font yang harus diunduh lewat internet saat runtime (melanggar prinsip *offline-first*).
- **Jangan** memecah atau memindahkan logika bisnis ke layer UI, atau memutus signature fungsi publik yang dipanggil `BimbinganNavHost.kt`.

---

## 3. Batasan Teknis (Constraints)

- **Stack Android**: Kotlin, Jetpack Compose (BOM dari `libs.versions.toml`), Material 3, Navigation Compose, `material-icons-extended`, Min SDK 26, Target SDK 36, Compile SDK 37.
- **Offline-First**: Aplikasi harus tampil sempurna tanpa koneksi internet. Untuk tipografi di Android, layer Theme memakai pairing `FontFamily.Serif` (khusus display/hero judul skripsi & aksen editorial) dan `FontFamily.SansSerif` (UI, body, label, dengan `fontFeatureSettings = "tnum"` untuk angka/persentase/tanggal) sehingga tidak membutuhkan unduhan font jaringan dan tidak membengkakkan APK dengan file TTF tambahan.
- **Stitch MCP**:
  - Project ID yang dipakai: `8249188797877014936`.
  - Design System di Stitch memakai `NEWSREADER` (`headlineFont`) + `PLUS_JAKARTA_SANS` (`bodyFont` & `labelFont`) sebagai padanan editorial serif + clean sans di Stitch.
  - Stitch menghasilkan mockup layar per halaman (`deviceType = MOBILE`); pengembang kemudian menerjemahkan layout, proporsi, hierarki permukaan, warna, dan tipografinya ke Jetpack Compose secara idiomatik (bukan copy-paste HTML/CSS).
- **Quality Gates**: Setelah perombakan Compose selesai, wajib lolos:
  - `./gradlew ktlintCheck :android:lintDebug :shared:test :android:testDebugUnitTest :android:assembleDebug`

---

## 4. Pendekatan yang Dipertimbangkan (Approaches)

1. **Opsi 1 — *Scholarly Editorial* (Stitch-First → Compose Layer-by-Layer)** ✅ **DIPILIH**
   - *Visual*: Latar *warm paper* (`#FAF9F6`), permukaan kartu putih bersih & tonal pasir hangat (`#F2EFE9`), warna utama **Deep Oxford Navy (`#1E2B58`)**, aksen **Warm Amber (`#B45309`)** dan **Forest Emerald (`#047857`)**, serta pembedaan jelas antara *hero card*, *interactive card*, dan *tonal callout*.
   - *Alur*: Tetapkan Design System & desain 8 halaman + 2 overlay di Stitch terlebih dulu → lalu rombak Compose secara berurutan dari Layer 1 ke Layer 4.
   - *Trade-off*: Memastikan konsistensi menyeluruh sebelum menulis kode Compose sehingga layer komponen tidak perlu dirombak ulang di tengah jalan.

2. **Opsi 2 — *Modern Campus Productivity* (Compose Foundation → Interleaved Stitch & Screen)**
   - *Visual*: Slate netral (`#F8FAFC`) + Cobalt Indigo (`#3730A3`) bergaya bento produktivitas ala Notion/Linear.
   - *Alur*: Rombak Theme & Components Compose dulu, lalu desain 1 halaman di Stitch dan langsung terapkan ke Compose bergantian.
   - *Trade-off*: Kode Android terlihat berubah lebih cepat di awal, tetapi berisiko bongkar-pasang komponen bersama saat layar belakangan memunculkan kebutuhan layout baru.

3. **Opsi 3 — *Swiss Academic Minimalist* (High-Contrast Monokrom + Hairline Dividers)**
   - *Visual*: Putih-abu kontras tinggi dengan garis tipis tanpa banyak kartu.
   - *Alur*: Sama dengan Opsi 1.
   - *Trade-off*: Sangat kuat untuk teks panjang, namun berisiko terasa terlalu dingin dan kaku untuk penggunaan harian mahasiswa.

**Alasan Memilih Opsi 1:** Paling sesuai dengan psikologi mahasiswa tingkat akhir yang butuh ruang kerja tenang dan terpercaya, selaras dengan dokumen formal Kartu Kendali PDF, serta menghindari *rework* komponen karena seluruh layar divalidasi di Stitch sebelum eksekusi Compose layer per layer.

---

## 5. Arsitektur Desain (The How)

### A. Rencana Stitch (`projects/8249188797877014936`)

1. **Buat & Terapkan Design System Stitch** (`create_design_system` + `update_design_system`):
   - `displayName`: `BimbinganTA Scholarly Editorial`
   - `colorMode`: `LIGHT`
   - `customColor`: `#1E2B58` (Oxford Navy), `overridePrimaryColor`: `#1E2B58`, `overrideSecondaryColor`: `#475569`, `overrideTertiaryColor`: `#047857`, `overrideNeutralColor`: `#FAF9F6`
   - `headlineFont`: `NEWSREADER`, `bodyFont`: `PLUS_JAKARTA_SANS`, `labelFont`: `PLUS_JAKARTA_SANS`
   - `roundness`: `ROUND_TWELVE`
   - `designMd`: Panduan token warna, tipografi editorial, hierarki kartu *warm paper*, dan pola status ACC/revisi Indonesia.
2. **Generate Layar di Stitch Halaman per Halaman** (`generate_screen_from_text`, `deviceType = MOBILE`, menggunakan `designSystem` yang sama agar konsisten):
   - **S1**: `Auth & Profile Picker` (Onboarding / Pilih Profil Mahasiswa)
   - **S2**: `Project Setup & Advisors` (Pengaturan Judul TA, Bab, Pembimbing 1 & 2)
   - **S3**: `Dashboard Beranda` (Hero TA, CTA Cepat, Bento Metrik, Progres per Bab, Revisi Mendesak, Sesi Terbaru)
   - **S4**: `Sesi Bimbingan` (Filter Chips + Timeline Kartu Sesi + FAB Catat Sesi)
   - **S5**: `Detail Sesi & Konfirmasi Dosen` (Ringkasan Sesi, Banner Keputusan Dosen, Daftar Revisi & Referensi Tertaut, Bottom Sheet Konfirmasi WhatsApp/ACC)
   - **S6**: `Tracker Revisi` (Filter Bab/Prioritas/Status + Kartu Revisi dengan Progress Note & Referensi)
   - **S7**: `Jurnal Crossref & Pustaka` (Tab DOI / Kata Kunci / Pustaka + Kartu Hasil Crossref & Salin Sitasi APA 7 / IEEE)
   - **S8**: `Kartu Kendali PDF` (Banner Disclaimer, Filter Pembimbing/Tanggal, Pratinjau Kop Dokumen A4, Pratinjau Baris Sesi)
   *(Catatan: 2 overlay — `AdvisorConfirmationSheet` dan `ReferencePickerDialog` — dapat dimasukkan sebagai variasi layar atau komponen bagian dari S5/S6 di Stitch jika dibutuhkan, atau digenerate sebagai screen modal tersendiri agar tetap terdokumentasi visualnya).*
3. **Gerbang Review Stitch (Mandatory User Review Gate):** Setelah Design System dan seluruh layar di Stitch selesai digenerate, unduh/sajikan hasil visualnya untuk ditinjau pengguna. Implementasi Compose (Fase 2) baru dimulai setelah pengguna menyetujui hasil desain Stitch atau memberi penyesuaian.

---

### B. Layer 1 — Design Tokens & Theme (`ui/theme/`)

Memecah `Theme.kt` yang sekarang monolitik menjadi token modular yang bersih:

1. **`Color.kt`**
   - **Light Scheme (*Scholarly Paper*)**:
     - `PaperCream` (`#FAF9F6`) → `background`
     - `CardWhite` (`#FFFFFF`) → `surface`
     - `WarmSand` (`#F2EFE9`) → `surfaceVariant` / `surfaceContainerLow`
     - `SoftLinen` (`#EAE5DC`) → `surfaceContainerHigh`
     - `OxfordNavy` (`#1E2B58`) → `primary`, `onPrimary = #FFFFFF`
     - `OxfordNavyContainer` (`#E3E8F6`) → `primaryContainer`, `onPrimaryContainer = #121A3A`
     - `SlateInk` (`#475569`) → `secondary`, `secondaryContainer = #E6EAEF`, `onSecondaryContainer = #1E293B`
     - `ForestEmerald` (`#047857`) → `tertiary`, `tertiaryContainer = #D1FAE5`, `onTertiaryContainer = #064E3B`
     - `WarmAmber` (`#B45309`), `WarmAmberContainer` (`#FEF3C7`), `OnWarmAmberContainer` (`#78350F`)
     - `CrimsonRose` (`#BE123C`) → `error`, `errorContainer = #FFE4E6`, `onErrorContainer = #881337`
     - `CobaltSky` (`#0369A1`), `CobaltSkyContainer` (`#E0F2FE`), `OnCobaltSkyContainer` (`#0C4A6E`)
     - `InkCharcoal` (`#141824`) → `onBackground` / `onSurface`
     - `InkMuted` (`#525B6C`) → `onSurfaceVariant`
     - `HairlineOutline` (`#D6D0C4`) → `outline`, `HairlineSubtle` (`#E6E1D6`) → `outlineVariant`
   - **Dark Scheme (*Night Study*)**:
     - `background = #0F1420`, `surface = #171E2E`, `surfaceVariant = #222B3F`
     - `primary = #B8C7F4`, `onPrimary = #121B3D`, `primaryContainer = #27376B`, `onPrimaryContainer = #E3E8F6`
     - `tertiary = #6EE7B7`, `error = #FDA4AF`, `outline = #3B465E`, `outlineVariant = #2A3347`
   - **Semantic Color Accessor (`BimbinganColors`)**: Menyediakan token semantik `warning`, `warningContainer`, `onWarningContainer`, `info`, `infoContainer`, `onInfoContainer`, `success`, `successContainer`, `onSuccessContainer`, `tonalSurface` via `CompositionLocalProvider` agar komponen tidak perlu meng-hardcode warna di luar theme.

2. **`Type.kt`**
   - `displaySmall` (`26.sp`, `FontFamily.Serif`, `Bold`, lineHeight `34.sp`) — untuk judul hero / header editorial tertentu.
   - `headlineMedium` (`24.sp`, `FontFamily.Serif`, `Bold`, lineHeight `32.sp`) & `headlineSmall` (`20.sp`, `FontFamily.Serif`, `SemiBold`, lineHeight `28.sp`).
   - `titleLarge`..`titleSmall`, `bodyLarge`..`bodySmall`, `labelLarge`..`labelSmall` memakai `FontFamily.SansSerif` dengan hierarki weight (`SemiBold`/`Medium`/`Normal`) yang kontras.
   - Helper `TextStyle.tabularNumbers()` (`copy(fontFeatureSettings = "tnum")`) untuk angka persentase, statistik, NIM, dan tanggal.

3. **`Shape.kt` & `Spacing.kt`**
   - `BimbinganShapes` (`Shapes` Material 3): `extraSmall = 6.dp`, `small = 10.dp`, `medium = 14.dp`, `large = 18.dp`, `extraLarge = 24.dp`.
   - `BimbinganSpacing` (via `CompositionLocalProvider(LocalBimbinganSpacing)`): `xxs = 4.dp`, `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 20.dp`, `xl = 24.dp`, `xxl = 32.dp`.

4. **`Theme.kt`, `MainActivity.kt`, & `res/values/themes.xml`**
   - Menggabungkan `ColorScheme`, `Typography`, `Shapes`, `LocalBimbinganSpacing`, dan `LocalBimbinganColors` di `BimbinganTaTheme(darkTheme: Boolean = isSystemInDarkTheme())`, plus helper `BimbinganThemeTokens` (`BimbinganThemeTokens.spacing`, `BimbinganThemeTokens.colors`).
   - Memperbarui [MainActivity.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/MainActivity.kt) agar memakai `isSystemInDarkTheme()` dan menyinkronkan `enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(...), navigationBarStyle = SystemBarStyle.auto(...))` sesuai mode terang/gelap sistem.
   - Memperbarui [themes.xml](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/res/values/themes.xml) dari `#312E81` / `#F8FAFC` ke `#1E2B58` / `#FAF9F6` (serta `values-night/themes.xml` jika dibutuhkan untuk splash/window background agar tidak kilat terang saat mode gelap aktif).

---

### C. Layer 2 — Shared Components & Badges (`ui/components/`)

Merombak & menstandarkan komponen agar konsisten dan menghilangkan duplikasi kartu di tiap screen:

1. **`CommonComponents.kt`** (mempertahankan nama komponen yang ada + menambah komponen baru):
   - **`BimbinganTopBar`**: Wrapper `TopAppBar` dengan latar transparan/krem seragam (`containerColor = MaterialTheme.colorScheme.background`), judul rapi, opsional subtitle, dan garis pemisah tipis bawah opsional.
   - **`ScholarCard` (Baru)**: Kartu interaktif standar (`CardWhite` dengan border hairline `1.dp` `outlineVariant`, radius `14.dp`, klik opsional dengan feedback ripple).
   - **`HeroEditorialCard` (Baru)**: Kartu hero bernuansa `OxfordNavy` dengan sudut `18.dp` dan padding lega `20.dp`.
   - **`TonalSectionCard` (Baru)**: Kartu tonal `WarmSand` tanpa border keras untuk pratinjau kop, callout informasi, dan blok sekunder.
   - **`SectionHeader`**: Tetap mendukung `title`, `subtitle`, `actionLabel`, `onActionClick`, ditingkatkan dengan tipografi lebih tajam dan tombol aksi minimal tinggi sentuh `48.dp`.
   - **`StatMetricCard`**: Ditingkatkan menjadi tile bento dengan ikon kecil opsional, angka besar bertabular (`tnum`), dan label ringkas.
   - **`ChapterProgressRow`**: Progres bar halus dengan animasi `animateFloatAsState` (250ms), indikator selesai berwarna `ForestEmerald`, dan label angka tabular.
   - **`FilterChipStrip` (Baru)**: Komponen barisan filter horizontal seragam (menggantikan `Row + horizontalScroll` yang berulang di `SessionsScreen`, `RevisionsScreen`, dan `ExportPdfScreen`).
   - **`DisclaimerBanner`, `ErrorBanner`, `EmptyStateCard`, `LoadingView`, `ConfirmDeleteDialog`**: Ditingkatkan secara visual memakai `BimbinganThemeTokens` (tanpa warna hardcoded `AcademicAmber` dsb. yang tidak sadar dark mode), ikon berlatar bulat tonal pada `EmptyStateCard`, dan tombol dialog bertarget sentuh `48.dp`.

2. **`StatusBadges.kt`**:
   - Menyeragamkan `StatusPill` (padding `horizontal = 10.dp, vertical = 5.dp`, ikon `14.dp`, `maxLines = 1`, `softWrap = false`) dan menghubungkan seluruh warna badge (`ApprovalStatusBadge`, `RevisionStatusBadge`, `PriorityBadge`, `MethodBadge`, `SourceBadge`, `ChapterTag`) ke `BimbinganThemeTokens.colors` sehingga aman di Light maupun Dark mode.

---

### D. Layer 3 — Navigation & App Shell (`ui/navigation/BimbinganNavHost.kt`)

- Tetap mempertahankan 5 tab (`Beranda`, `Bimbingan`, `Revisi`, `Jurnal`, `Kartu PDF`) dan seluruh rute (`DASHBOARD`, `SESSIONS`, `REVISIONS`, `JOURNALS`, `EXPORT`, `SESSION_DETAIL`, `PROJECT_EDIT`).
- Merombak `NavigationBar`:
  - Latar `MaterialTheme.colorScheme.surface` dengan garis pemisah atas tipis `1.dp` (`outlineVariant`).
  - Membedakan ikon **terpilih (`Icons.Filled.*`)** vs **tidak terpilih (`Icons.Outlined.*`)** pada setiap tab.
  - Indikator pil `primaryContainer` (`OxfordNavyContainer`) dan warna label/ikon aktif `OxfordNavy` (`primary`), non-aktif `onSurfaceVariant`.
  - Label `maxLines = 1` tanpa wrap.
- Menambahkan transisi antar layar yang halus pada `NavHost` (`fadeIn(tween(200))` / `fadeOut(tween(150))`).
- Memastikan seluruh `Scaffold` dalam layar mengikuti `containerColor = MaterialTheme.colorScheme.background` agar tidak ada kontras warna latar yang belang antar halaman.

---

### E. Layer 4 — Rombakan Halaman per Halaman (`ui/screens/`)

Semua fungsi composable screen tetap mempertahankan parameter data & callback yang ada agar `BimbinganNavHost.kt` tetap bersih:

1. **`AuthScreen.kt` (Onboarding & Profil Mahasiswa)**:
   - Header editorial dengan emblem monogram akademik (ikon `School` dalam rounded square `OxfordNavyContainer`), judul *serif* `"BimbinganTA"`, dan pill `"Offline-First"`.
   - Jika ada `existingProfiles`: daftar kartu profil dengan avatar inisial bulat, nama, NIM & prodi, serta panah lanjut.
   - Kartu form `"Buat Profil Mahasiswa Baru"` dengan field rapi (`Nama Lengkap`, `NIM`, `Program Studi`, `Email`), tombol utama `50.dp` `OxfordNavy`, dan tombol sekunder `"Isi Data Contoh (Demo)"`.
   - Footer tonal `WarmSand` yang menjelaskan penyimpanan lokal SQLite & Crossref cache.

2. **`ProjectSetupScreen.kt` (Setup / Edit Proyek TA & Pembimbing)**:
   - Kartu identitas mahasiswa ringkas di bagian atas (`TonalSectionCard`).
   - Kartu formulir `"Detail Tugas Akhir / Skripsi"`: input judul TA, tahun akademik, editor chip bab (`InputChip` + tombol tambah bab kustom), dan tombol simpan penuh.
   - Kartu `"Dosen Pembimbing 1 & 2"`: daftar dosen dengan badge peran (`Pembimbing 1`/`Pembimbing 2`), NIP/NIDN, aksi edit & hapus (`48.dp` touch target), dan tombol tambah pembimbing.

3. **`DashboardScreen.kt` (Beranda)**:
   - TopAppBar bersih: judul editorial `"Beranda"`, subjudul `"Nama • NIM"`, aksi Refresh & Pengaturan Proyek.
   - **Hero Card (`OxfordNavy`)**: Label tahun akademik, judul TA dalam tipografi *serif* yang menonjol, serta chip daftar pembimbing.
   - **Quick Actions**: 2 tombol sejajar (`Catat Sesi` primer + `Kartu PDF` tonal/outlined, tinggi `48.dp`).
   - **Bento Progres & Metrik**: Kartu progres penyelesaian revisi keseluruhan (`%` besar tabular + progress bar animasi) diikuti grid 3 `StatMetricCard` seimbang (`Sesi`, `Prioritas`, `Pustaka`).
   - **Progres per Bab**: `ScholarCard` berisi daftar `ChapterProgressRow`.
   - **Revisi Prioritas Tinggi & Sesi Terbaru**: Kartu terstruktur dengan hierarki visual jelas, badge rapi, dan CTA `"Lihat Semua"`.

4. **`SessionsScreen.kt` (Daftar Sesi Bimbingan)**:
   - TopAppBar + `ExtendedFloatingActionButton` (`Catat Sesi`) berwarna `OxfordNavy`.
   - Panel filter ringkas dalam `TonalSectionCard` atau blok chip berlabel (`Pembimbing`, `Status`, `Bab`) menggunakan `FilterChipStrip`, disertai tombol reset saat ada filter aktif.
   - Kartu sesi bergaya timeline-card: header tanggal + `ApprovalStatusBadge`, baris pill `ChapterTag` + `MethodBadge`, nama pembimbing, ringkasan 2–3 baris, dan footer progres revisi (`X/Y item revisi selesai`).

5. **`SessionDetailScreen.kt` (Detail Sesi & Konfirmasi Dosen)**:
   - TopAppBar dengan tombol kembali, edit sesi, dan hapus sesi.
   - Kartu ringkasan sesi (tanggal, status ACC, pembimbing, bab & metode, catatan arahan).
   - **Blok Keputusan Dosen**: Banner status + catatan dosen terbaru (jika ada) + CTA utama `"Bagikan & Konfirmasi Dosen"` yang membuka `AdvisorConfirmationSheet`.
   - **Daftar Item Revisi Sesi**: Header dengan tombol `+ Tambah Revisi`, daftar kartu revisi interaktif (status badge, prioritas, deskripsi, catatan progres mahasiswa, chip referensi tertaut, tombol tautkan jurnal, edit, hapus).

6. **`RevisionsScreen.kt` (Tracker Revisi)**:
   - TopAppBar dengan jumlah item terfilter dan tombol reset filter.
   - Strip filter (`Bab`, `Prioritas`, `Status`) memakai `FilterChipStrip`.
   - Daftar `RevisionItemCard` yang bersih: badge prioritas + status + bab, teks revisi, info sesi asal (klikable ke `SessionDetailScreen`), catatan progres mahasiswa, daftar jurnal tertaut (chip dengan hapus tautan), serta tombol aksi cepat (`Ubah Status`, `Tautkan Jurnal`, `Edit`).

7. **`JournalsScreen.kt` (Jurnal Crossref & Pustaka)**:
   - TopAppBar + tombol `+ Manual`.
   - `PrimaryTabRow` (`Cari DOI`, `Kata Kunci`, `Pustaka (N)`) dengan indikator `OxfordNavy`.
   - Tab **Cari DOI**: Kartu pencarian DOI dengan pratinjau normalisasi DOI langsung + daftar hasil Crossref.
   - Tab **Kata Kunci**: Kartu pencarian kata kunci + hingga 10 hasil Crossref.
   - Kartu hasil Crossref: `SourceBadge`, judul artikel, penulis & tahun, nama jurnal, DOI, tombol `"Simpan ke Pustaka"` / `"Tersimpan"` + `"Buka DOI"`.
   - Tab **Pustaka**: Kotak pencarian lokal + daftar referensi tersimpan dengan tombol salin sitasi **APA 7th** dan **IEEE** satu ketukan + hapus.

8. **`ExportPdfScreen.kt` (Kartu Kendali PDF A4)**:
   - `DisclaimerBanner` di bagian atas (menjelaskan kolom TTD fisik/basah).
   - Kartu **Pengaturan Cetak**: Filter chip pembimbing (`FilterChipStrip`), input `Dari Tanggal` & `Sampai Tanggal`, serta tombol `"Ekspor & Bagikan"` (primer) dan `"Buka PDF"` (sekunder).
   - Kartu **Pratinjau Kop Dokumen** (`TonalSectionCard` bergaya kertas surat resmi dengan tipografi serif untuk judul TA & detail mahasiswa/pembimbing).
   - Daftar **Pratinjau Baris Sesi** bernomor (`#1`, `#2`, ...) dengan badge status dan jumlah item revisi.

9. **Overlays**:
   - **`AdvisorConfirmationSheet.kt`**: `ModalBottomSheet` bertahap jelas (`1. Kirim Ringkasan Progres` dengan box pratinjau pesan WA, tombol `Salin Pesan` & `Kirim WhatsApp`; `2. Catat Keputusan Dosen` dengan input catatan dosen dan 3 tombol keputusan terpisah: `ACC` Emerald, `Perlu Perbaikan` Rose, `Menunggu Konfirmasi` Amber).
   - **`ReferencePickerDialog.kt`**: Dialog pemilihan jurnal dari Pustaka TA dengan search bar, daftar kartu centang interaktif, indikator DOI, dan shortcut ke tab Jurnal.

---

## 6. Apa yang Diserahkan ke Implementer (Builder)

- Penyesuaian detail ukuran padding mikro (dalam rentang skala `BimbinganSpacing`), penamaan helper internal private per file, dan animasi transisi kecil selama mengikuti hierarki layer dan kontrak komponen di atas.
- Penulisan prompt rinci per halaman di Stitch berdasarkan blueprint Bagian 5.A & 5.E, serta penyesuaian komposisi Compose jika hasil visual Stitch memberi tata letak yang lebih ergonomis tanpa menghilangkan data/aksi yang wajib ada.
- Eksekusi verifikasi penuh (`ktlintCheck`, `:android:lintDebug`, `:shared:test`, `:android:testDebugUnitTest`, `:android:assembleDebug`) dan perbaikan lint/formatting sebelum penyelesaian.
