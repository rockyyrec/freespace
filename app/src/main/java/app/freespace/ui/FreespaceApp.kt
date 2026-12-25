package app.freespace.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.state.FreespaceState
import app.freespace.ui.add.AddAppScreen
import app.freespace.ui.home.HomeScreen
import app.freespace.ui.settings.SettingsScreen

private enum class Screen { HOME, ADD_APP, SETTINGS }

/**
 * Kerangka freespace: satu layar Beranda, tombol setting di header.
 * Layar Tambah Aplikasi dan Pengaturan dibuka dari Beranda.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreespaceApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { FreespaceState(context, scope) }
    var screen by remember { mutableStateOf(Screen.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        state.consumeMessage()
    }

    BackHandler(enabled = screen != Screen.HOME) {
        screen = Screen.HOME
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (screen) {
                            Screen.HOME -> "freespace"
                            Screen.ADD_APP -> "Tambah aplikasi"
                            Screen.SETTINGS -> "Pengaturan"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (screen != Screen.HOME) {
                        IconButton(onClick = { screen = Screen.HOME }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    }
                },
                actions = {
                    if (screen == Screen.HOME) {
                        IconButton(onClick = { screen = Screen.SETTINGS }) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = "Pengaturan"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (state.busy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 24 })
                        .togetherWith(
                            fadeOut(tween(180)) +
                                slideOutHorizontally(tween(180)) { -it / 24 }
                        )
                },
                label = "screenTransition"
            ) { current ->
                when (current) {
                    Screen.HOME -> HomeScreen(
                        state = state,
                        onAddApp = { screen = Screen.ADD_APP }
                    )
                    Screen.ADD_APP -> AddAppScreen(
                        state = state,
                        onAdded = { screen = Screen.HOME }
                    )
                    Screen.SETTINGS -> SettingsScreen(state = state)
                }
            }
        }
    }
}
