# Arsitektur freespace

## Modul

| Modul | Tanggung jawab |
| --- | --- |
| `app` | Aplikasi utama 64-bit: UI Jetpack Compose, state, repository |
| `support32` | APK pendamping host clone 32-bit (`armeabi-v7a`) |
| `core-engine` | Model domain, deteksi ABI, kontrak `VirtualEngine`, implementasi BlackBox, installer microG |
| `Bcore` / `black-reflection` / `compiler` | Engine virtualisasi BlackBox (vendored, lihat `docs/ENGINE.md`) |

## Struktur paket `app`

```
app.freespace
├── MainActivity.kt          entry point tipis
├── ui
│   ├── FreespaceApp.kt      kerangka: top bar, tab bawah, snackbar
│   ├── theme/Theme.kt       design system (warna, bentuk, tipografi)
│   ├── components/          komponen bersama (header gradien, ikon app, chip ABI, empty state)
│   ├── home/HomeScreen.kt   beranda: ringkasan, status perangkat, clone space aktif
│   ├── spaces/SpacesScreen.kt  daftar space, mode Google, konfigurasi microG, clone
│   └── apps/AppsScreen.kt   daftar aplikasi host + pencarian + clone
├── state/FreespaceState.kt  satu sumber kebenaran UI; semua operasi engine di IO dispatcher
└── data
    ├── SpaceRepository.kt   persistensi space & konfigurasi microG
    └── InstalledAppsRepository.kt  daftar aplikasi host, deteksi ABI, cache ikon
```

## Alur data

```
UI (Compose) → FreespaceState → VirtualEngine (BlackBoxEngine) → Bcore
                    ↕
            SpaceRepository (persistensi)
```

- UI tidak menyentuh engine langsung; semua lewat `FreespaceState`.
- Operasi berat (install/launch clone, unduh microG, baca daftar aplikasi)
  berjalan di IO dispatcher agar UI tetap mulus.
- Setiap space = satu user virtual BlackBox (`Space.userId`).

## Design system

Modern & chill: palet slate gelap dengan aksen mint/violet, sudut membulat
besar (20–36dp), header gradien, kartu lembut, tab bawah tiga tujuan
(Beranda, Space, Aplikasi), pesan lewat snackbar, dan empty state yang
menjelaskan langkah berikutnya. Tema mengikuti mode gelap/terang sistem.
