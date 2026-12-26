package app.freespace.engine

import android.content.pm.ApplicationInfo
import android.os.Build
import java.util.zip.ZipFile

/** Kemampuan ABI perangkat saat ini. */
data class DeviceAbi(
    val supported32: List<String>,
    val supported64: List<String>
) {
    val canRun32Bit: Boolean get() = supported32.isNotEmpty()
    val canRun64Bit: Boolean get() = supported64.isNotEmpty()
}

object AbiInspector {

    fun deviceAbi(): DeviceAbi = DeviceAbi(
        supported32 = Build.SUPPORTED_32_BIT_ABIS?.toList().orEmpty(),
        supported64 = Build.SUPPORTED_64_BIT_ABIS?.toList().orEmpty()
    )

    /**
     * Menentukan ABI aplikasi dari folder lib/<abi>/ di base APK dan semua
     * split APK-nya. Aplikasi tanpa native library bersifat universal.
     */
    fun inspect(info: ApplicationInfo): AppAbi {
        val paths = mutableListOf<String>()
        info.sourceDir?.let(paths::add)
        info.splitSourceDirs?.let(paths::addAll)
        return inspectPaths(paths)
    }

    /** Menentukan ABI dari daftar file APK (base + split). */
    fun inspectPaths(paths: List<String>): AppAbi {

        var has32 = false
        var has64 = false
        var readable = false

        for (path in paths) {
            try {
                ZipFile(path).use { zip ->
                    readable = true
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val name = entries.nextElement().name
                        when {
                            name.startsWith("lib/arm64-v8a/") ||
                                name.startsWith("lib/x86_64/") -> has64 = true
                            name.startsWith("lib/armeabi") ||
                                name.startsWith("lib/x86/") -> has32 = true
                        }
                    }
                }
            } catch (_: Exception) {
                // APK tidak terbaca; lanjut ke split berikutnya.
            }
        }

        return when {
            has32 && has64 -> AppAbi.BOTH
            has64 -> AppAbi.ARM64
            has32 -> AppAbi.ARM32
            readable -> AppAbi.UNIVERSAL
            else -> AppAbi.UNKNOWN
        }
    }
}
