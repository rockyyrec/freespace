package app.freespace.engine

import android.content.Context

/**
 * Kontrak engine virtualisasi freespace.
 *
 * Implementasi saat ini: [BlackBoxEngine] (basis BlackBox/NewBlackbox).
 * Setiap [Space] dipetakan ke satu user virtual engine.
 */
interface VirtualEngine {
    /** True bila engine virtualisasi sudah terintegrasi dan siap dipakai. */
    val isAvailable: Boolean

    /** Memastikan user virtual untuk space ini sudah dibuat di engine. */
    fun ensureUser(space: Space)

    /** Menginstall aplikasi terinstall di host ke dalam space. */
    fun installClone(context: Context, space: Space, packageName: String): Result<Unit>

    /** Mengimpor APK (beserta split-nya) ke dalam space. */
    fun importApk(context: Context, space: Space, apkPaths: List<String>): Result<Unit>

    /** Menjalankan clone di dalam space. */
    fun launchClone(context: Context, space: Space, packageName: String): Result<Unit>

    /** Menghapus clone beserta datanya dari space. */
    fun removeClone(context: Context, space: Space, packageName: String): Result<Unit>

    /**
     * Menerapkan mode Google space: microG, Play Services asli, atau tanpa
     * Google. Mengembalikan pesan hasil untuk ditampilkan ke pengguna.
     */
    fun applyGoogleMode(context: Context, space: Space): Result<String>
}
