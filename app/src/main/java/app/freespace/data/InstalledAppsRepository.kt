package app.freespace.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.freespace.engine.AbiInspector
import app.freespace.engine.AppAbi
import java.util.concurrent.ConcurrentHashMap

/** Aplikasi terinstall di host yang dapat di-clone ke space. */
data class InstalledApp(
    val label: String,
    val packageName: String,
    val abi: AppAbi
)

/** Membaca daftar aplikasi host dan ikonnya (dengan cache). */
object InstalledAppsRepository {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    fun loadInstalledApps(context: Context): List<InstalledApp> {
        val packageManager = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { resolveInfo ->
                val info: ApplicationInfo =
                    resolveInfo.activityInfo?.applicationInfo ?: return@mapNotNull null
                if (info.packageName == context.packageName ||
                    info.packageName == SUPPORT32_PACKAGE ||
                    info.packageName in GOOGLE_MANAGED_PACKAGES
                ) {
                    return@mapNotNull null
                }
                InstalledApp(
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = info.packageName,
                    abi = AbiInspector.inspect(info)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun loadIcon(context: Context, packageName: String): ImageBitmap? {
        iconCache[packageName]?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toImageBitmap(96).also { iconCache[packageName] = it }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    /** Menyimpan ikon aplikasi hasil import APK agar tampil di Beranda. */
    fun cacheIcon(packageName: String, drawable: Drawable) {
        try {
            iconCache[packageName] = drawable.toImageBitmap(96)
        } catch (_: Exception) {
            // Ikon gagal digambar; Beranda memakai huruf awal nama aplikasi.
        }
    }

    fun isSupport32Installed(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SUPPORT32_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bitmap.asImageBitmap()
    }

    const val SUPPORT32_PACKAGE = "app.freespace.support32"

    /** Dikelola mode Google / Meta Services, bukan untuk di-clone. */
    val GOOGLE_MANAGED_PACKAGES = setOf(
        "com.google.android.gms",
        "com.android.vending",
        "com.facebook.services",
        "com.facebook.appmanager",
        "com.facebook.system"
    )
}
