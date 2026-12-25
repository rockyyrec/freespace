package app.freespace.ui.home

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.state.FreespaceState
import app.freespace.ui.components.AppIcon
import app.freespace.ui.components.EmptyState
import app.freespace.ui.components.GradientHeader
import app.freespace.ui.components.SectionHeader

@Composable
fun HomeScreen(
    state: FreespaceState,
    onOpenSpaces: () -> Unit,
    onOpenApps: () -> Unit
) {
    val totalClones = state.spaces.sumOf { it.clones.size }
    val selected = state.selectedSpace

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            GradientHeader(
                title = "Halo, santai aja 🌿",
                subtitle = "Clone aplikasi, atur Google per space, " +
                    "semua tetap rapi di freespace."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    value = state.spaces.size.toString(),
                    label = "Space",
                    onClick = onOpenSpaces
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    value = totalClones.toString(),
                    label = "Clone",
                    onClick = onOpenSpaces
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    value = state.installedApps.size.toString(),
                    label = "Aplikasi",
                    onClick = onOpenApps
                )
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

        item {
            SectionHeader(
                title = selected?.let { "Clone di ${it.name}" } ?: "Clone",
                subtitle = selected?.let { "Mode Google: ${it.googleMode.label}" }
            )
        }

        if (selected == null || selected.clones.isEmpty()) {
            item {
                EmptyState(
                    title = "Belum ada clone di sini",
                    subtitle = "Buka tab Aplikasi, pilih yang mau di-clone, selesai."
                )
            }
        } else {
            items(selected.clones, key = { it.packageName }) { clone ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { state.launchClone(clone) },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(clone.packageName, clone.label)
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                clone.label,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${clone.abi.label} • ketuk untuk membuka",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
