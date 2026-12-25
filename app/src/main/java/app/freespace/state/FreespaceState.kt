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
 * State holder freespace: satu sumber kebenaran untuk UI.
 *
 * Semua operasi engine berjalan di IO dispatcher; UI hanya membaca state
 * dan memanggil fungsi di sini.
 */
class FreespaceState(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val repository = SpaceRepository(context)

    var spaces by mutableStateOf(repository.load())
        private set
    var selectedSpaceId by mutableStateOf(spaces.firstOrNull()?.id)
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

    val selectedSpace: Space?
        get() = spaces.firstOrNull { it.id == selectedSpaceId } ?: spaces.firstOrNull()

    init {
        scope.launch {
            installedApps = withContext(Dispatchers.IO) {
                InstalledAppsRepository.loadInstalledApps(context)
            }
            loadingApps = false
        }
    }

    fun selectSpace(space: Space) {
        selectedSpaceId = space.id
    }

    fun addSpace(name: String) {
        val space = Space(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "Space ${spaces.size + 1}" },
            userId = (spaces.maxOfOrNull { it.userId } ?: -1) + 1
        )
        updateSpaces(spaces + space)
        selectedSpaceId = space.id
        scope.launch(Dispatchers.IO) { BlackBoxEngine.ensureUser(space) }
        message = "Space ${space.name} dibuat. Santai, tinggal clone aplikasi ke sini."
    }

    fun updateSpace(updated: Space) {
        updateSpaces(spaces.map { if (it.id == updated.id) updated else it })
    }

    fun cloneApp(app: InstalledApp) {
        val space = selectedSpace ?: run {
            message = "Buat space dulu ya."
            return
        }
        if (space.clones.any { it.packageName == app.packageName }) {
            message = "${app.label} sudah ada di ${space.name}."
            return
        }
        runEngine(
            onSuccess = {
                updateSpace(
                    space.copy(
                        clones = space.clones + CloneApp(
                            packageName = app.packageName,
                            label = app.label,
                            abi = app.abi
                        )
                    )
                )
                message = "${app.label} ter-clone ke ${space.name}."
            }
        ) {
            BlackBoxEngine.installClone(context, space, app.packageName)
        }
    }

    fun launchClone(clone: CloneApp) {
        val space = selectedSpace ?: return
        runEngine(
            onFailure = { message = it ?: "Gagal menjalankan ${clone.label}" }
        ) {
            BlackBoxEngine.launchClone(context, space, clone.packageName)
        }
    }

    fun removeClone(clone: CloneApp) {
        val space = selectedSpace ?: return
        runEngine(
            onSuccess = {
                updateSpace(
                    space.copy(
                        clones = space.clones.filterNot {
                            it.packageName == clone.packageName
                        }
                    )
                )
                message = "${clone.label} dihapus dari ${space.name}."
            }
        ) {
            BlackBoxEngine.removeClone(context, space, clone.packageName)
        }
    }

    fun applyGoogleMode() {
        val space = selectedSpace ?: return
        message = if (space.googleMode == GoogleMode.MICROG) {
            "Mengunduh dan menginstall microG ke ${space.name}… " +
                "Ini bisa memakan waktu dan data (±110 MB)."
        } else {
            "Menerapkan mode Google ke ${space.name}…"
        }
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                BlackBoxEngine.applyGoogleMode(context, space)
            }
            busy = false
            message = result.getOrElse { it.message ?: "Gagal menerapkan mode Google" }
        }
    }

    fun openMicroGSettings() {
        val space = selectedSpace ?: return
        runEngine(
            onFailure = {
                message = "microG belum terinstall di ${space.name}. " +
                    "Terapkan mode Google dulu ya."
            }
        ) {
            BlackBoxEngine.launchClone(context, space, MicroGInstaller.GMS_PACKAGE)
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
                onFailure(result.exceptionOrNull()?.message)
            }
        }
    }

    private fun updateSpaces(newSpaces: List<Space>) {
        spaces = newSpaces
        repository.save(newSpaces)
    }
}
