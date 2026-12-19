# Healio Android (Kotlin + Jetpack Compose)

Aplikasi **pasien** Healio: skrining awal gangguan pencernaan dengan mesin inferensi forward chaining yang
identik dengan versi web (`shared/forwardChainingEngine.ts`). Skrining berjalan tanpa internet;
riwayat dan berbagi hasil ke dokter tersimpan di akun pasien di server Healio. Web hanya untuk admin dan pakar.

## Toolchain

| Komponen | Versi |
|---|---|
| Gradle (wrapper) | 9.6.0 |
| Android Gradle Plugin | 9.4.0 (Kotlin bawaan AGP 9; jangan melebihi versi yang dikenal Android Studio) |
| Kotlin / Compose compiler | 2.3.20 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 |
| JDK | 17+ (JBR Android Studio) |

`gradle.properties` mematikan unduhan SDK otomatis — butuh platform `android-36` dan build-tools `36.0.0` terpasang.

## Struktur

```
app/src/main/java/com/example/healio/
├─ domain/engine/ForwardChainingEngine.kt   # port mesin inferensi (CNF, prioritas, early-stop red flag)
├─ domain/model/Models.kt, domain/Complaints.kt
├─ data/KnowledgeBaseRepository.kt          # KB bawaan (assets) + sinkronisasi server + pemeriksaan keselamatan
├─ data/KbSync.kt (WorkManager)             # sinkronisasi KB otomatis tiap 12 jam + saat aplikasi dibuka (>6 jam)
├─ data/AuthRepository.kt (DataStore)       # sesi pasien: token akses + refresh berotasi, OTP, lupa sandi
├─ data/SecureCipher.kt (Android Keystore)  # enkripsi AES-GCM token & profil sebelum disimpan
├─ data/ScreeningRepository.kt              # riwayat, simpan, hapus, berbagi ke dokter (server)
├─ data/remote/HealioApi.kt (Retrofit)      # DTO + HealioClient (pesan galat, galat per kolom, waktu tunggu)
├─ reminder/Reminders.kt (WorkManager)      # pengingat cek ulang T2 12 jam, T3 24 jam
├─ ui/start/StartScreens.kt                 # splash, onboarding 3 slide, disclaimer awal
└─ ui/ (Compose)                            # masuk/daftar/OTP/lupa sandi, beranda, skrining, riwayat, berbagi, akun
```

Basis pengetahuan bawaan dibaca langsung dari folder `kb/` (lihat `sourceSets` di `app/build.gradle.kts`),
jadi web dan Android memakai satu sumber yang sama.

## Build & uji

```bash
./gradlew :app:testDebugUnitTest   # paritas mesin Kotlin vs TypeScript pada 49 kasus + ambang keselamatan
./gradlew :app:assembleDebug
```

Tes paritas membaca `kb/regression_cases.json`. Bila aturan/vinyet di web berubah, ekspor ulang:
jalankan `npm run export:cases` di proyek web.

## Alur masuk pasien

1. **Splash (±2 detik)**: cek koneksi dan baca token di Secure Storage (Keystore). Token akses masih berlaku
   atau refresh berhasil → Beranda. Refresh ditolak server → token lokal dihapus, wajib masuk ulang. Tanpa
   koneksi, sesi tersimpan tetap dipakai (skrining berjalan offline).
2. **Pertama kali dibuka**: onboarding 3 slide (Lewati/Lanjut) → disclaimer awal (centang "Healio bukan
   pengganti dokter") → halaman Masuk/Daftar.
3. **Masuk** dengan email *atau* nomor HP + kata sandi (`POST /api/auth/login`, `aplikasi: "android"`).
   5 kali gagal dalam 15 menit → terkunci 15 menit (hitung mundur di layar). Kredensial salah atau akun
   nonaktif → pesan generik. Akun dokter/admin → 403, diarahkan ke portal web. Berhasil → token akses
   (30 menit) + refresh token (30 hari, dirotasi; pemakaian ulang token lama mencabut semua sesi), log audit.
4. **Lupa kata sandi**: email/HP → OTP ke email akun (berlaku 10 menit, sekali pakai, kirim ulang berjeda
   60 detik) + sandi baru → hash baru disimpan dan semua sesi lama dicabut → kembali ke layar masuk.
5. **Daftar**: nama, email, nomor HP (opsional), tanggal lahir, jenis kelamin, sandi + konfirmasi, centang
   kebijakan privasi & disclaimer → galat per kolom bila tidak valid → OTP ke email → akun pasien dibuat,
   waktu persetujuan dicatat (UU PDP) + log audit → langsung masuk ke Beranda.
6. Panggilan API memakai token akses; bila server menjawab 401, aplikasi menyegarkan token sekali lalu
   mengulang. Refresh ditolak → keluar otomatis dan pengingat dimatikan. Keluar mencabut refresh token di server.

> Belum ada layanan email/SMS. Server mode pengembangan menyertakan kode OTP di respons (`kodeUji`, tampil
> di aplikasi sebagai "Mode pengembangan") dan mencatatnya di log server. Matikan dengan `NODE_ENV=production`
> atau `HEALIO_OTP_DEV=0` setelah layanan pengiriman tersedia.

## Alur pasien setelah masuk

1. Persetujuan "bukan alat diagnosis" tercatat di server sejak daftar; akun lama dicatat otomatis dari
   disclaimer awal (`POST /api/users/me/consent`).
2. Pengaturan alamat server ada di halaman Masuk/Daftar (sebelum masuk).
3. Skrining: tanda bahaya → konteks → gejala → triase T1/T2/T3 + edukasi (offline).
4. **Simpan ke riwayat** dengan persetujuan per hasil. Server menilai ulang dengan KB terbit; bila hasil
   berbeda (KB perangkat tertinggal), hasil server yang ditampilkan dan KB disinkronkan.
5. **Berbagi ke dokter** dari detail riwayat: pilih dokter terverifikasi atau bagikan kode `HLO-…`,
   pilih data (jawaban, jejak penalaran, konteks), lama akses 1/3/7 hari, persetujuan eksplisit. Pasien
   melihat berapa kali dibuka, catatan dokter, dan dapat mencabut akses.

Akun demo: `dina@healio.id` (HP `0813000004`) / `budi@healio.id` (HP `0813000005`), kata sandi `Healio123!`.

## Sinkronisasi basis pengetahuan

Otomatis saat aplikasi dibuka (bila terakhir > 6 jam) dan di latar belakang tiap 12 jam; manual lewat
Akun → **Periksa pembaruan sekarang**. Aplikasi memeriksa `kb/version.json`,
mengunduh `kb/knowledge_base.json` bila versinya lebih baru, dan **hanya memakainya bila setiap tanda bahaya
tunggal (G17–G20) menghasilkan T1** di perangkat. Bila gagal, aplikasi tetap memakai KB offline.

- Emulator: `http://10.0.2.2:3000/` (bawaan)
- Perangkat fisik: `http://<IP-komputer>:3000/` — HTTP tanpa TLS hanya diizinkan pada build **debug**
  (`src/debug/res/xml/network_security_config.xml`); build rilis mewajibkan HTTPS kecuali host emulator.

## Catatan

- Versi 3.0.0 menggantikan riwayat lokal (Room) dengan riwayat di server; riwayat lama di perangkat versi 2.x tidak
  dipindahkan.
- Cadangan otomatis Android dimatikan (`allowBackup=false`) agar token masuk tidak ikut tersalin.
