# screna mobile app

Healio Android (Kotlin + Jetpack Compose).

Aplikasi skrining awal gangguan pencernaan yang **bekerja penuh secara offline**, dengan mesin inferensi
forward chaining yang identik dengan versi web (repo screna-pwa, `shared/forwardChainingEngine.ts`).

## Toolchain

| Komponen | Versi |
|---|---|
| Gradle (wrapper) | 9.6.0 |
| Android Gradle Plugin | 9.5.3 (Kotlin bawaan AGP 9) |
| Kotlin / Compose compiler | 2.3.20 |
| KSP / Room | 2.3.16 / 2.8.4 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 |
| JDK | 17+ (JBR Android Studio) |

`gradle.properties` mematikan unduhan SDK otomatis — butuh platform `android-36` dan build-tools `36.0.0` terpasang.

## Struktur

```
app/src/main/java/com/example/healio/
├─ domain/engine/ForwardChainingEngine.kt   # port mesin inferensi (CNF, prioritas, early-stop red flag)
├─ domain/model/Models.kt, domain/Complaints.kt
├─ data/KnowledgeBaseRepository.kt          # KB bawaan (assets) + sinkronisasi server + pemeriksaan keselamatan
├─ data/local/HealioDatabase.kt (Room)      # riwayat skrining di perangkat (dengan persetujuan)
├─ data/SettingsRepository.kt (DataStore), data/remote/HealioApi.kt (Retrofit)
├─ reminder/Reminders.kt (WorkManager)      # pengingat cek ulang T2 12 jam, T3 24 jam
└─ ui/ (Compose)                            # beranda, skrining, hasil, riwayat, pengaturan
```

Basis pengetahuan bawaan dibaca langsung dari folder `kb/` (lihat `sourceSets` di `app/build.gradle.kts`),
sama persis dengan folder `kb/` di repo web ([screna-pwa](https://github.com/relfaza/screna-pwa)). Bila KB diubah, salin perubahan yang sama ke kedua repo.

## Build & uji

```bash
./gradlew :app:testDebugUnitTest   # paritas mesin Kotlin vs TypeScript pada 49 kasus + ambang keselamatan
./gradlew :app:assembleDebug
```

Tes paritas membaca `kb/regression_cases.json`. Bila aturan/vinyet di web berubah, jalankan `npm run export:cases` di repo web
lalu salin `kb/regression_cases.json` hasilnya ke repo ini.

## Sinkronisasi basis pengetahuan

Pengaturan → *Alamat server Healio* → **Sinkronkan sekarang**. Aplikasi memeriksa `kb/version.json`,
mengunduh `kb/knowledge_base.json` bila versinya lebih baru, dan **hanya memakainya bila setiap tanda bahaya
tunggal (G17–G20) menghasilkan T1** di perangkat. Bila gagal, aplikasi tetap memakai KB offline.

- Emulator: `http://10.0.2.2:3000/` (bawaan)
- Perangkat fisik: `http://<IP-komputer>:3000/` — HTTP tanpa TLS hanya diizinkan pada build **debug**
  (`src/debug/res/xml/network_security_config.xml`); build rilis mewajibkan HTTPS kecuali host emulator.

## Cakupan Android saat ini

Skrining offline, hasil + penjelasan aturan, riwayat lokal (simpan/hapus), pengingat cek ulang, sinkronisasi KB.
Fitur berbasis akun (login, berbagi hasil ke dokter, tata kelola KB) tersedia di aplikasi web.
