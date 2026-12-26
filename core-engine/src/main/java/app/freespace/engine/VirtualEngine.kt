package app.freespace.engine

import android.content.Context

/**
 * Kontrak engine virtualisasi freespace.
 *
 * Implementasi saat ini: [BlackBoxEngine] (basis BlackBox/NewBlackbox).
 * Tiap salinan clone hidup di user virtual engine-nya sendiri, sehingga
 * aplikasi yang sama dapat di-clone beberapa kali dengan data terpisah.
 */
interface VirtualEngine {
    /** True bila engine virtualisasi sudah terintegrasi dan siap dipakai. */
    val isAvailable: Boolean

    /** Memastikan user virtual ini sudah dibuat di engine. */
    fun ensureUser(userId: Int)

    /** Menginstall aplikasi terinstall di host ke user virtual clone. */
    fun installClone(context: Context, userId: Int, packageName: String): Result<Unit>

    /** Mengimpor APK (beserta split-nya) ke user virtual clone. */
    fun importApk(context: Context, userId: Int, apkPaths: List<String>): Result<Unit>

    /** Menjalankan clone di user virtualnya. */
    fun launchClone(context: Context, userId: Int, packageName: String): Result<Unit>

    /** Menghapus clone beserta datanya dari user virtualnya. */
    fun removeClone(context: Context, userId: Int, packageName: String): Result<Unit>

    /**
     * Menerapkan mode Google space ke satu user virtual clone: microG,
     * Play Services asli, atau tanpa Google.
     */
    fun applyGoogleMode(context: Context, space: Space, userId: Int): Result<String>

    /**
     * microG universal: satu microG master (akun + konfigurasi) yang
     * disinkronkan ke semua clone, bukan microG berbeda per aplikasi.
     */
    fun syncUniversalMicroG(
        context: Context,
        cloneUserIds: List<Int>
    ): Result<String>

    /** Membuka pengaturan microG universal (master). */
    fun openUniversalMicroGSettings(context: Context): Result<Unit>

    /**
     * Menerapkan pengaturan Meta Services ke satu user virtual clone:
     * menginstall layanan Meta host (bila ada) untuk clone aplikasi Meta,
     * atau menghapusnya bila pengaturan dimatikan.
     */
    /**
     * Menyalin data eksternal host (Android/data dan Android/obb)
     * aplikasi ke user virtual clone, agar game besar seperti Mobile
     * Legends tidak perlu mengunduh ulang resource-nya. Data internal
     * (login/akun) tidak disalin karena tidak dapat diakses host.
     * Mengembalikan jumlah byte yang disalin.
     */
    fun copyExternalData(
        context: Context,
        userId: Int,
        packageName: String
    ): Result<Long>

    fun applyMetaServices(
        context: Context,
        space: Space,
        userId: Int,
        clonePackageName: String
    ): Result<String>
}
