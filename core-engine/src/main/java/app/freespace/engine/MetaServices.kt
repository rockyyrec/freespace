package app.freespace.engine

import android.content.Context
import android.content.pm.PackageManager

/**
 * Layanan latar Meta yang menyertai aplikasi keluarga Meta di sebagian
 * perangkat Android (preinstall OEM):
 *
 * - Meta Services (`com.facebook.services`): layanan latar bersama,
 *   notifikasi, dan login lintas aplikasi Meta.
 * - Meta App Manager (`com.facebook.appmanager`): pengecekan update
 *   aplikasi Meta.
 * - Meta App Installer (`com.facebook.system`): pemasangan update
 *   aplikasi Meta.
 *
 * Ketiganya tidak tersedia di semua perangkat (misalnya Pixel tidak
 * memilikinya) dan aplikasi Meta tetap berjalan tanpanya. Bila perangkat
 * memilikinya, freespace menginstall ketiganya ke user virtual clone
 * aplikasi Meta agar kompatibilitas lintas aplikasi terjaga.
 */
object MetaServices {

    val PACKAGES: List<String> = listOf(
        "com.facebook.services",
        "com.facebook.appmanager",
        "com.facebook.system"
    )

    /** Aplikasi keluarga Meta yang diuntungkan Meta Services di clone-nya. */
    val META_APP_PACKAGES: Set<String> = setOf(
        "com.facebook.katana",          // Facebook
        "com.facebook.orca",            // Messenger
        "com.facebook.lite",            // Facebook Lite
        "com.instagram.android",        // Instagram
        "com.instagram.barcelona",      // Threads
        "com.whatsapp",                 // WhatsApp
        "com.whatsapp.w4b",             // WhatsApp Business
        "com.oculus.twilight",          // Meta Horizon / Quest
        "com.meta.smartglass",          // Meta AI / kacamata
        "com.facebook.mlite"            // Messenger Lite
    )

    fun isMetaApp(packageName: String): Boolean =
        packageName in META_APP_PACKAGES

    /** Paket Meta Services yang benar-benar ada di perangkat host. */
    fun hostPackages(context: Context): List<String> =
        PACKAGES.filter { pkg ->
            try {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
}
