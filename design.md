# `design.md` — Kontrak Sistem Desain & Arahan UI/UX `BimbinganTA`

Dokumen ini menjadi **satu-satunya acuan resmi (single source of truth)** untuk seluruh arahan visual, komponen, navigasi, perilaku interaksi, dan aturan edge-case UI/UX di aplikasi Android `BimbinganTA`. Setiap fitur baru maupun perbaikan fitur lama **wajib** mengikuti kontrak ini agar tidak tampil berbeda sendiri.

---

## 1. Filosofi Produk & Prinsip Visual

- **Karakter Visual — *Scholarly Editorial*:** Tenang, dewasa, terstruktur, dan berorientasi kertas (*paper-first*). Menyerupai buku catatan akademik dan kartu kendali resmi kampus—bukan aplikasi kasual/berwarna neon.
- **100% *Offline-First*:** Seluruh antarmuka, ikon, dan tipografi harus berjalan penuh tanpa internet. **Dilarang** memuat font dari jaringan saat runtime.
- **Otomatis Mengikuti Tema Sistem (`isSystemInDarkTheme()`):** Aplikasi mendukung *Light Mode (Scholarly Paper)* dan *Dark Mode (Night Study)* secara otomatis tanpa toggle manual, lengkap dengan *edge-to-edge system bar* dinamis ([MainActivity.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/MainActivity.kt)).
- **Anti-Pola (*Do Not Do*):**
  - **Dilarang** meng-hardcode nilai `Color(0x...)` langsung di layar atau komponen; wajib melalui `MaterialTheme.colorScheme` atau `BimbinganThemeTokens.colors`.
  - **Dilarang** menumpuk kartu berborder di dalam kartu berborder lain (*nested bordered cards*).
  - **Dilarang** menambahkan teks bantuan/tips bertele-tele di bawah judul atau subtitle yang mengulang isi label/tombol (*self-explanatory UI*).
  - **Dilarang** memakai dekorasi AI/playful (gradien mencolok, glow, emoji pada label UI/status, atau animasi berdenyut).

---

## 2. Design Tokens (Dikunci)

Seluruh token berada di paket `com.bimbinganta.android.ui.theme` dan diakses via `MaterialTheme` serta `BimbinganThemeTokens`.

### 2.1 Palet Warna ([Color.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/theme/Color.kt))

| Peran Token | Light (*Scholarly Paper*) | Dark (*Night Study*) | Pemakaian |
| :--- | :--- | :--- | :--- |
| `background` | `#FAF9F6` (`PaperCream`) | `#0F1420` (`NightInkBackground`) | Latar utama seluruh `Scaffold` |
| `surface` | `#FFFFFF` (`CardWhite`) | `#171E2E` (`NightInkSurface`) | `ScholarCard`, `NavigationBar`, `DropdownMenu` |
| `surfaceVariant` / `tonalSurface` | `#F2EFE9` (`WarmSand`) | `#1A2234` (`NightInkSurfaceLow`) | `TonalSectionCard` (Hero, Kop PDF, callout) |
| `tonalSurfaceHigh` | `#EAE5DC` (`SoftLinen`) | `#222B3F` (`NightInkSurfaceHigh`) | Avatar inisial profil, surface penekanan tonal |
| `primary` | `#1E2B58` (`OxfordNavy`) | `#B8C7F4` (`NightPrimary`) | Tombol utama, FAB, indikator tab aktif |
| `primaryContainer` | `#E3E8F6` | `#27376B` | Pil aktif bottom nav, filter aktif, tag bab |
| `secondary` | `#475569` (`SlateInk`) | `#CBD5E1` (`NightSecondary`) | Aksi sekunder & status netral (`Draf`, `Rendah`) |
| `tertiary` / `success` | `#047857` (`ForestEmerald`) | `#6EE7B7` (`NightTertiary`) | Status `Diterima (ACC)`, progres selesai, cache |
| `warning` (`BimbinganThemeTokens`) | `#B45309` (`WarmAmber`) | `#FBBF24` (`NightWarning`) | Status `Menunggu`, prioritas `Sedang`, disclaimer |
| `info` (`BimbinganThemeTokens`) | `#0369A1` (`CobaltSky`) | `#38BDF8` (`NightInfo`) | Status `Sedang Dikerjakan`, badge metode |
| `error` | `#BE123C` (`CrimsonRose`) | `#FDA4AF` (`NightError`) | Status `Perlu Perbaikan`, prioritas `Tinggi`, aksi hapus |
| `onBackground` / `onSurface` | `#141824` (`InkCharcoal`) | `#F1EFEA` (`NightTextPrimary`) | Teks judul & isi utama |
| `onSurfaceVariant` | `#525B6C` (`InkMuted`) | `#C2CAD8` (`NightTextMuted`) | Metadata, subjudul, ikon aksi sekunder |
| `outline` / `outlineVariant` | `#D6D0C4` / `#E6E1D6` | `#3B465E` / `#2A3347` | Garis pemisah tipis (*hairline* `1.dp`) & border kartu |

> **Aturan Kontras:** Seluruh pasangan warna teks di atas container dan latar wajib memenuhi minimal **WCAG AA (4.5:1)** dan tervalidasi melalui unit test di `ThemeTokensTest.kt`.

### 2.2 Tipografi ([Type.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/theme/Type.kt))

| Gaya | Spesifikasi | Penggunaan Ketat |
| :--- | :--- | :--- |
| `displaySmall` | 26sp / 34sp, `Serif`, Bold | Judul brand onboarding (`BimbinganTA`) |
| `headlineMedium` | 24sp / 32sp, `Serif`, Bold | Judul hero/editorial besar |
| `headlineSmall` | 20sp / 28sp, `Serif`, SemiBold | Judul Tugas Akhir pada Hero Card & Kop PDF |
| `titleLarge` | 18sp / 24sp, `SansSerif`, SemiBold | Judul `BimbinganTopBar` |
| `titleMedium` / `titleSmall` | 16sp / 14sp, `SansSerif`, SemiBold | Judul seksi (`SectionHeader`), nama item daftar |
| `bodyLarge` / `bodyMedium` | 15sp / 14sp, `SansSerif`, Normal | Isi catatan sesi, deskripsi revisi, input teks |
| `bodySmall` | 12sp / 18sp, `SansSerif`, Normal | Metadata, subjudul top bar, timestamp |
| `labelLarge`..`labelSmall` | 13sp–11sp, `SansSerif`, Medium/SemiBold | Label form, tombol, badge, dot status |

> **Angka Tabular:** Wajib memanggil `.tabularNumbers()` (`fontFeatureSettings = "tnum"`) untuk semua NIM, NIP/NIDN, tanggal, persentase, rasio progres (`X/Y`), dan metrik angka.

### 2.3 Bentuk & Spasi ([Shape.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/theme/Shape.kt), [Spacing.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/theme/Spacing.kt))

- **Shapes (`MaterialTheme.shapes`):**
  - `extraSmall = 6.dp` (baris kecil / tag mini)
  - `small = 10.dp` (tombol primer/sekunder, `OutlinedTextField`, `CompactDropdownFilter`, `InputChip`)
  - `medium = 14.dp` (`ScholarCard`, `TonalSectionCard`, `ErrorBanner`, `DisclaimerBanner`)
  - `large = 18.dp` (dialog besar)
  - `extraLarge = 24.dp` (`ExtendedFloatingActionButton`, `ModalBottomSheet`)
- **Spacing (`BimbinganThemeTokens.spacing`):**
  - `xxs = 4.dp`, `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 20.dp`, `xl = 24.dp`, `xxl = 32.dp`.
  - Padding horizontal standar layar daftar/workspace: **`16.dp`**.
  - Padding horizontal layar formulir penuh (`AuthScreen`, `ProjectSetupScreen`): **`20.dp`**.

---

## 3. Tata Letak, Hierarki Permukaan & Komponen Standar

### 3.1 Kapan Menggunakan Kartu vs Daftar Datar (*Flat Editorial List*)

Untuk menjaga tampilan tetap ringan dan mudah dipindai:
1. **Daftar Datar + Hairline Divider (`HorizontalDivider(color = outlineVariant)`)** adalah standar untuk daftar item yang panjang/sering dipindai:
   - Daftar profil mahasiswa ([AuthScreen](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/AuthScreen.kt))
   - Daftar dosen pembimbing ([ProjectSetupScreen](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/ProjectSetupScreen.kt))
   - Daftar sesi bimbingan ([SessionsScreen](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/SessionsScreen.kt)), item revisi ([RevisionsScreen](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/RevisionsScreen.kt)), hasil & pustaka jurnal ([JournalsScreen](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/JournalsScreen.kt)), serta preview sesi terbaru di `DashboardScreen`.
2. **`TonalSectionCard` (`WarmSand` / `NightInkSurfaceLow`, tanpa border):**
   - Blok ringkasan Hero TA di `DashboardScreen`
   - Blok pratinjau Kop Kartu Kendali A4 di `ExportPdfScreen`
   - Callout keputusan dosen di `SessionDetailScreen`.
3. **`ScholarCard` (`surface` + border `1.dp outlineVariant`):**
   - Blok terkurung berisi visualisasi/grup metrik (mis. daftar `ChapterProgressRow` di `DashboardScreen`, panel pengaturan cetak di `ExportPdfScreen`, atau kartu hasil pencarian Crossref bila dipisahkan).

### 3.2 Komponen Wajib Pakai ([CommonComponents.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/components/CommonComponents.kt) & [StatusBadges.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/components/StatusBadges.kt))

- **Header Layar:** Selalu gunakan `BimbinganTopBar(title, subtitle, navigationIcon, actions, showDivider = true)` dengan latar `background`.
- **Indikator Status di Baris Daftar:** Gunakan `StatusDotLabel` (titik warna `7.dp` + teks ringkas `labelMedium`) agar baris daftar tidak penuh oleh banyak pil warna-warni.
- **Badge Pil (`StatusPill`):** Gunakan `StatusPill` / `SourceBadge` untuk penanda sumber referensi (`Crossref`, `Cache Lokal`, `Input Manual`) atau tag khusus dengan `maxLines = 1, softWrap = false`.
- **Baris Filter & Dropdown:** Gunakan `FilterChipStrip` + `FilterDropdownChip` (`CompactDropdownFilter`, `minHeight = 36.dp`, `widthIn(max = 172.dp)`), serta `ChapterDropdownField` untuk pemilihan bab di form dialog. Saat ada filter aktif, tampilkan ikon `Icons.Outlined.FilterAltOff` di `BimbinganTopBar` untuk reset cepat.
- **State Kosong & Error:**
  - Gunakan `EmptyStateCard` dengan ikon tonal bulat dan tombol aksi pemulihan (jika kosong karena filter aktif, wajib tampilkan tombol `"Reset Filter"`).
  - Gunakan `ErrorBanner` untuk pesan error inline dan `SnackbarHost` di `BimbinganNavHost` untuk umpan balik mutasi sukses/gagal.
- **Konfirmasi Hapus:** Selalu gunakan `ConfirmDeleteDialog` dengan pesan yang jujur menjelaskan dampak penghapusan (termasuk jika ada data turunan yang ikut terhapus).

### 3.3 Shell Navigasi ([BimbinganNavHost.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/navigation/BimbinganNavHost.kt))

- 5 Tab Utama tetap: `Beranda`, `Bimbingan`, `Revisi`, `Jurnal`, `Kartu PDF`.
- `NavigationBar`: `containerColor = surface`, `tonalElevation = 0.dp`, garis `1.dp outlineVariant` di atas, ikon `Filled` (aktif) vs `Outlined` (non-aktif), indikator `primaryContainer`, label `maxLines = 1`.
- Transisi antar rute: `fadeIn(tween(200))` / `fadeOut(tween(150))`.
- Dialog/Bottom Sheet: Gunakan `AlertDialog` untuk form ringkas (profil mahasiswa, dosen, sesi, revisi, referensi manual) dan `ModalBottomSheet` untuk pencatatan keputusan dosen (`AdvisorConfirmationSheet` — fokus pada pencatatan status hasil pemeriksaan dosen dan catatannya, tanpa generator pesan WA otomatis).

---

## 4. Aksesibilitas & Standar Input/Form

- **Target Sentuh Minimum:** Semua elemen interaktif (`Button`, `OutlinedButton`, `TextButton`, `IconButton`, baris klik, item menu) wajib memenuhi tinggi/ukuran minimal **`48.dp`** (gunakan `Modifier.defaultMinSize(minHeight = 48.dp)` pada `TextButton` / baris kompak).
- **Form Input:**
  - Seluruh input teks memakai `OutlinedTextField` dengan `shape = MaterialTheme.shapes.small` (`10.dp`).
  - Field wajib tidak boleh disimpan dalam keadaan kosong/tidak valid: nonaktifkan tombol `Simpan` atau tampilkan validasi ringkas yang jelas sebelum submit.
  - Gunakan `KeyboardType` yang sesuai (`Email`, `Number` untuk NIM/NIP bila numerik tetap fleksibel teks karena sebagian kampus memakai titik/huruf, dan `ImeAction.Search`/`Done` pada kolom pencarian).
- **Kejujuran Penamaan Copywriting:**
  - Gunakan Bahasa Indonesia yang formal-ramah, ringkas, dan konsisten (mis. `"Simpan"`, `"Batal"`, `"Hapus"`, `"Edit Pembimbing"`, `"Edit Profil Mahasiswa"`).

---

## 5. Arahan Bisnis & Penanganan Edge Cases (Keputusan Desain Terkunci)

Bagian ini mengunci arah produk & UX untuk celah yang ditemukan saat pengujian aplikasi:

### 5.1 Pengelolaan Data Mahasiswa (Salah Tulis Nama, NIM, Prodi, Email)

**Aturan:** Pengguna **harus dapat mengedit dan menghapus** profil mahasiswa tanpa harus membuat profil baru dan kehilangan seluruh riwayat proyek, sesi, revisi, dan pustaka.

1. **Edit Profil Mahasiswa di `ProjectSetupScreen`:**
   - Pada blok identitas mahasiswa di bagian atas [ProjectSetupScreen.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/ProjectSetupScreen.kt#L157-L173), tambahkan tombol ikon `Icons.Outlined.Edit` (`48.dp` touch target, `contentDescription = "Ubah profil mahasiswa"`) di sisi kanan baris identitas—mengikuti pola visual yang sama persis dengan baris dosen di layar tersebut.
   - Menekan tombol tersebut membuka `StudentProfileDialog` (`AlertDialog` M3 dengan `OutlinedTextField` `shape = small` untuk `Nama lengkap`, `NIM`, `Program studi`, dan `Email (opsional)`).
   - Validasi: `fullName.trim().length >= 2`, `nim.trim().length >= 3`, `studyProgram.trim().length >= 2`.
   - Setelah tersimpan, perubahan langsung terefleksi di `DashboardScreen` (subjudul TopBar), `ProjectSetupScreen`, pesan WhatsApp, dan hasil ekspor `LocalPdfGenerator`.
2. **Edit & Hapus Profil di `AuthScreen`:**
   - Pada daftar profil mahasiswa di [AuthScreen.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/AuthScreen.kt#L201-L252), setiap baris profil tetap memiliki aksi utama tap baris untuk masuk, ditambah tombol ikon aksi ringan di sebelah kanan (atau ikon menu `MoreVert` dengan opsi `Ubah profil` & `Hapus profil` agar baris tetap bersih dan bebas klaster ikon sempit).
   - Menghapus profil wajib melewati `ConfirmDeleteDialog` yang menyatakan secara eksplisit bahwa **seluruh proyek TA, dosen pembimbing, sesi bimbingan, revisi, dan pustaka pada profil tersebut akan ikut terhapus permanen**.
   - Jika profil yang sedang aktif dihapus, sesi aktif dibersihkan (`TokenStore`) dan aplikasi otomatis mengarahkan kembali ke `AuthScreen`.

### 5.2 Aturan Jumlah & Peran Dosen Pembimbing (Kasus Input > 2 Dosen)

**Keputusan Produk:** Aplikasi **mengunci maksimal 2 dosen pembimbing per proyek TA** dengan peran unik **`Pembimbing 1`** dan **`Pembimbing 2`**.

**Alasan:**
1. Selaras dengan [PRD-BimbinganTA.md](file:///home/fahrulm/Videos/client-project/BimbinganTA/docs/PRD-BimbinganTA.md) (Modul 1: Pembimbing 1 & Pembimbing 2) serta format standar skripsi/TA dan Kartu Kendali Bimbingan 2 pembimbing.
2. Menghindari duplikasi peran (`Pembimbing 1` ganda) yang membingungkan di filter sesi, ringkasan WhatsApp, dan kop PDF.
3. Menyelaraskan data dengan pratinjau kartu pembimbing di [ExportPdfScreen.kt](file:///home/fahrulm/Videos/client-project/BimbinganTA/android/src/main/kotlin/com/bimbinganta/android/ui/screens/ExportPdfScreen.kt#L375) yang dirancang untuk 2 kolom (`Pembimbing 1` & `Pembimbing 2`).

**Aturan Implementasi & UI/UX:**
1. **Batas di `ProjectSetupScreen`:**
   - Tombol `+ Tambah` pada seksi **Dosen Pembimbing** hanya aktif/ditampilkan saat `uiState.advisors.size < 2`.
   - Saat sudah ada 2 dosen, ganti/nonaktifkan tombol dengan indikator teks tenang di sisi kanan header (mis. `Maks. 2 pembimbing`, gaya `labelMedium`, warna `onSurfaceVariant`) agar pengguna langsung paham alasannya tanpa banner panjang.
2. **Peran Unik di `AdvisorFormDialog`:**
   - `FilterChip` peran (`Pembimbing 1`, `Pembimbing 2`) menonaktifkan (`enabled = false`) peran yang sudah dipakai oleh dosen lain. Saat menambah dosen ke-2, peran yang tersisa otomatis terpilih.
   - Validasi yang sama diberlakukan di layer data (`LocalBimbinganStore` / `InMemoryBimbinganStore`): tolak penambahan dosen jika jumlah dosen proyek sudah `>= 2` atau jika `role` sudah ada di proyek yang sama (`ApiException(400, ...)`).
3. **Proteksi Saat Menghapus Dosen Pembimbing:**
   - Karena skema SQLite memakai `FOREIGN KEY(advisor_id) REFERENCES advisors(id) ON DELETE CASCADE` pada `supervision_sessions`, menghapus dosen juga menghapus seluruh sesi bimbingan & revisi milik dosen tersebut.
   - Oleh karena itu, `ConfirmDeleteDialog` saat menghapus dosen **wajib menghitung jumlah sesi terkait** (`sessionCount`):
     - Jika `sessionCount == 0`: pesan konfirmasi standar (*"Apakah Anda yakin ingin menghapus [Nama] ([Peran])?"*).
     - Jika `sessionCount > 0`: pesan peringatan eksplisit (*"[Nama] memiliki [N] sesi bimbingan. Menghapus dosen ini akan ikut menghapus seluruh sesi dan item revisi terkait. Jika hanya salah ketik nama/NIP, gunakan tombol Edit."*).

### 5.3 Matriks Kemampuan Koreksi Data (Anti-"Terjebak Salah Ketik")

Setiap data yang diinput user harus punya jalur koreksi yang jelas dan konsisten:

| Entitas & Field | Edit | Hapus | Aturan UX Koreksi |
| :--- | :---: | :---: | :--- |
| **Mahasiswa** (`Nama`, `NIM`, `Prodi`, `Email`) | **Wajib Ada** | **Wajib Ada** | Edit dari `ProjectSetupScreen` & `AuthScreen`; hapus via `AuthScreen` dengan `ConfirmDeleteDialog`. |
| **Proyek TA** (`Judul`, `Tahun Akademik`, `Daftar Bab`) | Sudah Ada | Ikut hapus profil | Edit langsung di `ProjectSetupScreen`. Minimal 1 bab harus tersisa. |
| **Dosen Pembimbing** (`Peran`, `Nama & Gelar`, `NIP/NIDN`) | Sudah Ada | Sudah Ada (Perlu guard) | Maks. 2 dosen, peran unik (`Pembimbing 1`/`2`), dialog hapus wajib tampilkan jumlah sesi terdampak. |
| **Sesi Bimbingan** (`Pembimbing`, `Tanggal`, `Metode`, `Bab`, `Ringkasan`, `Keputusan`) | Sudah Ada | Sudah Ada | Edit/hapus dari `SessionDetailScreen` dengan konfirmasi hapus. |
| **Item Revisi** (`Bab`, `Deskripsi`, `Prioritas`, `Status`, `Catatan Progres`, `Referensi`) | Sudah Ada | Sudah Ada | Edit/hapus dari `SessionDetailScreen` & `RevisionsScreen`. |
| **Pustaka Jurnal** (`Referensi Crossref / Manual`) | Disarankan (untuk manual) / Hapus+Tambah | Sudah Ada | Jika hanya salah ketik referensi manual, boleh ditambah opsi Edit atau hapus lalu input ulang (untuk Crossref cukup hapus & simpan ulang). |

---

## 6. Checklist Kepatuhan Sebelum Merge Fitur Baru

Setiap PR/perubahan UI wajib memastikan:
1. Tidak ada warna hardcoded di luar `ui/theme/Color.kt`; tampil rapi di Light & Dark mode.
2. Semua komponen memakai token `BimbinganThemeTokens.spacing`, `MaterialTheme.shapes`, dan `BimbinganTypography` (+ `.tabularNumbers()` untuk angka/ID/tanggal).
3. Tidak ada kartu berborder bersarang dan tidak ada subtitle/banner penjelas yang redundan.
4. Seluruh target sentuh interaktif minimal `48.dp`.
5. Setiap input pengguna memiliki jalur koreksi (edit/hapus) yang aman serta pesan validasi yang jelas.
6. Lolos gerbang kualitas penuh:
   ```bash
   ./gradlew ktlintCheck :android:lintDebug :shared:test :android:testDebugUnitTest :android:assembleDebug
   ```
