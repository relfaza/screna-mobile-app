# Screna Design System (`ui/theme/`)

Satu sumber kebenaran untuk tampilan Screna dengan pendekatan **Apple-inspired minimalism** (clarity, deference, subtle depth) dan warna dominan **Deep Medical Cyan**.

## 1. Warna (`Color.kt`)
- **Primary Cyan:** Light `#08829F` (kontras 4.52:1 terhadap putih, WCAG AA) · Dark `#22D3EE` (kontras 9.4:1 terhadap `#04242E`, WCAG AAA).
- **Bright Cyan Accent (dipakai hemat):** `#22D3EE` / `#67E8F9` untuk indikator aktif, progress bar, dan aksen kecil.
- **Hero Gradient halus:** `heroGradientStart` → `heroGradientEnd` (`#0E7490` → `#0891B2` di Light; `#0E3442` → `#14485A` di Dark). Hanya untuk 1–2 elemen hero.
- **Netral:** Light background `#F5F9FA`, surface `#FFFFFF`, tint `#F0FAFC`; Dark background `#0B1319`, surface `#111C24`, tint `#122631`.
- **Semantik & Triase:** gunakan `ScrenaTheme.colors.successBg/Fg`, `warnBg/Fg`, `dangerBg/Fg/Solid`, `infoBg/Fg`, serta `triageSurfaceColors(code)` dan `triageBadgeColor(code)`. Jangan hardcode `Color(0x...)` di layar.

## 2. Tipografi (`Typography.kt`)
- Font lokal **Plus Jakarta Sans** (4 weight: Regular 400, Medium 500, SemiBold 600, Bold 700 di `res/font/`).
- Akses lewat `MaterialTheme.typography.*` atau `ScrenaTheme.textScale.*`:
  - `largeTitle` (30sp Bold) — judul besar halaman utama (collapsing)
  - `title1` (24sp Bold) / `title2` (20sp SemiBold) / `title3` (18sp SemiBold)
  - `headline` (16sp SemiBold) — judul kartu & bagian
  - `body` (16sp Regular) / `callout` (15sp Regular) — teks utama
  - `subheadline` (14sp Medium) / `footnote` (13sp Regular) — teks sekunder
  - `caption1` (12sp Medium) / `caption2` (11sp SemiBold) — badge, metadata, label tab

## 3. Spacing, Radius, Elevation, Icon, Motion (`DesignTokens.kt`)
- **Spacing (`ScrenaTheme.spacing`):** grid 4/8dp (`xxs=4`, `xs=8`, `sm=12`, `md=16`, `lg=20`, `xl=24`, `xxl=32`, `screenHorizontal=20`, `sectionGap=24`, `cardPadding=18`, `buttonHeight=52`, `minTouchTarget=48`).
- **Radius (`ScrenaTheme.radius` / `MaterialTheme.shapes`):** kartu `18.dp`, hero `22.dp`, tombol & input `14.dp`, dialog `24.dp`, bottom sheet `26.dp`, chip `pill`.
- **Elevation (`ScrenaTheme.elevation`):** `none=0`, `subtle=1`, `card=2`, `floating=6`, `modal=12`.
- **Ikon (`ScrenaTheme.iconSize`):** pakai `Icons.Outlined.*` secara seragam (`xs=16`, `sm=18`, `md=22`, `lg=26`, `xl=32`, `hero=44`).
- **Motion (`ScrenaTheme.motion`):** durasi `160/240/300ms` dengan `standardEasing` lembut; selalu hormati `rememberReducedMotion()`.
