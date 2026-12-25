package app.freespace.engine

import android.content.Context
import top.niunaijun.blackbox.BlackBoxCore
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Memasang microG sebagai aplikasi virtual di dalam user virtual sebuah clone.
 *
 * APK microG (GmsCore + Companion) diunduh dari rilis resmi microG di
 * GitHub, diverifikasi SHA-256-nya, lalu diinstall ke user virtual clone
 * sebagai `com.google.android.gms` dan `com.android.vending`.
 *
 * Signature spoofing terjadi di dalam container: PackageManager virtual
 * BlackBox mengembalikan signature paket host untuk paket yang sama, jadi
 * aplikasi clone melihat microG seolah-olah Play Services resmi tanpa root
 * dan tanpa custom ROM (selama perangkat host memiliki Play Services).
 */
object MicroGInstaller {

    private data class Artifact(
        val fileName: String,
        val url: String,
        val sha256: String
    )

    // microG v0.3.19.252432 (rilis resmi microg/GmsCore).
    private val artifacts = listOf(
        Artifact(
            fileName = "com.google.android.gms-252432038.apk",
            url = "https://github.com/microg/GmsCore/releases/download/" +
                "v0.3.19.252432/com.google.android.gms-252432038.apk",
            sha256 = "9538d04e2a9dec0d4bc6bf1fdc6f10fa1d538633b5c2bef828f4225ab3fe2390"
        ),
        Artifact(
            fileName = "com.android.vending-85222538.apk",
            url = "https://github.com/microg/GmsCore/releases/download/" +
                "v0.3.19.252432/com.android.vending-85222538.apk",
            sha256 = "8d4cd000ea32321e6a26f5aa81781d38f9a245420a46061122564b7d284fc82e"
        )
    )

    fun isInstalled(context: Context, userId: Int): Boolean =
        markerFile(context, userId).exists() &&
            BlackBoxCore.get().isInstalled(GMS_PACKAGE, userId) &&
            BlackBoxCore.get().isInstalled(VENDING_PACKAGE, userId)

    fun install(context: Context, userId: Int): Result<String> = runCatching {
        val core = BlackBoxCore.get()
        if (isInstalled(context, userId)) {
            return@runCatching "microG sudah terinstall di clone ini."
        }

        // Hapus Play Services asli dari space agar tidak bentrok paket.
        if (core.isInstallGms(userId)) {
            core.uninstallGms(userId)
        }

        val dir = File(context.filesDir, "microg").apply { mkdirs() }
        artifacts.forEach { artifact ->
            val apk = File(dir, artifact.fileName)
            if (!apk.exists() || sha256(apk) != artifact.sha256) {
                download(artifact.url, apk)
                check(sha256(apk) == artifact.sha256) {
                    "Verifikasi SHA-256 gagal untuk ${artifact.fileName}"
                }
            }
            val result = core.installPackageAsUser(apk, userId)
            check(result.success) {
                result.msg ?: "Gagal menginstall ${artifact.fileName} ke clone"
            }
        }

        // Pastikan microG Services benar-benar terinstall; Companion
        // tanpa Services akan menolak berjalan (standalone).
        check(core.isInstalled(GMS_PACKAGE, userId)) {
            "microG Services gagal terinstall di clone ini. Coba lagi ya."
        }
        check(core.isInstalled(VENDING_PACKAGE, userId)) {
            "microG Companion gagal terinstall di clone ini. Coba lagi ya."
        }

        markerFile(context, userId).apply {
            parentFile?.mkdirs()
            writeText("microg v0.3.19.252432")
        }
        "microG terinstall di clone ini. " +
            "Buka pengaturan microG untuk login akun Google dan mengatur konfigurasi."
    }

    private fun markerFile(context: Context, userId: Int): File =
        File(context.filesDir, "microg/installed-user-$userId")

    private fun download(url: String, target: File) {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 30_000
        connection.readTimeout = 120_000
        connection.inputStream.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    const val GMS_PACKAGE = "com.google.android.gms"
    const val VENDING_PACKAGE = "com.android.vending"
}
