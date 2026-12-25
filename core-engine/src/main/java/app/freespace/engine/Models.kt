package app.freespace.engine

/** Mode layanan Google untuk sebuah space. */
enum class GoogleMode(val label: String, val description: String) {
    MICROG(
        "microG",
        "Play Services digantikan microG di dalam space; akun dan konfigurasi terpisah per space."
    ),
    PLAY_SERVICES(
        "Play Services asli",
        "Clone memakai Google Play Services milik host; kompatibilitas terbaik, akun berbagi."
    ),
    NONE(
        "Tanpa Google",
        "Tidak ada layanan Google di dalam space ini."
    )
}

/** Konfigurasi microG yang dapat diatur per space. */
data class MicroGConfig(
    val accountEnabled: Boolean = true,
    val pushNotifications: Boolean = true,
    val location: Boolean = true,
    val deviceRegistration: Boolean = true
)

/** Aplikasi yang di-clone ke dalam sebuah space. */
data class CloneApp(
    val packageName: String,
    val label: String,
    val abi: AppAbi
)

/** Sebuah ruang virtual terisolasi, mirip satu profil Parallel Space. */
data class Space(
    val id: String,
    val name: String,
    /** User virtual BlackBox yang menjadi wadah space ini. */
    val userId: Int = 0,
    val googleMode: GoogleMode = GoogleMode.MICROG,
    val microG: MicroGConfig = MicroGConfig(),
    val clones: List<CloneApp> = emptyList()
)

/** Arsitektur native sebuah aplikasi berdasarkan isi APK-nya. */
enum class AppAbi(val label: String) {
    ARM64("64-bit"),
    ARM32("32-bit"),
    BOTH("32/64-bit"),
    UNIVERSAL("Universal"),
    UNKNOWN("Tidak diketahui")
}
