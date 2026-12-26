package app.freespace.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.engine.GoogleMode
import app.freespace.state.FreespaceState
import app.freespace.ui.components.SectionHeader

/**
 * Pengaturan freespace: mode Google / Play Services, konfigurasi microG,
 * dan status perangkat. Dibuka dari tombol setting di header Beranda.
 */
@Composable
fun SettingsScreen(state: FreespaceState) {
    val space = state.space

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SectionHeader(
                title = "Pengaturan",
                subtitle = "Mode Google berlaku untuk semua clone; " +
                    "clone baru otomatis mengikuti pengaturan ini."
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Mode Google / Play Services",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    GoogleMode.entries.forEach { mode ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            onClick = {
                                state.updateSpace(space.copy(googleMode = mode))
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (space.googleMode == mode) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                        .copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                        .copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp, vertical = 10.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = space.googleMode == mode,
                                    onClick = {
                                        state.updateSpace(space.copy(googleMode = mode))
                                    }
                                )
                                Column {
                                    Text(mode.label, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (space.googleMode == GoogleMode.MICROG) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Konfigurasi microG",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "microG bersifat universal: satu akun dan satu " +
                                "konfigurasi untuk semua clone. Login sekali " +
                                "di pengaturan microG universal, lalu tekan " +
                                "\"Terapkan ke semua clone\" agar sinkron ke " +
                                "semua aplikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MicroGSwitch(
                            label = "Akun Google",
                            checked = space.microG.accountEnabled,
                            onCheckedChange = {
                                state.updateSpace(
                                    space.copy(
                                        microG = space.microG.copy(accountEnabled = it)
                                    )
                                )
                            }
                        )
                        MicroGSwitch(
                            label = "Push notification (FCM)",
                            checked = space.microG.pushNotifications,
                            onCheckedChange = {
                                state.updateSpace(
                                    space.copy(
                                        microG = space.microG.copy(
                                            pushNotifications = it
                                        )
                                    )
                                )
                            }
                        )
                        MicroGSwitch(
                            label = "Lokasi (UnifiedNlp)",
                            checked = space.microG.location,
                            onCheckedChange = {
                                state.updateSpace(
                                    space.copy(
                                        microG = space.microG.copy(location = it)
                                    )
                                )
                            }
                        )
                        MicroGSwitch(
                            label = "Registrasi perangkat",
                            checked = space.microG.deviceRegistration,
                            onCheckedChange = {
                                state.updateSpace(
                                    space.copy(
                                        microG = space.microG.copy(
                                            deviceRegistration = it
                                        )
                                    )
                                )
                            }
                        )
                    }

                    if (space.googleMode == GoogleMode.MICROG) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { state.openMicroGSettings() },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pengaturan microG universal")
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = state::applyGoogleModeToAll,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Terapkan ke semua clone (${space.clones.size})")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Meta Services",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Untuk clone Facebook, Instagram, WhatsApp, " +
                            "Messenger, dan Threads: Meta Services, Meta " +
                            "App Manager, dan Meta App Installer dari " +
                            "perangkat ikut diinstall ke dalam clone agar " +
                            "login dan notifikasi lintas aplikasi Meta " +
                            "tetap kompatibel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (state.metaServicesOnDevice > 0) {
                            "Terdeteksi ${state.metaServicesOnDevice} dari 3 " +
                                "paket Meta Services di perangkat ini."
                        } else {
                            "Perangkat ini tidak memiliki Meta Services " +
                                "preinstall. Clone aplikasi Meta tetap " +
                                "berjalan tanpanya."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MicroGSwitch(
                        label = "Install Meta Services ke clone aplikasi Meta",
                        checked = space.metaServicesEnabled,
                        onCheckedChange = {
                            state.updateSpace(
                                space.copy(metaServicesEnabled = it)
                            )
                        }
                    )
                    Text(
                        "Clone baru langsung mengikuti pengaturan ini. " +
                            "Untuk clone yang sudah ada, gunakan tombol " +
                            "\"Terapkan ke semua clone\" di atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Data clone",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Clone mulai dengan data baru dan akun terpisah. " +
                            "Resource eksternal (Android/data dan " +
                            "Android/obb) dapat disalin dari aplikasi " +
                            "asli saat clone dibuat, agar game besar " +
                            "seperti Mobile Legends tidak mengunduh ulang " +
                            "datanya. Login/akun tetap harus masuk lagi " +
                            "di clone. Penyalinan memakai ruang " +
                            "penyimpanan tambahan sebesar data tersebut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MicroGSwitch(
                        label = "Salin data eksternal saat clone dibuat",
                        checked = space.copyExternalDataEnabled,
                        onCheckedChange = {
                            state.updateSpace(
                                space.copy(copyExternalDataEnabled = it)
                            )
                        }
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Diagnostik browser & microG",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.diagnostics.ifBlank { "Memeriksa…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Button(
                            onClick = state::refreshDiagnostics,
                            enabled = !state.busy
                        ) {
                            Text("Periksa lagi")
                        }
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Button(
                            onClick = state::dumpDebugLog,
                            enabled = !state.busy
                        ) {
                            Text("Tulis log debug")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Error dan crash dicatat otomatis ke " +
                            "Android/data/app.freespace/files/debug/" +
                            "freespace-debug.txt. Setelah mencoba membuka " +
                            "Chrome atau menambah akun microG, tekan " +
                            "\"Tulis log debug\" lalu kirim file itu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.padding(horizontal = 6.dp))
                        Text(
                            "Perangkat ini",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DeviceRow(
                        label = "64-bit",
                        value = if (state.deviceAbi.canRun64Bit) {
                            state.deviceAbi.supported64.joinToString()
                        } else {
                            "tidak didukung"
                        },
                        ok = state.deviceAbi.canRun64Bit
                    )
                    DeviceRow(
                        label = "32-bit",
                        value = if (state.deviceAbi.canRun32Bit) {
                            state.deviceAbi.supported32.joinToString()
                        } else {
                            "tidak didukung (64-bit only)"
                        },
                        ok = state.deviceAbi.canRun32Bit
                    )
                    DeviceRow(
                        label = "Pendamping 32-bit",
                        value = if (state.support32Installed) {
                            "terinstall"
                        } else {
                            "belum terinstall"
                        },
                        ok = state.support32Installed
                    )
                    DeviceRow(
                        label = "Engine BlackBox",
                        value = if (state.busy) "sedang bekerja…" else "siap",
                        ok = true
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MicroGSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DeviceRow(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (ok) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
