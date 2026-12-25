package app.freespace.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import app.freespace.state.FreespaceState
import app.freespace.ui.apps.AppsScreen
import app.freespace.ui.home.HomeScreen
import app.freespace.ui.spaces.SpacesScreen

private data class Destination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    Destination("Beranda", Icons.Rounded.Home),
    Destination("Space", Icons.Rounded.Layers),
    Destination("Aplikasi", Icons.Rounded.Apps)
)

/** Kerangka utama freespace: top bar, tab bawah, dan snackbar pesan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreespaceApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { FreespaceState(context, scope) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        state.consumeMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("freespace", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        bottomBar = {
            NavigationBar {
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(destination.icon, contentDescription = destination.label)
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(padding)
        ) {
            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.padding(horizontal = 20.dp))
            }
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 24 })
                        .togetherWith(
                            fadeOut(tween(180)) +
                                slideOutHorizontally(tween(180)) { -it / 24 }
                        )
                },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(
                        state = state,
                        onOpenSpaces = { selectedTab = 1 },
                        onOpenApps = { selectedTab = 2 }
                    )
                    1 -> SpacesScreen(state = state)
                    else -> AppsScreen(state = state)
                }
            }
        }
    }
}
