# DESIGN.md - Standar Desain Permanen Screna (Apple HIG + Liquid Glass)

Dokumen ini adalah acuan visual dan interaksi permanen untuk seluruh layar aplikasi kesehatan **Screna** (Android Jetpack Compose dan portal web pendamping). Setiap layar baru, komponen bersama, maupun perbaikan tampilan wajib mematuhi seluruh spesifikasi di dokumen ini.

---

## 1. Sistem Warna Apple HIG (Light Mode & Dark Mode)

Seluruh warna wajib diambil melalui token tema (`ScrenaTheme.colors` / `MaterialTheme.colorScheme`).

### 1.1 Palet Utama

| Peran Token | Light Mode | Dark Mode | Penggunaan |
| --- | --- | --- | --- |
| `background` | `#F2F2F7` | `#000000` | Kanvas utama (iOS System Grouped Background / OLED Dark) |
| `surface` (Card) | `#FFFFFF` | `#1C1C1E` | Kartu utama, Bento grid, input, modal |
| `surfaceSubTile` | `#F2F4F8` | `#242426` | Sub-tile info sejajar, mini-stat, chip pasif |
| `heroHeader` | `#0EA5E9` ke `#0284C7` | `#0C2D4D` ke `#071C33` | Header utama Beranda, Splash, Onboarding |
| `primary` | `#0284C7` | `#38BDF8` | Aksi primer, link, progress, indikator aktif |
| `heroCta` | `#FFFFFF` (teks `#0369A1`) | `#FFFFFF` (teks `#0369A1`) | Tombol pill elegan pada Hero Beranda |
| `hairline` | `#E5E5EA` | `#2C2C2E` | Garis pemisah tipis dan border halus |
| `textPrimary` | `#111827` | `#F5F5F7` | Judul utama dan teks inti |
| `textSecondary` | `#525866` | `#A1A1AA` | Deskripsi, subjudul, label sekunder |
| `textTertiary` | `#6E7582` | `#8E8E93` | Metadata, tanggal, label pasif |

### 1.2 Warna Klinis & Triase (Terkunci)

- **T1 Gawat Darurat / IGD:** `#C62828` (Light) / `#DC2626` (Dark), teks `#B91C1C` / `#FCA5A5`.
- **T2 Konsultasi Dokter:** `#B45309` (Light) / `#FBBF24` (Dark).
- **T3 Perawatan Mandiri:** `#047857` (Light) / `#34D399` (Dark).
- **Hotspot Anatomi 3D Aktif:** merah-oranye klinis lembut (`#F97316` ke `#EF4444`); normal memakai biru langit (`#0EA5E9` / `#38BDF8`).

---

## 2. Apple Liquid Glass Floating Navigation Bar & Layout Clearance

1. **Bottom Content Padding Wajib (`>= 130dp`):** seluruh kontainer scroll (Beranda, Riwayat, Faskes, Edukasi, Profil, dan alur Skrining) wajib memiliki `paddingBottom` minimal `130dp` (`LocalBottomDockClearance = 136dp` + inset navigation bar sistem) agar kartu atau teks terbawah tidak pernah terpotong di bawah menu bar.
2. **Material Apple Liquid Glass (`ScrenaChrome.kt`):**
   - Kapsul oval penuh melayang `16dp` dari tepi bawah layar (di atas inset sistem) tanpa kotak pembatas.
   - Real-time GPU frosted backdrop blur (API 31+, `BlurEffect`) atas konten scrollable di belakangnya; fallback kaca buram translusen pada API 26-30.
   - Hairline border `1dp`: `rgba(255,255,255,0.5)` di Light Mode, `rgba(255,255,255,0.14)` di Dark Mode.
   - Indikator aktif berbentuk pil mulus dengan transisi warna & opacity halus serta spring scale `0.97`.

---

## 3. Tipografi, Sudut, & Interaksi

- **Tipografi SF Pro Style:** `Plus Jakarta Sans` (offline lokal 4 weight) dengan tracking rapat `-0.6sp` untuk `largeTitle` dan `title1`, rasio kontras normal minimal `4.5:1`.
- **Sudut Membulat Konsisten:** `22dp` kartu besar, `16dp` kartu grid/sub-tile/input, `pill` (`999dp`) untuk tombol, search bar, badge, segmented control, dan Floating Dock.
- **Animasi Tekan Spring:** seluruh kartu dan tombol interaktif menggunakan `scale = 0.97` dengan spring animation (`pressSpring`), selalu menghormati `rememberReducedMotion()`.
- **Shadow & Border:** ambient shadow tipis di Light Mode + border halus `#E5E5EA`; nol shadow berat di Dark Mode + border tipis `#2C2C2E`.

---

## 4. Standar Visual Anatomi 3D Modern (Langkah 1/4 & 3/4)

- Dilarang memakai gambar otot/daging mentah maupun kotak siluet datar pucat.
- Gunakan komponen `ClinicalAnatomy3D.kt` bergaya 3D matte/translucent ala Apple VisionOS / iOS Health dengan pencahayaan studio lembut bernuansa biru-perak klinis (adaptif Light & Dark Mode) dan kontrak hotspot modular siap 3D `.glb`.
- **Hotspot Interaktif 3D:** pin berdenyut lembut (biru langit normal, merah-oranye saat aktif), garis penunjuk *callout* rapi, dan sinkronisasi dua arah dengan kartu/chip di bawahnya.
- **Navigasi Skrining ala iOS:** tombol kembali bundar kaca (`ScrenaGlassCircleButton`) di kiri atas, badge langkah di tengah, tombol tutup bundar kaca di kanan atas, sejajar progress bar tipis; di bawah cukup 1 tombol pill utama.

---

## 5. ATURAN TEKS MUTLAK (Copywriting UI)

1. Dilarang keras menggunakan karakter em dash atau en dash di seluruh copywriting UI, label, edukasi, PDF, maupun pesan error.
2. Gunakan koma (`,`), titik (`.`), titik tengah (`·`), atau tanda hubung biasa (`-`).
3. Seluruh hasil skrining berlabel **"Ini bukan diagnosis"** dan tidak pernah merekomendasikan obat atau dosis.
