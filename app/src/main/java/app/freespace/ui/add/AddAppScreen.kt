package app.freespace.ui.add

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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.engine.Space
import app.freespace.state.FreespaceState
import app.freespace.ui.components.AbiChip
import app.freespace.ui.components.AppIcon
import app.freespace.ui.components.EmptyState
import app.freespace.ui.components.SectionHeader

/** Layar tambah aplikasi: pilih aplikasi host untuk di-clone (maks 5x). */
@Composable
fun AddAppScreen(
    state: FreespaceState,
    onAdded: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filteredApps = state.installedApps.filter {
        search.isBlank() ||
            it.label.contains(search, ignoreCase = true) ||
            it.packageName.contains(search, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            SectionHeader(
                title = "Tambah aplikasi",
                subtitle = "Aplikasi yang sama bisa di-clone sampai " +
                    "${Space.MAX_COPIES_PER_APP} kali."
            )
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Cari aplikasi") },
                placeholder = { Text("Nama atau package…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
        }

        if (state.loadingApps) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Memuat aplikasi & memeriksa arsitekturnya…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                EmptyState(
                    title = "Tidak ketemu",
                    subtitle = "Coba kata kunci lain, atau periksa ejaannya."
                )
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val count = state.space.cloneCount(app.packageName)
                val full = count >= Space.MAX_COPIES_PER_APP
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                        AppIcon(app.packageName, app.label)
                        Spacer(Modifier.padding(horizontal = 8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (count == 0) {
                                    app.packageName
                                } else {
                                    "$count/${Space.MAX_COPIES_PER_APP} clone"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            AbiChip(app.abi)
                        }
                        if (full) {
                            FilledTonalButton(onClick = {}, enabled = false) {
                                Text("Maks 5")
                            }
                        } else {
                            Button(
                                onClick = { state.addClone(app, onAdded) },
                                enabled = !state.busy
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 2.dp))
                                Text("Tambah")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
