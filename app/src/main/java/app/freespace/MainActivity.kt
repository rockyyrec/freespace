package app.freespace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.freespace.ui.FreespaceApp
import app.freespace.ui.theme.FreespaceTheme

/** Entry point freespace. Seluruh UI ada di [FreespaceApp]. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FreespaceTheme {
                FreespaceApp()
            }
        }
    }
}
