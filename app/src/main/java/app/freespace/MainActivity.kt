package app.freespace

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.engine.AbiInspector
import app.freespace.engine.AppAbi
import app.freespace.engine.CloneApp
import app.freespace.engine.GoogleMode
import app.freespace.engine.BlackBoxEngine
import app.freespace.engine.MicroGInstaller
import app.freespace.engine.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val abi: AppAbi
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                FreespaceApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreespaceApp() {
    val context = LocalContext.current
    val repository = remember { SpaceRepository(context) }
    var spaces by remember { mutableStateOf(repository.load()) }
    var selectedSpaceId by remember { mutableStateOf(spaces.firstOrNull()?.id) }
    var message by remember { mutableStateOf<String?>(null) }
    var showAddSpace by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val deviceAbi = remember { AbiInspector.deviceAbi() }
    val support32Installed = remember {
        try {
            context.packageManager.getPackageInfo(SUPPORT32_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) { loadInstalledApps(context.packageManager) }
        loadingApps = false
    }

    fun updateSpaces(newSpaces: List<Space>) {
        spaces = newSpaces
        repository.save(newSpaces)
    }

    fun updateSpace(updated: Space) {
        updateSpaces(spaces.map { if (it.id == updated.id) updated else it })
    }

    val selectedSpace = spaces.firstOrNull { it.id == selectedSpaceId } ?: spaces.firstOrNull()

    Scaffold(
        topBar = { TopAppBar(title = { Text("freespace") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Perangkat ini", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "64-bit: " +
                                if (deviceAbi.canRun64Bit) {
                                    deviceAbi.supported64.joinToString()
                                } else {
                                    "tidak didukung"
                                }
                        )
                        Text(
                            "32-bit: " +
                                if (deviceAbi.canRun32Bit) {
                                    deviceAbi.supported32.joinToString()
                                } else {
                                    "tidak didukung (perangkat 64-bit only)"
                                }
                        )
                        Text(
                            "Pendamping 32-bit: " +
                                if (support32Installed) "terinstall" else "belum terinstall"
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (busy) {
                                "Engine BlackBox: sedang bekerja…"
                            } else {
                                "Engine BlackBox: siap"
                            }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Space", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { showAddSpace = true }) { Text("Tambah space") }
                }
            }

            items(spaces, key = { it.id }) { space ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedSpaceId = space.id }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(space.name, fontWeight = FontWeight.Bold)
                        Text(
                            "${space.clones.size} clone • Google: ${space.googleMode.label}" +
                                if (space.id == selectedSpace?.id) " • dipilih" else ""
                        )
                    }
                }
            }

            if (selectedSpace != null) {
                item {
                    SpaceDetail(
                        space = selectedSpace,
                        onSpaceChange = ::updateSpace,
                        onLaunchClone = { clone ->
                            busy = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    BlackBoxEngine.launchClone(
                                        context,
                                        selectedSpace,
                                        clone.packageName
                                    )
                                }
                                busy = false
                                result.exceptionOrNull()?.let {
                                    message = it.message ?: "Gagal menjalankan ${clone.label}"
                                }
                            }
                        },
                        onRemoveClone = { clone ->
                            busy = true
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    BlackBoxEngine.removeClone(
                                        context,
                                        selectedSpace,
                                        clone.packageName
                                    )
                                }
                                updateSpace(
                                    selectedSpace.copy(
                                        clones = selectedSpace.clones.filterNot {
                                            it.packageName == clone.packageName
                                        }
                                    )
                                )
                                busy = false
                            }
                        },
                        onApplyGoogleMode = {
                            busy = true
                            message = if (selectedSpace.googleMode == GoogleMode.MICROG) {
                                "Mengunduh dan menginstall microG ke ${selectedSpace.name}… " +
                                    "Ini bisa memakan waktu dan data (±110 MB)."
                            } else {
                                "Menerapkan mode Google ke ${selectedSpace.name}…"
                            }
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    BlackBoxEngine.applyGoogleMode(context, selectedSpace)
                                }
                                busy = false
                                message = result.getOrElse {
                                    it.message ?: "Gagal menerapkan mode Google"
                                }
                            }
                        },
                        onOpenMicroGSettings = {
                            busy = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    BlackBoxEngine.launchClone(
                                        context,
                                        selectedSpace,
                                        MicroGInstaller.GMS_PACKAGE
                                    )
                                }
                                busy = false
                                result.exceptionOrNull()?.let {
                                    message = "microG belum terinstall di " +
                                        "${selectedSpace.name}. Terapkan mode Google dulu ya."
                                }
                            }
                        }
                    )
                }
            }

            item {
                Column {
                    Text("Clone aplikasi", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Cari aplikasi") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    if (loadingApps) {
                        Spacer(Modifier.height(8.dp))
                        Text("Memuat daftar aplikasi…")
                    }
                }
            }

            val filteredApps = installedApps.filter {
                search.isBlank() ||
                    it.label.contains(search, ignoreCase = true) ||
                    it.packageName.contains(search, ignoreCase = true)
            }

            items(filteredApps, key = { it.packageName }) { app ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, fontWeight = FontWeight.Bold)
                            Text(app.packageName)
                            Text("Arsitektur: ${app.abi.label}")
                        }
                        Button(
                            onClick = {
                                val space = selectedSpace
                                if (space == null) {
                                    message = "Buat space dulu ya."
                                } else if (space.clones.any { it.packageName == app.packageName }) {
                                    message = "${app.label} sudah ada di ${space.name}."
                                } else {
                                    busy = true
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            BlackBoxEngine.installClone(
                                                context,
                                                space,
                                                app.packageName
                                            )
                                        }
                                        busy = false
                                        if (result.isSuccess) {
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
                                        } else {
                                            message = result.exceptionOrNull()?.message
                                                ?: "Gagal clone ${app.label}"
                                        }
                                    }
                                }
                            }
                        ) {
                            Text("Clone")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddSpace) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSpace = false },
            title = { Text("Space baru") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama space") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val space = Space(
                            id = UUID.randomUUID().toString(),
                            name = name.ifBlank { "Space ${spaces.size + 1}" },
                            userId = (spaces.maxOfOrNull { it.userId } ?: -1) + 1
                        )
                        scope.launch(Dispatchers.IO) {
                            BlackBoxEngine.ensureUser(space)
                        }
                        updateSpaces(spaces + space)
                        selectedSpaceId = space.id
                        showAddSpace = false
                    }
                ) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSpace = false }) { Text("Batal") }
            }
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("freespace") },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { message = null }) { Text("Oke") }
            }
        )
    }
}

@Composable
private fun SpaceDetail(
    space: Space,
    onSpaceChange: (Space) -> Unit,
    onLaunchClone: (CloneApp) -> Unit,
    onRemoveClone: (CloneApp) -> Unit,
    onApplyGoogleMode: () -> Unit,
    onOpenMicroGSettings: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(space.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Mode Google / Play Services", fontWeight = FontWeight.Bold)

            GoogleMode.entries.forEach { mode ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = space.googleMode == mode,
                        onClick = { onSpaceChange(space.copy(googleMode = mode)) }
                    )
                    Column {
                        Text(mode.label)
                        Text(mode.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (space.googleMode == GoogleMode.MICROG) {
                Spacer(Modifier.height(12.dp))
                Text("Konfigurasi microG", fontWeight = FontWeight.Bold)
                MicroGSwitch(
                    label = "Akun Google",
                    checked = space.microG.accountEnabled,
                    onCheckedChange = {
                        onSpaceChange(space.copy(microG = space.microG.copy(accountEnabled = it)))
                    }
                )
                MicroGSwitch(
                    label = "Push notification (FCM)",
                    checked = space.microG.pushNotifications,
                    onCheckedChange = {
                        onSpaceChange(
                            space.copy(microG = space.microG.copy(pushNotifications = it))
                        )
                    }
                )
                MicroGSwitch(
                    label = "Lokasi (UnifiedNlp)",
                    checked = space.microG.location,
                    onCheckedChange = {
                        onSpaceChange(space.copy(microG = space.microG.copy(location = it)))
                    }
                )
                MicroGSwitch(
                    label = "Registrasi perangkat",
                    checked = space.microG.deviceRegistration,
                    onCheckedChange = {
                        onSpaceChange(
                            space.copy(microG = space.microG.copy(deviceRegistration = it))
                        )
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApplyGoogleMode) { Text("Terapkan mode Google") }
                if (space.googleMode == GoogleMode.MICROG) {
                    Button(onClick = onOpenMicroGSettings) { Text("Pengaturan microG") }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Clone di space ini", fontWeight = FontWeight.Bold)
            if (space.clones.isEmpty()) {
                Text("Belum ada clone. Pilih aplikasi di bawah untuk di-clone.")
            } else {
                space.clones.forEach { clone ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clone.label)
                            Text(
                                "${clone.packageName} • ${clone.abi.label}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { onLaunchClone(clone) }) { Text("Buka") }
                        TextButton(onClick = { onRemoveClone(clone) }) { Text("Hapus") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroGSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun loadInstalledApps(packageManager: PackageManager): List<InstalledApp> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolveInfos = packageManager.queryIntentActivities(launcherIntent, 0)
    return resolveInfos
        .mapNotNull { resolveInfo ->
            val info: ApplicationInfo = resolveInfo.activityInfo?.applicationInfo
                ?: return@mapNotNull null
            if (info.packageName == "app.freespace" ||
                info.packageName == SUPPORT32_PACKAGE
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

private const val SUPPORT32_PACKAGE = "app.freespace.support32"
