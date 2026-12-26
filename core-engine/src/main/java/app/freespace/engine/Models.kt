package app.freespace.engine

/** Mode layanan Google untuk sebuah space. */
enum class GoogleMode(val label: String, val description: String) {
    MICROG(
        "microG",
        "Satu microG universal untuk semua clone; login dan konfigurasi cukup sekali, lalu sinkron ke semua aplikasi."
    ),
    PLAY_SERVICES(
        "Play Services asli",
        "Clone memakai Google Play Services milik host; kompatibilitas terbaik, akun berbagi."
    ),
    NONE(
        "Tanpa Google",
        "Tidak ada layanan Google di dalam clone."
    )
}

/** Konfigurasi microG freespace. */
data class MicroGConfig(
    val accountEnabled: Boolean = true,
    val pushNotifications: Boolean = true,
    val location: Boolean = true,
    val deviceRegistration: Boolean = true
)

/**
 * Satu salinan aplikasi clone.
 *
 * Aplikasi yang sama boleh di-clone beberapa kali (maksimal
 * [Space.MAX_COPIES_PER_APP] salinan); tiap salinan hidup di user virtual
 * BlackBox-nya sendiri ([userId]) sehingga data dan akunnya terpisah.
 */
data class CloneApp(
    val instanceId: String,
    val packageName: String,
    val label: String,
    val abi: AppAbi,
    /** User virtual BlackBox khusus salinan ini. */
    val userId: Int,
    /** Nomor salinan untuk aplikasi yang sama, mulai dari 1. */
    val copyNumber: Int = 1
)

/**
 * Satu-satunya space freespace.
 *
 * Space tidak bisa ditambah; di dalamnya aplikasi yang sama dapat
 * di-clone sampai [MAX_COPIES_PER_APP] kali.
 */
data class Space(
    val id: String,
    val name: String = "freespace",
    val googleMode: GoogleMode = GoogleMode.MICROG,
    val microG: MicroGConfig = MicroGConfig(),
    /** Install Meta Services ke clone aplikasi Meta bila host memilikinya. */
    val metaServicesEnabled: Boolean = true,
    /** Salin Android/data + Android/obb host saat clone dibuat. */
    val copyExternalDataEnabled: Boolean = true,
    val clones: List<CloneApp> = emptyList(),
    /** Penghitung user virtual berikutnya; tidak pernah dipakai ulang. */
    val nextCloneUserId: Int = 1
) {
    fun cloneCount(packageName: String): Int =
        clones.count { it.packageName == packageName }

    companion object {
        const val MAX_COPIES_PER_APP = 5
    }
}

/** Arsitektur native sebuah aplikasi berdasarkan isi APK-nya. */
enum class AppAbi(val label: String) {
    ARM64("64-bit"),
    ARM32("32-bit"),
    BOTH("32/64-bit"),
    UNIVERSAL("Universal"),
    UNKNOWN("Tidak diketahui")
}
