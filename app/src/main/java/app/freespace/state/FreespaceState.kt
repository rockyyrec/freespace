package app.freespace.state

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.freespace.data.ApkImportRepository
import app.freespace.data.ImportedApk
import app.freespace.data.InstalledApp
import app.freespace.data.InstalledAppsRepository
import app.freespace.data.SpaceRepository
import app.freespace.engine.AbiInspector
import app.freespace.engine.BlackBoxEngine
import app.freespace.engine.CloneApp
import app.freespace.engine.DebugLog
import app.freespace.engine.DeviceAbi
import app.freespace.engine.GoogleMode
import app.freespace.engine.MetaServices
import app.freespace.engine.MicroGInstaller
import app.freespace.engine.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * State holder freespace: satu space, satu sumber kebenaran untuk UI.
 *
 * Aplikasi yang sama boleh di-clone sampai [Space.MAX_COPIES_PER_APP] kali;
 * tiap salinan hidup di user virtual BlackBox-nya sendiri. Semua operasi
 * engine berjalan di IO dispatcher agar UI tetap mulus.
 */
class FreespaceState(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val repository = SpaceRepository(context)

    var space by mutableStateOf(repository.load())
        private set
    var installedApps by mutableStateOf<List<InstalledApp>>(emptyList())
        private set
    var loadingApps by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)

    /** APK dari file yang menunggu konfirmasi pengguna sebelum diinstall. */
    var pendingImport by mutableStateOf<ImportedApk?>(null)
        private set

    val deviceAbi: DeviceAbi = AbiInspector.deviceAbi()
    val support32Installed: Boolean = InstalledAppsRepository.isSupport32Installed(context)

    /** Diagnostik browser/microG untuk membantu melacak masalah login. */
    var diagnostics by mutableStateOf("")
        private set

    /** Menulis diagnostik + logcat ke file debug txt. */
    fun dumpDebugLog() {
        scope.launch {
            withContext(Dispatchers.IO) {
                DebugLog.log("diagnostics", BlackBoxEngine.diagnostics(context))
                DebugLog.dumpLogcat()
            }
            message = "Log debug ditulis ke ${DebugLog.path()}"
        }
    }

    fun refreshDiagnostics() {
        scope.launch {
            diagnostics = withContext(Dispatchers.IO) {
                BlackBoxEngine.diagnostics(context)
            }
        }
    }

    /** Jumlah paket Meta Services yang ada di perangkat host (0-3). */
    val metaServicesOnDevice: Int = MetaServices.hostPackages(context).size

    init {
        refreshDiagnostics()
        scope.launch {
            installedApps = withContext(Dispatchers.IO) {
                InstalledAppsRepository.loadInstalledApps(context)
            }
            loadingApps = false
        }
    }

    fun updateSpace(updated: Space) {
        space = updated
        repository.save(updated)
    }

    /** Menambah satu salinan clone; maksimal 5 salinan per aplikasi. */
    fun addClone(app: InstalledApp, onAdded: () -> Unit = {}) {
        if (app.packageName in InstalledAppsRepository.GOOGLE_MANAGED_PACKAGES) {
            message = "Layanan Google dan Meta dikelola lewat Pengaturan, " +
                "tidak perlu di-clone."
            return
        }
        val count = space.cloneCount(app.packageName)
        if (count >= Space.MAX_COPIES_PER_APP) {
            message = "${app.label} sudah di-clone ${Space.MAX_COPIES_PER_APP} kali " +
                "(maksimal)."
            return
        }
        val clone = CloneApp(
            instanceId = UUID.randomUUID().toString(),
            packageName = app.packageName,
            label = app.label,
            abi = app.abi,
            userId = space.nextCloneUserId,
            copyNumber = count + 1
        )
        busy = true
        message = "Menambah clone ${app.label} ke-${clone.copyNumber}…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val installed = BlackBoxEngine.installClone(
                    context, clone.userId, clone.packageName
                )
                if (installed.isFailure) {
                    installed
                } else {
                    // Salin resource eksternal host (mis. data Mobile
                    // Legends) agar clone tidak download ulang.
                    if (space.copyExternalDataEnabled) {
                        BlackBoxEngine.copyExternalData(
                            context, clone.userId, clone.packageName
                        )
                    }
                    // Mode Google dan Meta Services langsung diterapkan
                    // agar clone siap dipakai.
                    val google = BlackBoxEngine.applyGoogleMode(
                        context, space, clone.userId
                    )
                    if (google.isFailure) {
                        google.map { }
                    } else {
                        BlackBoxEngine.applyMetaServices(
                            context, space, clone.userId, clone.packageName
                        ).map { }
                    }
                }
            }
            busy = false
            if (result.isSuccess) {
                updateSpace(
                    space.copy(
                        clones = space.clones + clone,
                        nextCloneUserId = space.nextCloneUserId + 1
                    )
                )
                message = "${app.label} clone ke-${clone.copyNumber} ditambahkan."
                onAdded()
            } else {
                message = result.exceptionOrNull()?.message
                    ?: "Gagal menambah clone ${app.label}"
            }
        }
    }

    /**
     * Menyiapkan install aplikasi dari file APK (bukan clone host).
     * Pengguna selalu mengonfirmasi dulu, terutama bila APK meminta
     * Android lebih baru dari perangkat.
     */
    fun prepareImport(uris: List<Uri>) {
        if (uris.isEmpty()) return
        busy = true
        message = "Memeriksa file APK…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ApkImportRepository.inspect(context, uris)
            }
            busy = false
            result.onSuccess { imported ->
                when {
                    imported.packageName in
                        InstalledAppsRepository.GOOGLE_MANAGED_PACKAGES -> {
                        message = "Layanan Google dan Meta dikelola lewat " +
                            "Pengaturan, tidak perlu diinstall manual."
                    }
                    space.cloneCount(imported.packageName) >=
                        Space.MAX_COPIES_PER_APP -> {
                        message = "${imported.label} sudah ada " +
                            "${Space.MAX_COPIES_PER_APP} salinan (maksimal)."
                    }
                    else -> {
                        message = null
                        pendingImport = imported
                    }
                }
            }.onFailure {
                message = it.message ?: "File APK tidak bisa dibaca."
            }
        }
    }

    fun cancelImport() {
        pendingImport = null
    }

    /** Menginstall APK yang sudah dikonfirmasi ke dalam freespace. */
    fun confirmImport(onAdded: () -> Unit = {}) {
        val imported = pendingImport ?: return
        pendingImport = null
        val count = space.cloneCount(imported.packageName)
        val clone = CloneApp(
            instanceId = UUID.randomUUID().toString(),
            packageName = imported.packageName,
            label = imported.label,
            abi = imported.abi,
            userId = space.nextCloneUserId,
            copyNumber = count + 1
        )
        busy = true
        message = "Menginstall ${imported.label} ke freespace…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val installed = BlackBoxEngine.importApk(
                    context, clone.userId, imported.apkPaths
                )
                if (installed.isFailure) {
                    installed
                } else {
                    val google = BlackBoxEngine.applyGoogleMode(
                        context, space, clone.userId
                    )
                    if (google.isFailure) {
                        google.map { }
                    } else {
                        BlackBoxEngine.applyMetaServices(
                            context, space, clone.userId, clone.packageName
                        ).map { }
                    }
                }
            }
            busy = false
            if (result.isSuccess) {
                updateSpace(
                    space.copy(
                        clones = space.clones + clone,
                        nextCloneUserId = space.nextCloneUserId + 1
                    )
                )
                message = if (imported.needsNewerAndroid) {
                    "${imported.label} terinstall. Ia meminta Android " +
                        "lebih baru, jadi kalau crash saat dibuka, berarti " +
                        "ia memakai API yang belum ada di perangkat ini."
                } else {
                    "${imported.label} terinstall di freespace."
                }
                onAdded()
            } else {
                message = result.exceptionOrNull()?.message
                    ?: "Gagal menginstall ${imported.label}"
            }
        }
    }

    fun launchClone(clone: CloneApp) {
        runEngine(onFailure = { message = it ?: "Gagal menjalankan ${clone.label}" }) {
            BlackBoxEngine.launchClone(context, clone.userId, clone.packageName)
        }
    }

    fun removeClone(clone: CloneApp) {
        runEngine(
            onSuccess = {
                val remaining = space.clones
                    .filterNot { it.instanceId == clone.instanceId }
                // Nomor salinan dirapikan ulang per aplikasi.
                val counters = mutableMapOf<String, Int>()
                val renumbered = remaining.map { item ->
                    val number = (counters[item.packageName] ?: 0) + 1
                    counters[item.packageName] = number
                    item.copy(copyNumber = number)
                }
                updateSpace(space.copy(clones = renumbered))
                message = "${clone.label} clone ke-${clone.copyNumber} dihapus."
            }
        ) {
            BlackBoxEngine.removeClone(context, clone.userId, clone.packageName)
        }
    }

    /** Menerapkan mode Google dan Meta Services ke semua clone yang ada. */
    fun applyGoogleModeToAll() {
        if (space.clones.isEmpty()) {
            message = "Belum ada clone. Tambahkan aplikasi dulu lewat tombol +."
            return
        }
        busy = true
        message = if (space.googleMode == GoogleMode.MICROG) {
            "Menginstall microG ke semua clone… Unduhan pertama ±110 MB, " +
                "clone berikutnya memakai cache."
        } else {
            "Menerapkan mode Google ke semua clone…"
        }
        scope.launch {
            val failures = withContext(Dispatchers.IO) {
                var failed = 0
                if (space.googleMode == GoogleMode.MICROG) {
                    // Satu microG universal disinkronkan ke semua clone.
                    val sync = BlackBoxEngine.syncUniversalMicroG(
                        context, space.clones.map { it.userId }
                    )
                    if (sync.isFailure) failed += space.clones.size
                }
                space.clones.forEach { clone ->
                    val google = if (space.googleMode == GoogleMode.MICROG) {
                        Result.success("")
                    } else {
                        BlackBoxEngine.applyGoogleMode(
                            context, space, clone.userId
                        )
                    }
                    val meta = BlackBoxEngine.applyMetaServices(
                        context, space, clone.userId, clone.packageName
                    )
                    if (google.isFailure || meta.isFailure) failed++
                }
                failed
            }
            busy = false
            refreshDiagnostics()
            message = if (failures == 0) {
                "Mode Google ${space.googleMode.label} dan Meta Services " +
                    "diterapkan ke ${space.clones.size} clone."
            } else {
                "Pengaturan diterapkan, tetapi $failures clone gagal. " +
                    "Coba lagi ya."
            }
        }
    }

    /**
     * Membuka pengaturan microG universal. Satu microG untuk semua
     * clone: login dan konfigurasi cukup diatur sekali di sini, lalu
     * disinkronkan ke semua clone.
     */
    fun openMicroGSettings(clone: CloneApp? = null) {
        runEngine(
            onFailure = {
                message = it ?: "Gagal membuka pengaturan microG universal."
            }
        ) {
            BlackBoxEngine.openUniversalMicroGSettings(context)
        }
    }

    fun consumeMessage() {
        message = null
    }

    private fun runEngine(
        onSuccess: () -> Unit = {},
        onFailure: (String?) -> Unit = { message = it },
        block: () -> Result<Unit>
    ) {
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { block() }
            busy = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                DebugLog.log(
                    "engine",
                    "operasi gagal",
                    result.exceptionOrNull()
                )
                onFailure(result.exceptionOrNull()?.message)
            }
        }
    }
}
