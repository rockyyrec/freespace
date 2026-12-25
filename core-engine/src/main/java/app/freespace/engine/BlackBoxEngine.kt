package app.freespace.engine

import android.content.Context
import top.niunaijun.blackbox.BlackBoxCore
import java.io.File

/**
 * Implementasi [VirtualEngine] berbasis BlackBox (NewBlackbox).
 *
 * Setiap space freespace dipetakan ke satu user virtual BlackBox
 * ([Space.userId]), sehingga data clone, akun, dan layanan Google
 * terisolasi per space.
 */
object BlackBoxEngine : VirtualEngine {

    override val isAvailable: Boolean = true

    private fun core(): BlackBoxCore = BlackBoxCore.get()

    override fun ensureUser(space: Space) {
        try {
            if (core().users.none { it.id == space.userId }) {
                core().createUser(space.userId)
            }
        } catch (_: Exception) {
            // User mungkin sudah dibuat oleh proses server.
        }
    }

    override fun installClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = runCatching {
        ensureUser(space)
        if (!core().isInstalled(packageName, space.userId)) {
            val result = core().installPackageAsUser(packageName, space.userId)
            check(result.success) {
                result.msg ?: "Gagal menginstall clone $packageName"
            }
        }
    }

    override fun importApk(
        context: Context,
        space: Space,
        apkPaths: List<String>
    ): Result<Unit> = runCatching {
        ensureUser(space)
        apkPaths.forEach { path ->
            val result = core().installPackageAsUser(File(path), space.userId)
            check(result.success) {
                result.msg ?: "Gagal mengimpor APK $path"
            }
        }
    }

    override fun launchClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = runCatching {
        ensureUser(space)
        if (!core().isInstalled(packageName, space.userId)) {
            installClone(context, space, packageName).getOrThrow()
        }
        check(core().launchApk(packageName, space.userId)) {
            "Gagal menjalankan $packageName di ${space.name}"
        }
    }

    override fun removeClone(
        context: Context,
        space: Space,
        packageName: String
    ): Result<Unit> = runCatching {
        core().uninstallPackageAsUser(packageName, space.userId)
    }

    override fun applyGoogleMode(context: Context, space: Space): Result<String> =
        runCatching {
            ensureUser(space)
            when (space.googleMode) {
                GoogleMode.PLAY_SERVICES -> {
                    if (!core().isSupportGms()) {
                        error("Perangkat ini tidak memiliki Google Play Services")
                    }
                    if (!core().isInstallGms(space.userId)) {
                        val result = core().installGms(space.userId)
                        check(result.success) {
                            result.msg ?: "Gagal menginstall Play Services ke ${space.name}"
                        }
                    }
                    "Play Services asli terinstall di ${space.name}."
                }
                GoogleMode.NONE -> {
                    if (core().isInstallGms(space.userId)) {
                        core().uninstallGms(space.userId)
                    }
                    "Layanan Google dihapus dari ${space.name}."
                }
                GoogleMode.MICROG -> {
                    // microG dipasang sebagai aplikasi virtual oleh MicroGInstaller.
                    MicroGInstaller.install(context, space).getOrThrow()
                }
            }
        }
}
