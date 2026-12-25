package app.freespace.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.freespace.engine.CloneApp
import app.freespace.state.FreespaceState
import app.freespace.ui.components.AppIcon
import app.freespace.ui.components.GradientHeader
import app.freespace.ui.components.SectionHeader

/**
 * Beranda freespace: satu-satunya layar utama.
 *
 * Clone ditampilkan sebagai grid seperti launcher; tombol + menambah
 * aplikasi. Ketuk clone untuk membuka, tekan lama untuk menu
 * (pengaturan microG clone itu / hapus).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: FreespaceState,
    onAddApp: () -> Unit
) {
    val clones = state.space.clones

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            GradientHeader(
                title = "Halo, santai aja",
                subtitle = "Satu space untuk semua clone. Aplikasi yang sama " +
                    "bisa di-clone sampai 5 kali, datanya terpisah."
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(
                title = "Aplikasi clone",
                subtitle = if (clones.isEmpty()) {
                    "Belum ada clone. Ketuk tombol + untuk menambah."
                } else {
                    "${clones.size} clone • Google: ${state.space.googleMode.label} • " +
                        "tekan lama untuk menu"
                }
            )
        }

        items(clones, key = { it.instanceId }) { clone ->
            CloneTile(
                clone = clone,
                showCopyBadge = state.space.cloneCount(clone.packageName) > 1,
                onLaunch = { state.launchClone(clone) },
                onMicroGSettings = { state.openMicroGSettings(clone) },
                onRemove = { state.removeClone(clone) }
            )
        }

        item(key = "add") {
            AddTile(onClick = onAddApp)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneTile(
    clone: CloneApp,
    showCopyBadge: Boolean,
    onLaunch: () -> Unit,
    onMicroGSettings: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = { menuExpanded = true }
            )
            .padding(vertical = 8.dp)
    ) {
        Box {
            AppIcon(clone.packageName, clone.label)
            if (showCopyBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        clone.copyNumber.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            clone.label,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Buka") },
                onClick = {
                    menuExpanded = false
                    onLaunch()
                }
            )
            DropdownMenuItem(
                text = { Text("Pengaturan microG") },
                onClick = {
                    menuExpanded = false
                    onMicroGSettings()
                }
            )
            DropdownMenuItem(
                text = { Text("Hapus clone") },
                onClick = {
                    menuExpanded = false
                    onRemove()
                }
            )
        }
    }
}

@Composable
private fun AddTile(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Card(
            onClick = onClick,
            modifier = Modifier
                .size(52.dp)
                .aspectRatio(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Tambah aplikasi",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Tambah",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}
