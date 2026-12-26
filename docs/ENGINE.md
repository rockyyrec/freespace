# Engine Virtualisasi freespace

## Basis

Engine clone freespace memakai **BlackBox** dari project
[ALEX5402/NewBlackbox](https://github.com/ALEX5402/NewBlackbox)
(commit `89b5983`), yang merupakan kelanjutan dari Android-BlackBox /
VirtualApp. Lisensi: Apache License 2.0 (lihat `LICENSE-BlackBox`).

Modul yang di-vendor ke repo ini:

| Modul | Isi |
| --- | --- |
| `Bcore` | Engine virtualisasi (Java + native C++), stub activity/service, PackageManager/ActivityManager virtual |
| `black-reflection` | Akses hidden API Android |
| `compiler` | Annotation processor untuk black-reflection |

UI freespace tidak bergantung langsung pada BlackBox: semua akses engine
lewat kontrak `VirtualEngine` di `core-engine`, diimplementasikan oleh
`BlackBoxEngine`.

## Pemetaan space

Setiap space freespace = satu user virtual BlackBox (`Space.userId`).
Clone diinstall dengan `installPackageAsUser(package, userId)` dan
dijalankan dengan `launchApk(package, userId)`, sehingga data, akun, dan
layanan Google terisolasi per space.

Aplikasi utama (`app`, arm64-v8a) menjadi host clone 64-bit; APK
pendamping (`support32`, armeabi-v7a) menjadi host clone 32-bit, karena
satu proses Android hanya dapat berjalan dalam satu ABI.

## Mode Google per space

- **Play Services asli** — `installGms(userId)` meng-clone Google Play
  Services + Play Store dari host ke dalam space.
- **microG** — `MicroGInstaller` mengunduh APK resmi microG
  (GmsCore + Companion, versi dipin dan diverifikasi SHA-256) dari rilis
  [microg/GmsCore](https://github.com/microg/GmsCore/releases), lalu
  menginstallnya sebagai aplikasi virtual `com.google.android.gms` dan
  `com.android.vending` di dalam space. Signature spoofing terjadi di
  dalam container: PackageManager virtual BlackBox mengembalikan signature
  paket host untuk paket yang sama, sehingga aplikasi clone melihat microG
  seolah Play Services resmi — tanpa root dan tanpa custom ROM, selama
  perangkat host memiliki Play Services.
- **Tanpa Google** — layanan Google dihapus dari space.

Konfigurasi microG (akun, push/FCM, lokasi, registrasi perangkat) diatur
dari aplikasi pengaturan microG di dalam space (tombol
**Pengaturan microG**), terpisah untuk tiap space.

## Modifikasi dari upstream

1. `ClientConfiguration.getLogSenderChatId()` dikosongkan dan freespace
   meng-override-nya dengan string kosong: engine upstream dapat mengirim
   logcat crash ke server pihak ketiga; freespace **tidak** mengirim log
   ke mana pun.
2. `Bcore` dikompilasi dengan Java 17 (upstream: 21) agar selaras dengan
   toolchain freespace.
3. Workflow CI upstream tidak ikut disalin.

## Batasan yang diketahui

- Aplikasi yang memeriksa Play Integrity/SafetyNet (mis. banking)
  kemungkinan menolak berjalan di sandbox.
- microG masih alpha; sebagian API Google belum terimplementasi dan
  Google Sign-In bersifat eksperimental untuk sebagian aplikasi.
- Di perangkat 64-bit only, clone 32-bit tidak dapat berjalan native.
- `targetSdkVersion` dipin 28 demi kompatibilitas hidden API engine.


## Permission dan deteksi risk app

Manifest upstream BlackBox mendeklarasikan 323 permission (termasuk SMS,
REQUEST_INSTALL_PACKAGES, dan permission vendor), yang membuat freespace
terdeteksi sebagai risk app. Daftar itu dipangkas menjadi 28 permission
yang benar-benar dibutuhkan freespace dan clone pada umumnya. Konsekuensi:
clone yang membutuhkan permission di luar daftar (mis. SMS atau telepon)
tidak akan mendapatkannya. Selain itu freespace tidak lagi memakai
QUERY_ALL_PACKAGES dan build CI menghasilkan APK release bertanda tangan
kunci resmi, bukan debug key.

## Catatan microG Companion dan sesi clone

Di mode microG, `com.android.vending` di dalam clone adalah microG
Companion (FakeStore). Karena PackageManager virtual mengembalikan
signature host untuk `com.google.android.gms`, Companion mengira microG
Services belum terinstall dan menolak dibuka standalone. Karena itu Play
Store dan Play Services tidak ditawarkan untuk di-clone; keduanya dikelola
mode Google, dan pengaturan microG dibuka lewat menu clone.

LauncherActivity splash bawaan BlackBox dimatikan
(`isEnableLauncherActivity() = false`) agar membuka clone yang sudah
berjalan melanjutkan task/sesi sebelumnya, bukan membuka sesi baru yang
stuck di splash screen.

## Meta Services

Clone aplikasi keluarga Meta (Facebook, Messenger, Instagram, Threads,
WhatsApp, dan lainnya) ikut menerima Meta Services
(`com.facebook.services`), Meta App Manager (`com.facebook.appmanager`),
dan Meta App Installer (`com.facebook.system`) dari host, bila perangkat
memilikinya (preinstall OEM). Pengaturan ini dapat dimatikan di
Pengaturan > Meta Services. Perangkat tanpa ketiganya (misalnya Pixel)
tetap menjalankan clone aplikasi Meta tanpa layanan tersebut.

## Install APK dari file dan Android lebih baru

Aplikasi dapat diinstall langsung ke freespace dari file APK (base +
split) lewat Tambah aplikasi > Install dari file APK, tanpa harus
terinstall di host. Installer virtual tidak menolak APK berdasarkan
minSdk, sehingga aplikasi yang meminta Android lebih baru dari perangkat
(misalnya minSdk Android 10 di HP Android 9) tetap bisa diinstall dan
dicoba. Batasnya ada saat runtime: bila aplikasi benar-benar memakai API
Android baru yang tidak ada di perangkat, ia akan crash saat dibuka.
freespace menampilkan perbandingan minSdk APK vs Android perangkat
sebelum install agar pengguna tahu risikonya.

## Akun microG dan data clone

Proxy akun mock upstream (`GoogleAccountManagerProxy`) tidak dipasang:
ia mengembalikan akun Google palsu dan tipe hasil yang salah untuk
addAccount/getAuthToken sehingga microG tidak bisa menambah akun. Akun
virtual ditangani `IAccountManagerProxy` + `BAccountManager`, dan
permission akun/sync ditambahkan ke manifest.

Clone mulai dengan data internal baru (akun terpisah). Saat clone dibuat,
data eksternal host (`Android/data/<pkg>` dan `Android/obb/<pkg>`)
disalin ke user virtual clone bila pengaturan "Salin data eksternal"
aktif dan datanya dapat dibaca, agar game besar tidak mengunduh ulang
resource. Di Android versi baru akses ke Android/data aplikasi lain
terbatas, sehingga penyalinan bisa terlewat.

## microG universal

microG diatur universal, bukan berbeda per aplikasi: satu microG master
(user virtual 0) memegang akun Google dan konfigurasi. Pengaturan
microG universal dibuka dari Pengaturan (atau menu clone), login cukup
sekali, lalu "Terapkan ke semua clone" menyinkronkan data microG dan
akun Google master ke user virtual tiap clone (termasuk clone baru saat
dibuat). Akun lama dari clone yang sudah terlanjur login diadopsi
menjadi akun universal bila master masih kosong.

## Browser di dalam clone

Link login microG membuka intent VIEW https; tanpa browser di user
virtual, ketukan link tidak bereaksi. freespace menginstall browser
default host (beserta dependensi Trichrome/WebView bila ada) ke user
master microG dan tiap clone saat sinkronisasi microG universal.
Clone Chrome juga ikut menginstall dependensi Trichrome/WebView-nya
agar bisa dibuka.

## Debug log

Error, crash proses virtual, hasil install/launch clone, deteksi
browser, sinkronisasi microG, dan dump logcat dicatat ke
`Android/data/app.freespace/files/debug/freespace-debug.txt`.
Tombol "Tulis log debug" di Pengaturan > Diagnostik menambahkan
diagnostik dan logcat terbaru ke file tersebut.

Catatan riset komunitas: fork BlackBox yang lebih baru dari upstream
yang di-vendor freespace membawa perbaikan WebView/browser (data
directory WebView per proses, permission INTERNET untuk WebView) dan
known issue browser seperti Firefox crash. Bila log menunjukkan
masalah WebView/provider, langkah berikutnya adalah memperbarui
engine vendored atau mengambil perbaikan WebView tersebut.
