package app.freespace.ui.spaces

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.engine.CloneApp
import app.freespace.engine.GoogleMode
import app.freespace.engine.Space
import app.freespace.state.FreespaceState
import app.freespace.ui.components.AbiChip
import app.freespace.ui.components.AppIcon
import app.freespace.ui.components.EmptyState
import app.freespace.ui.components.SectionHeader

@Composable
fun SpacesScreen(state: FreespaceState) {
    var showAddSpace by remember { mutableStateOf(false) }
    val selected = state.selectedSpace

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Space kamu",
                    subtitle = "Tiap space terisolasi: data, akun, dan Google sendiri."
                )
                Button(onClick = { showAddSpace = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 2.dp))
                    Text("Space")
                }
            }
        }

        items(state.spaces, key = { it.id }) { space ->
            val isSelected = space.id == selected?.id
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { state.selectSpace(space) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = if (isSelected) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(space.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${space.clones.size} clone • Google: ${space.googleMode.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Text(
                            "Dipilih",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (selected != null) {
            item {
                SpaceDetailCard(
                    space = selected,
                    onSpaceChange = state::updateSpace,
                    onApplyGoogleMode = state::applyGoogleMode,
                    onOpenMicroGSettings = state::openMicroGSettings,
                    onLaunchClone = state::launchClone,
                    onRemoveClone = state::removeClone
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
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
                    placeholder = { Text("Mis. Kerja, Game, Cadangan") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.addSpace(name)
                        showAddSpace = false
                    }
                ) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSpace = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SpaceDetailCard(
    space: Space,
    onSpaceChange: (Space) -> Unit,
    onApplyGoogleMode: () -> Unit,
    onOpenMicroGSettings: () -> Unit,
    onLaunchClone: (CloneApp) -> Unit,
    onRemoveClone: (CloneApp) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(space.name, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Mode Google / Play Services",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            GoogleMode.entries.forEach { mode ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    onClick = { onSpaceChange(space.copy(googleMode = mode)) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (space.googleMode == mode) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = space.googleMode == mode,
                            onClick = { onSpaceChange(space.copy(googleMode = mode)) }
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
                Text("Konfigurasi microG", style = MaterialTheme.typography.titleMedium)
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

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onApplyGoogleMode, modifier = Modifier.weight(1f)) {
                    Text("Terapkan mode Google")
                }
                if (space.googleMode == GoogleMode.MICROG) {
                    FilledTonalButton(onClick = onOpenMicroGSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 2.dp))
                        Text("microG")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Clone di space ini", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (space.clones.isEmpty()) {
                EmptyState(
                    title = "Masih kosong",
                    subtitle = "Clone aplikasi dari tab Aplikasi untuk mengisi space ini."
                )
            } else {
                space.clones.forEach { clone ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(clone.packageName, clone.label)
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clone.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                clone.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AbiChip(clone.abi)
                        IconButton(onClick = { onLaunchClone(clone) }) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Buka ${clone.label}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onRemoveClone(clone) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Hapus ${clone.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
