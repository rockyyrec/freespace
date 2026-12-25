package app.freespace.state

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.freespace.data.InstalledApp
import app.freespace.data.InstalledAppsRepository
import app.freespace.data.SpaceRepository
import app.freespace.engine.AbiInspector
import app.freespace.engine.BlackBoxEngine
import app.freespace.engine.CloneApp
import app.freespace.engine.DeviceAbi
import app.freespace.engine.GoogleMode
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

    val deviceAbi: DeviceAbi = AbiInspector.deviceAbi()
    val support32Installed: Boolean = InstalledAppsRepository.isSupport32Installed(context)

    init {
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
            message = "Play Store dan Play Services dikelola lewat mode Google " +
                "di Pengaturan, tidak perlu di-clone."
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
                    // Mode Google langsung diterapkan agar clone siap dipakai.
                    BlackBoxEngine.applyGoogleMode(context, space, clone.userId)
                        .map { }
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

    /** Menerapkan mode Google ke semua clone yang ada. */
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
                space.clones.count { clone ->
                    BlackBoxEngine.applyGoogleMode(context, space, clone.userId)
                        .isFailure
                }
            }
            busy = false
            message = if (failures == 0) {
                "Mode Google ${space.googleMode.label} diterapkan ke " +
                    "${space.clones.size} clone."
            } else {
                "Mode Google diterapkan, tetapi $failures clone gagal. " +
                    "Coba lagi ya."
            }
        }
    }

    /** Membuka pengaturan microG milik clone tertentu. */
    fun openMicroGSettings(clone: CloneApp) {
        runEngine(
            onFailure = {
                message = "microG belum terinstall di clone ini. " +
                    "Terapkan mode Google di Pengaturan dulu ya."
            }
        ) {
            BlackBoxEngine.launchClone(context, clone.userId, MicroGInstaller.GMS_PACKAGE)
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
            if (result.isSuccess) onSuccess() else onFailure(
                result.exceptionOrNull()?.message
            )
        }
    }
}
