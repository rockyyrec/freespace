# Riset Awal freespace

Tanggal: 25 Desember 2026

## Tujuan

freespace adalah aplikasi Android mirip Parallel Space:

- Clone aplikasi dan menjalankan beberapa akun/instans dalam *space* terpisah.
- Mendukung aplikasi 32-bit (`armeabi-v7a`) dan 64-bit (`arm64-v8a`).
- Menyertakan microG agar konfigurasi Google / Play Services dapat diatur per space.
- UI dibangun dengan Kotlin + Jetpack Compose.

## Temuan utama

### 1. Engine virtualisasi: jangan bangun dari nol

Kandidat utama adalah BlackBox / NewBlackbox (Apache License 2.0), engine
virtualisasi yang dapat clone dan menjalankan aplikasi virtual di Android tanpa
menginstall APK ke sistem dan tanpa root, dengan klaim dukungan Android
5.0–14+ dan arsitektur ARM64/ARMv7/x86.

Cara kerjanya: aplikasi clone berjalan di proses stub milik host, tetapi
merasa dirinya terinstall normal. Panggilan ke framework Android dicegat,
parameternya diterjemahkan ke identitas host, lalu responsnya diterjemahkan
balik agar aplikasi virtual merasa berjalan seperti aplikasi biasa.

Implikasi: pekerjaan freespace difokuskan pada UI Compose, manajemen space,
integrasi microG, dan pemeliharaan kompatibilitas — bukan menulis ulang
virtualisasi Android dari awal.

> Status integrasi: engine pihak ketiga belum dimasukkan ke repo ini.
> Integrasi dilakukan setelah peninjauan kode dan persetujuan pemilik project,
> karena engine virtualisasi menjalankan kode aplikasi lain di dalam proses
> host dan memakai hidden API Android.

### 2. 32-bit + 64-bit membutuhkan dua APK

Satu proses Android hanya dapat berjalan dalam satu ABI. Karena itu aplikasi
32-bit dan 64-bit tidak dapat dicampur dalam satu proses host.

Pola yang dipakai Parallel Space dan akan diikuti freespace:

- `app` — aplikasi utama 64-bit (`arm64-v8a`).
- `support32` — APK pendamping 32-bit (`armeabi-v7a`) untuk menjalankan
  clone aplikasi 32-bit.

Catatan penting: pada perangkat yang sudah *64-bit only* (tidak menyediakan
library sistem 32-bit), aplikasi 32-bit tetap tidak dapat berjalan native
meski APK pendamping tersedia. Perangkat seperti itu membutuhkan lapisan
translasi/emulasi yang jauh lebih berat. freespace mendeteksi kemampuan ini
lewat `Build.SUPPORTED_32_BIT_ABIS` / `Build.SUPPORTED_64_BIT_ABIS` dan
menampilkannya ke pengguna.

Dukungan split APK (App Bundle) wajib: aplikasi modern menyimpan native
library di `split_config.<abi>.apk`, bukan di base APK. Engine harus
mengimpor base + semua split (abi/dpi/bahasa) dan mengekstrak native library
dari tiap split.

### 3. microG per space

microG GmsCore adalah implementasi open source (Apache License 2.0) pengganti
Google Play Services. Pada instalasi sistem biasa, microG membutuhkan
*signature spoofing* dari ROM agar dapat menyamar sebagai Play Services resmi
(`com.google.android.gms`).

Hipotesis desain freespace: di dalam container, host mengendalikan jawaban
PackageManager virtual, sehingga spoofing dapat dilakukan di dalam space saja
— tanpa root dan tanpa custom ROM. Hipotesis ini harus dibuktikan pada tahap
integrasi engine.

Setiap space memilih mode Google sendiri:

| Mode | Perilaku |
| --- | --- |
| microG | GmsCore (+ Companion/GsfProxy bila perlu) berjalan sebagai aplikasi virtual di dalam space; akun dan konfigurasi terpisah per space. |
| Play Services asli | Clone memakai Google Play Services milik host; kompatibilitas terbaik, akun berbagi dengan host. |
| Tanpa Google | Tidak ada layanan Google di dalam space. |

Konfigurasi microG yang dapat diatur per space:

- Akun Google (login terpisah per space).
- Push notification (FCM).
- Lokasi (UnifiedNlp).
- Registrasi perangkat / check-in.
- Self-check microG.

Batasan yang harus disampaikan jujur:

- microG masih berstatus alpha dan cakupan API-nya belum lengkap.
- Aplikasi yang memeriksa Play Integrity / SafetyNet (mis. banking)
  kemungkinan besar menolak berjalan di dalam sandbox virtualisasi.
- Google Sign-In lewat microG masih eksperimental untuk sebagian aplikasi.

### 4. Risiko

- Engine virtualisasi bergantung pada hidden API, sehingga
  `targetSdkVersion` umumnya dipin rendah (mis. 28) demi kompatibilitas.
  Konsekuensinya, publikasi ke Google Play yang mensyaratkan target SDK
  terbaru menjadi sulit; distribusi awal lewat APK/GitHub Releases.
- Setiap versi Android baru berpotensi merusak engine dan membutuhkan
  penyesuaian.
- WebView, notifikasi, permission proxy, scoped storage, dan deteksi
  virtualisasi oleh aplikasi target adalah area kompatibilitas yang harus
  diuji per aplikasi.

## Tahapan implementasi

1. Fondasi aplikasi Kotlin + Jetpack Compose: space, daftar clone, deteksi
   ABI perangkat dan aplikasi, konfigurasi microG per space, modul
   pendamping 32-bit, CI build. *(tahap ini)*
2. Integrasi engine virtualisasi (setelah peninjauan + persetujuan):
   clone aplikasi terinstall, import APK/split, menjalankan clone 64-bit.
3. Clone 32-bit lewat APK pendamping pada perangkat yang mendukung ABI
   32-bit.
4. microG sebagai aplikasi virtual per space + signature spoofing virtual.
5. Notifikasi, shortcut launcher, backup/restore space.

## Sumber

- BlackBox / NewBlackbox: https://github.com/ALEX5402/NewBlackbox
- Android-BlackBox (asli): https://github.com/gmh5225/Android-BlackBox
- microG GmsCore: https://github.com/microg/GmsCore
- microG wiki: https://github.com/microg/GmsCore/wiki
- Android ABI: https://developer.android.com/ndk/guides/abis
- Parallel Space 32bit Support:
  https://play.google.com/store/apps/details?id=com.lbe.parallel.intl.arm32
