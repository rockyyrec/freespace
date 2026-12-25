# freespace

Aplikasi Android mirip Parallel Space untuk clone aplikasi dalam *space*
terpisah, dengan dukungan aplikasi 32-bit dan 64-bit serta microG untuk
mengatur konfigurasi Google / Play Services per space.

UI dibangun dengan **Kotlin + Jetpack Compose**.

## Status

Status saat ini (v0.2.0):

- ✅ Aplikasi utama 64-bit (`app`, `arm64-v8a`) dengan Jetpack Compose
- ✅ APK pendamping 32-bit (`support32`, `armeabi-v7a`)
- ✅ Manajemen space dan daftar clone per space
- ✅ Deteksi ABI perangkat dan arsitektur aplikasi (32/64-bit/universal,
  termasuk split APK)
- ✅ Konfigurasi Google per space: microG / Play Services asli / tanpa Google
- ✅ Pengaturan microG per space: akun, push (FCM), lokasi, registrasi perangkat
- ✅ CI GitHub Actions membangun kedua APK
- ✅ Engine virtualisasi BlackBox terintegrasi: clone dapat diinstall dan
  dijalankan per space (lihat [docs/ENGINE.md](docs/ENGINE.md))
- ✅ microG sebagai aplikasi virtual per space (diunduh dari rilis resmi
  microG, terverifikasi SHA-256), Play Services asli, atau tanpa Google

Dokumen: [riset](docs/RESEARCH.md) • [arsitektur](docs/ARCHITECTURE.md) • [engine](docs/ENGINE.md)

## Struktur project

| Modul | Isi |
| --- | --- |
| `app` | Aplikasi utama freespace 64-bit (Compose UI) |
| `support32` | APK pendamping host clone 32-bit |
| `core-engine` | Model space/clone/microG, deteksi ABI, kontrak `VirtualEngine` |

## Build

Build berjalan otomatis di GitHub Actions pada setiap push ke `main`
(workflow **Android CI**), menghasilkan artifact `freespace-apks` berisi APK
utama dan APK pendamping 32-bit.

Build lokal membutuhkan JDK 17 dan Android SDK 35:

```bash
gradle :app:assembleDebug :support32:assembleDebug
```

## Catatan

- Pada perangkat *64-bit only*, aplikasi 32-bit tidak dapat berjalan native;
  freespace menampilkan kemampuan ABI perangkat di layar utama.
- Aplikasi yang memeriksa Play Integrity/SafetyNet (mis. banking)
  kemungkinan menolak berjalan di dalam sandbox virtualisasi.
