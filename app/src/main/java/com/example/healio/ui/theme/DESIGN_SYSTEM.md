# Screna Design System (`ui/theme/`)

Ringkasan implementasi teknis dari [DESIGN.md](../../../../../../DESIGN.md) untuk lapisan Jetpack Compose Screna.

## 1. Warna (`Color.kt`)
- **Light Mode:** background `#F5F7FA`, card `#FFFFFF`, sub-tile `#EEF3F9`, header hero `#2997FF` ke `#4CAEFF`, primary `#147CE5` (WCAG AA >= 4.5:1), CTA Obsidian `#14181F`.
- **Dark Mode:** background `#0B0F17`, card `#151C28`, sub-tile `#1C2536`, header hero `#16335B` ke `#1E4376`, primary `#58AEFF` (WCAG AAA), CTA `#F5F7FA`.
- **Apple Liquid Glass (`ScrenaChrome.kt`):** real-time GPU backdrop blur (API 31+), hairline border `1dp` (putih 45% Light Mode, putih 12% Dark Mode), kapsul oval penuh tanpa kotak pembatas.
- **Triase Klinis (Terkunci):** T1 `#C62828`, T2 `#B45309`, T3 `#047857`.

## 2. Tipografi & Bentuk (`Typography.kt`, `DesignTokens.kt`)
- Font lokal **Plus Jakarta Sans** (4 weight, offline), tracking rapat `-0.5sp` untuk `largeTitle` dan `title1`.
- Sudut membulat: `24dp` kartu besar, `16dp` kartu grid/sub-tile/input, `pill` untuk tombol utama, search bar, chip, badge, dan Floating Dock.
- Animasi tekan `pressScale = 0.97f` (`150ms`), menghormati `rememberReducedMotion()`.
- Bottom clearance minimal `110dp` (`LocalBottomDockClearance = 116dp`) di setiap layar scrollable tab utama.
- Aturan teks mutlak: dilarang menggunakan em dash atau en dash di seluruh teks UI.
