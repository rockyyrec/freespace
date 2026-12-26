package app.freespace.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.accounts.IAccountManagerResponse
import android.os.Bundle
import android.os.Environment
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.env.BEnvironment
import top.niunaijun.blackbox.fake.frameworks.BAccountManager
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
            DebugLog.log(
                "installClone",
                "$packageName user=$userId success=${result.success} " +
                    "msg=${result.msg}"
            )
            check(result.success) {
                result.msg ?: "Gagal menginstall clone $packageName"
            }
        }
        // Chrome/WebView membutuhkan library pendamping (Trichrome)
        // di user virtual yang sama, kalau tidak ia gagal dibuka.
        installDependencies(context, userId, packageName)
    }

    private val BROWSER_DEPENDENCIES = listOf(
        "com.google.android.trichromelibrary",
        "com.google.android.webview",
        "com.android.webview",
        "com.google.android.trichromelibrary_6432"
    )

    private fun installDependencies(
        context: Context,
        userId: Int,
        packageName: String
    ) {
        val needsBrowserDeps = packageName.contains("chrome") ||
            packageName.contains("webview") ||
            packageName in BROWSER_DEPENDENCIES
        if (!needsBrowserDeps) return
        BROWSER_DEPENDENCIES.forEach { dep ->
            if (dep == packageName) return@forEach
            val onHost = try {
                context.packageManager.getPackageInfo(dep, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            if (onHost && !core().isInstalled(dep, userId)) {
                try {
                    core().installPackageAsUser(dep, userId)
                } catch (_: Exception) {
                    // Dependensi opsional; clone utama tetap terinstall.
                }
            }
        }
    }

    /**
     * Memastikan ada browser di user virtual ini. Tanpa browser,
     * link login microG (dan link https di clone) tidak bereaksi
     * karena tidak ada aplikasi yang menangani intent VIEW.
     * Mengembalikan package browser yang terinstall, atau null.
     */
    fun ensureBrowser(context: Context, userId: Int): String? {
        ensureUser(userId)
        val browserPackage = detectHostBrowser(context)
        DebugLog.log(
            "ensureBrowser",
            "user=$userId browser=$browserPackage"
        )
        if (browserPackage == null) return null
        if (!core().isInstalled(browserPackage, userId)) {
            try {
                val result = core().installPackageAsUser(browserPackage, userId)
                DebugLog.log(
                    "ensureBrowser",
                    "install $browserPackage user=$userId " +
                        "success=${result.success} msg=${result.msg}"
                )
                if (!result.success) return null
            } catch (_: Exception) {
                return null
            }
        }
        installDependencies(context, userId, browserPackage)
        // WebView selalu dibutuhkan (login microG memakai WebView),
        // bukan hanya untuk Chrome.
        BROWSER_DEPENDENCIES.forEach { dep ->
            val onHost = try {
                context.packageManager.getPackageInfo(dep, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            if (onHost && !core().isInstalled(dep, userId)) {
                try {
                    core().installPackageAsUser(dep, userId)
                } catch (_: Exception) {
                }
            }
        }
        return browserPackage
    }

    /** Browser host: default bila ada, selain itu kandidat pertama. */
    fun detectHostBrowser(context: Context): String? {
        val viewIntent = Intent(
            Intent.ACTION_VIEW, Uri.parse("https://example.com")
        ).addCategory(Intent.CATEGORY_BROWSABLE)
        val candidates = context.packageManager
            .queryIntentActivities(viewIntent, PackageManager.MATCH_ALL)
            .mapNotNull { it.activityInfo?.packageName }
            .filter { it != "android" && it != context.packageName }
            .distinct()
        val preferred = listOf(
            "com.android.chrome",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.opera.browser",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser"
        )
        return preferred.firstOrNull { it in candidates }
            ?: candidates.firstOrNull()
    }

    /** Ringkasan diagnostik browser/microG untuk Pengaturan. */
    fun diagnostics(context: Context): String {
        val browser = detectHostBrowser(context)
        val browserInMaster = browser?.let {
            core().isInstalled(it, MICROG_MASTER_USER)
        } ?: false
        val webViews = BROWSER_DEPENDENCIES.filter { dep ->
            try {
                context.packageManager.getPackageInfo(dep, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
        val accounts = googleAccounts(MICROG_MASTER_USER).size
        return buildString {
            append("Browser host: ${browser ?: "tidak terdeteksi"}")
            append("\nBrowser di microG universal: ")
            append(if (browserInMaster) "terinstall" else "belum terinstall")
            append("\nWebView host: ")
            append(
                if (webViews.isEmpty()) "tidak ada"
                else webViews.joinToString(", ")
            )
            append("\nAkun Google microG universal: $accounts")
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
        // Clone lama (mis. Chrome) mungkin dibuat sebelum dependensinya
        // ikut terinstall; pastikan lagi setiap mau dibuka.
        installDependencies(context, userId, packageName)
        ensureBrowser(context, userId)
        var launched = core().launchApk(packageName, userId)
        if (!launched) {
            // Sebagian aplikasi (mis. Chrome) memakai activity-alias
            // launcher yang enabled-state-nya diatur di host, sehingga
            // PackageManager virtual tidak menemukan launch intent.
            // Pakai komponen launcher host secara eksplisit.
            val hostIntent = context.packageManager
                .getLaunchIntentForPackage(packageName)
            val component = hostIntent?.component
            DebugLog.log(
                "launchClone",
                "$packageName user=$userId launch intent virtual kosong, " +
                    "fallback komponen host=$component"
            )
            if (component != null) {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    this.component = component
                    setPackage(packageName)
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                core().startActivity(intent, userId)
                launched = true
            }
        }
        DebugLog.log(
            "launchClone",
            "$packageName user=$userId launched=$launched"
        )
        check(launched) {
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
                // microG universal: master disinkronkan ke clone ini.
                syncUniversalMicroG(context, listOf(userId)).getOrThrow()
            }
        }
    }

    /** User virtual master microG universal. */
    private const val MICROG_MASTER_USER = 0

    override fun openUniversalMicroGSettings(
        context: Context
    ): Result<Unit> = runCatching {
        ensureUser(MICROG_MASTER_USER)
        MicroGInstaller.install(context, MICROG_MASTER_USER).getOrThrow()
        // Browser untuk membuka link login microG.
        ensureBrowser(context, MICROG_MASTER_USER)
        // Komponen eksplisit: launch intent generik engine pernah
        // kehilangan komponen dan membuat MainSettingsActivity crash
        // di Activity.attach (flattenToString pada null).
        val intent = Intent().apply {
            component = ComponentName(
                MicroGInstaller.GMS_PACKAGE,
                "org.microg.gms.ui.MainSettingsActivity"
            )
            setPackage(MicroGInstaller.GMS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        DebugLog.log("microGSettings", "membuka MainSettingsActivity")
        core().startActivity(intent, MICROG_MASTER_USER)
    }

    override fun syncUniversalMicroG(
        context: Context,
        cloneUserIds: List<Int>
    ): Result<String> = runCatching {
        ensureUser(MICROG_MASTER_USER)
        MicroGInstaller.install(context, MICROG_MASTER_USER).getOrThrow()
        // Browser untuk membuka link login microG.
        ensureBrowser(context, MICROG_MASTER_USER)
        val targets = cloneUserIds.distinct()
            .filter { it != MICROG_MASTER_USER }
        targets.forEach { ensureUser(it) }

        // Adopsi akun lama: bila master belum punya akun Google tetapi
        // clone lama punya, jadikan itu akun universal.
        if (googleAccounts(MICROG_MASTER_USER).isEmpty()) {
            val donor = targets.firstOrNull {
                googleAccounts(it).isNotEmpty()
            }
            if (donor != null) {
                copyMicroGData(donor, MICROG_MASTER_USER)
                googleAccounts(donor).forEach { account ->
                    copyAccount(account, donor, MICROG_MASTER_USER)
                }
            }
        }

        val accounts = googleAccounts(MICROG_MASTER_USER)
        DebugLog.log(
            "syncMicroG",
            "accounts=${accounts.size} targets=$targets"
        )
        targets.forEach { userId ->
            MicroGInstaller.install(context, userId).getOrThrow()
            ensureBrowser(context, userId)
            copyMicroGData(MICROG_MASTER_USER, userId)
            accounts.forEach { account ->
                copyAccount(account, MICROG_MASTER_USER, userId)
            }
        }
        if (accounts.isEmpty()) {
            "microG universal siap. Login akun Google sekali di " +
                "Pengaturan microG, lalu tekan Terapkan ke semua clone " +
                "agar akunnya sinkron ke semua aplikasi."
        } else {
            "microG universal (${accounts.size} akun) disinkronkan ke " +
                "${targets.size} clone."
        }
    }

    private fun googleAccounts(userId: Int) =
        BAccountManager.get().getAccountsAsUser("com.google", userId)
            ?.toList().orEmpty()

    private fun copyAccount(
        account: android.accounts.Account,
        fromUser: Int,
        toUser: Int
    ) {
        val response = object : IAccountManagerResponse.Stub() {
            override fun onResult(result: Bundle?) {}
            override fun onError(code: Int, message: String?) {}
        }
        BAccountManager.get()
            .copyAccountToUser(response, account, fromUser, toUser)
    }

    /** Menyalin data microG (konfigurasi + token) antar user virtual. */
    private fun copyMicroGData(fromUser: Int, toUser: Int) {
        listOf(
            MicroGInstaller.GMS_PACKAGE,
            MicroGInstaller.VENDING_PACKAGE
        ).forEach { pkg ->
            try {
                core().stopPackage(pkg, toUser)
            } catch (_: Exception) {
            }
            val source = BEnvironment.getDataDir(pkg, fromUser)
            val target = BEnvironment.getDataDir(pkg, toUser)
            if (!source.isDirectory) return@forEach
            listOf("shared_prefs", "databases", "files", "no_backup")
                .forEach { name ->
                    val from = File(source, name)
                    if (from.isDirectory) {
                        copyRecursively(from, File(target, name))
                    }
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
