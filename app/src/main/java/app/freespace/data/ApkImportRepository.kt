package app.freespace.data

import android.content.Context
import android.net.Uri
import android.os.Build
import app.freespace.engine.AbiInspector
import app.freespace.engine.AppAbi
import java.io.File
import java.util.UUID

/** APK (base + split) yang dipilih pengguna untuk diinstall ke freespace. */
data class ImportedApk(
    val label: String,
    val packageName: String,
    val abi: AppAbi,
    /** Android minimum yang diminta APK (API level). */
    val minSdk: Int,
    /** API level Android perangkat ini. */
    val deviceSdk: Int,
    val apkPaths: List<String>
) {
    /** True bila APK meminta Android lebih baru dari perangkat. */
    val needsNewerAndroid: Boolean get() = minSdk > deviceSdk
}

/**
 * Menyiapkan install aplikasi dari file APK ke dalam freespace.
 *
 * Berbeda dengan clone, aplikasi ini tidak perlu terinstall di host.
 * Installer virtual freespace tidak menolak APK berdasarkan minSdk,
 * sehingga aplikasi yang meminta Android lebih baru tetap bisa dicoba
 * diinstall; apakah ia berjalan tergantung API Android baru yang
 * benar-benar dipakainya.
 */
object ApkImportRepository {

    fun inspect(context: Context, uris: List<Uri>): Result<ImportedApk> =
        runCatching {
            require(uris.isNotEmpty()) { "Tidak ada file yang dipilih." }
            val dir = File(
                context.cacheDir,
                "apk-imports/${UUID.randomUUID()}"
            ).apply { mkdirs() }
            val files = uris.mapIndexed { index, uri ->
                val file = File(dir, "part-$index.apk")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } ?: error("File APK tidak bisa dibaca.")
                file
            }
            val packageManager = context.packageManager
            val archives = files.map { file ->
                val info = packageManager.getPackageArchiveInfo(
                    file.absolutePath, 0
                ) ?: error("File ${file.name} bukan APK yang valid.")
                file to info
            }
            val packageNames = archives.map { it.second.packageName }.distinct()
            require(packageNames.size == 1) {
                "File yang dipilih berasal dari aplikasi berbeda. " +
                    "Pilih base APK dan split-nya dari aplikasi yang sama ya."
            }
            // Base APK adalah yang tidak punya split name.
            val base = archives.firstOrNull {
                it.second.applicationInfo?.splitNames.isNullOrEmpty()
            } ?: archives.first()
            val appInfo = (base.second.applicationInfo
                ?: error("APK tidak memiliki informasi aplikasi.")).apply {
                sourceDir = base.first.absolutePath
                publicSourceDir = base.first.absolutePath
            }
            val label = appInfo.loadLabel(packageManager).toString()
                .ifBlank { base.second.packageName }
            try {
                InstalledAppsRepository.cacheIcon(
                    base.second.packageName,
                    appInfo.loadIcon(packageManager)
                )
            } catch (_: Exception) {
                // Ikon opsional.
            }
            ImportedApk(
                label = label,
                packageName = base.second.packageName,
                abi = AbiInspector.inspectPaths(files.map { it.absolutePath }),
                minSdk = appInfo.minSdkVersion,
                deviceSdk = Build.VERSION.SDK_INT,
                apkPaths = files.map { it.absolutePath }
            )
        }
}
