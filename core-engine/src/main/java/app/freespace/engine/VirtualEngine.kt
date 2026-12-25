package app.freespace.engine

import android.content.Context

/**
 * Kontrak engine virtualisasi freespace.
 *
 * Implementasi engine (berbasis BlackBox/NewBlackbox) dipasang di belakang
 * interface ini setelah peninjauan kode pihak ketiga disetujui, supaya UI dan
 * manajemen space tidak bergantung langsung pada engine tertentu.
 */
interface VirtualEngine {
    /** True bila engine virtualisasi sudah terintegrasi dan siap dipakai. */
    val isAvailable: Boolean

    /** Menginstall aplikasi terinstall di host ke dalam space. */
    fun installClone(context: Context, space: Space, packageName: String): Result<Unit>

    /** Mengimpor APK (beserta split-nya) ke dalam space. */
    fun importApk(context: Context, space: Space, apkPaths: List<String>): Result<Unit>

    /** Menjalankan clone di dalam space. */
    fun launchClone(context: Context, space: Space, packageName: String): Result<Unit>

    /** Menghapus clone beserta datanya dari space. */
    fun removeClone(context: Context, space: Space, packageName: String): Result<Unit>
}

/** Engine placeholder selama integrasi BlackBox belum disetujui. */
object PendingVirtualEngine : VirtualEngine {
    override val isAvailable: Boolean = false

    private fun pending(): Result<Unit> = Result.failure(
        IllegalStateException(
            "Engine virtualisasi belum terintegrasi. " +
                "Clone sudah tercatat di space dan akan dapat dijalankan " +
                "setelah integrasi engine selesai."
        )
    )

    override fun installClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = pending()

    override fun importApk(
        context: Context,
        space: Space,
        apkPaths: List<String>
    ): Result<Unit> = pending()

    override fun launchClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = pending()

    override fun removeClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = pending()
}
