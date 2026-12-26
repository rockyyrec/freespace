package app.freespace.engine

import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Log debug freespace dalam bentuk file teks di
 * Android/data/app.freespace/files/debug/freespace-debug.txt
 * agar mudah diambil pengguna dan dikirim untuk dianalisis.
 */
object DebugLog {

    @Volatile
    private var logFile: File? = null

    fun init(context: Context) {
        try {
            val dir = File(
                context.getExternalFilesDir(null) ?: context.filesDir,
                "debug"
            ).apply { mkdirs() }
            logFile = File(dir, "freespace-debug.txt")
            log(
                "init",
                "process=${Process.myPid()} sdk=${Build.VERSION.SDK_INT} " +
                    "device=${Build.MANUFACTURER} ${Build.MODEL}"
            )
        } catch (_: Exception) {
            // Debug log tidak boleh mengganggu aplikasi.
        }
    }

    fun path(): String = logFile?.absolutePath
        ?: "Android/data/app.freespace/files/debug/freespace-debug.txt"

    @Synchronized
    fun log(tag: String, message: String, error: Throwable? = null) {
        try {
            val file = logFile ?: return
            val time = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", Locale.US
            ).format(Date())
            file.appendText(
                buildString {
                    append("[$time] [$tag] $message\n")
                    if (error != null) {
                        append(error.stackTraceToString())
                        append("\n")
                    }
                }
            )
            // Jaga ukuran file tetap wajar.
            if (file.length() > 2_000_000) {
                val text = file.readText()
                file.writeText(text.takeLast(1_000_000))
            }
        } catch (_: Exception) {
        }
    }

    /** Menulis logcat proses freespace sendiri ke file debug. */
    fun dumpLogcat() {
        try {
            val process = Runtime.getRuntime().exec(
                arrayOf("logcat", "-d", "-t", "2000", "*:W")
            )
            val text = process.inputStream.bufferedReader().readText()
            log("logcat", "---- logcat dump ----\n$text")
        } catch (e: Exception) {
            log("logcat", "gagal membaca logcat", e)
        }
    }
}
