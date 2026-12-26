package app.freespace.engine

import android.content.Context
import android.os.Environment
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.env.BEnvironment
import java.io.File

/**
 * Implementasi [VirtualEngine] berbasis BlackBox (NewBlackbox).
 *
 * Tiap salinan clone dipetakan ke satu user virtual BlackBox
 * ([CloneApp.userId]), sehingga aplikasi yang sama dapat di-clone
 * beberapa kali dengan data, akun, dan layanan Google yang terpisah.
 */
object BlackBoxEngine : VirtualEngine {

    override val isAvailable: Boolean = true

    private fun core(): BlackBoxCore = BlackBoxCore.get()

    override fun ensureUser(userId: Int) {
        try {
            if (core().users.none { it.id == userId }) {
                core().createUser(userId)
            }
        } catch (_: Exception) {
            // User mungkin sudah dibuat oleh proses server.
        }
    }

    override fun installClone(
        context: Context,
        userId: Int,
        packageName: String
    ): Result<Unit> = runCatching {
        ensureUser(userId)
        if (!core().isInstalled(packageName, userId)) {
            val result = core().installPackageAsUser(packageName, userId)
            check(result.success) {
                result.msg ?: "Gagal menginstall clone $packageName"
            }
        }
    }

    override fun importApk(
        context: Context,
        userId: Int,
        apkPaths: List<String>
    ): Result<Unit> = runCatching {
        ensureUser(userId)
        apkPaths.forEach { path ->
            val result = core().installPackageAsUser(File(path), userId)
            check(result.success) {
                result.msg ?: "Gagal mengimpor APK $path"
            }
        }
    }

    override fun launchClone(
        context: Context,
        userId: Int,
        packageName: String
    ): Result<Unit> = runCatching {
        ensureUser(userId)
        if (!core().isInstalled(packageName, userId)) {
            installClone(context, userId, packageName).getOrThrow()
        }
        check(core().launchApk(packageName, userId)) {
            "Gagal menjalankan $packageName"
        }
    }

    override fun removeClone(
        context: Context,
        userId: Int,
        packageName: String
    ): Result<Unit> = runCatching {
        core().uninstallPackageAsUser(packageName, userId)
    }

    override fun applyGoogleMode(
        context: Context,
        space: Space,
        userId: Int
    ): Result<String> = runCatching {
        ensureUser(userId)
        when (space.googleMode) {
            GoogleMode.PLAY_SERVICES -> {
                if (!core().isSupportGms()) {
                    error("Perangkat ini tidak memiliki Google Play Services")
                }
                // microG virtual dibersihkan dulu agar tidak bentrok paket.
                if (!core().isInstallGms(userId) &&
                    core().isInstalled(MicroGInstaller.GMS_PACKAGE, userId)
                ) {
                    core().uninstallPackageAsUser(MicroGInstaller.GMS_PACKAGE, userId)
                    core().uninstallPackageAsUser(MicroGInstaller.VENDING_PACKAGE, userId)
                }
                if (!core().isInstallGms(userId)) {
                    val result = core().installGms(userId)
                    check(result.success) {
                        result.msg ?: "Gagal menginstall Play Services ke clone"
                    }
                }
                "Play Services asli terinstall di clone."
            }
            GoogleMode.NONE -> {
                if (core().isInstallGms(userId)) {
                    core().uninstallGms(userId)
                }
                if (core().isInstalled(MicroGInstaller.GMS_PACKAGE, userId)) {
                    core().uninstallPackageAsUser(MicroGInstaller.GMS_PACKAGE, userId)
                    core().uninstallPackageAsUser(MicroGInstaller.VENDING_PACKAGE, userId)
                }
                "Layanan Google dihapus dari clone."
            }
            GoogleMode.MICROG -> {
                MicroGInstaller.install(context, userId).getOrThrow()
            }
        }
    }

    override fun copyExternalData(
        context: Context,
        userId: Int,
        packageName: String
    ): Result<Long> = runCatching {
        ensureUser(userId)
        val externalRoot = Environment.getExternalStorageDirectory()
        var copied = 0L
        val pairs = listOf(
            File(externalRoot, "Android/data/$packageName") to
                BEnvironment.getExternalDataDir(packageName, userId),
            File(externalRoot, "Android/obb/$packageName") to
                BEnvironment.getExternalObbDir(packageName, userId)
        )
        pairs.forEach { (source, target) ->
            if (source.isDirectory && source.canRead()) {
                copied += copyRecursively(source, target)
            }
        }
        copied
    }

    private fun copyRecursively(source: File, target: File): Long {
        var copied = 0L
        if (source.isDirectory) {
            target.mkdirs()
            source.listFiles()?.forEach { child ->
                copied += copyRecursively(child, File(target, child.name))
            }
        } else if (source.isFile && source.canRead()) {
            target.parentFile?.mkdirs()
            // Lewati file yang sudah sama ukurannya (salin ulang cepat).
            if (!target.exists() || target.length() != source.length()) {
                source.inputStream().use { input ->
                    target.outputStream().use { output ->
                        copied += input.copyTo(output)
                    }
                }
            }
        }
        return copied
    }

    override fun applyMetaServices(
        context: Context,
        space: Space,
        userId: Int,
        clonePackageName: String
    ): Result<String> = runCatching {
        ensureUser(userId)
        if (!space.metaServicesEnabled) {
            MetaServices.PACKAGES.forEach { pkg ->
                if (core().isInstalled(pkg, userId)) {
                    core().uninstallPackageAsUser(pkg, userId)
                }
            }
            return@runCatching "Meta Services dihapus dari clone."
        }
        if (!MetaServices.isMetaApp(clonePackageName)) {
            return@runCatching "Bukan aplikasi Meta; Meta Services tidak diperlukan."
        }
        val hostPackages = MetaServices.hostPackages(context)
        if (hostPackages.isEmpty()) {
            // Perangkat seperti Pixel tidak punya Meta Services preinstall;
            // aplikasi Meta tetap berjalan tanpanya.
            return@runCatching "Perangkat ini tidak memiliki Meta Services; " +
                "clone aplikasi Meta tetap berjalan tanpanya."
        }
        var installed = 0
        hostPackages.forEach { pkg ->
            if (!core().isInstalled(pkg, userId)) {
                val result = core().installPackageAsUser(pkg, userId)
                check(result.success) {
                    result.msg ?: "Gagal menginstall $pkg ke clone"
                }
            }
            installed++
        }
        "Meta Services ($installed paket) terinstall di clone."
    }
}
