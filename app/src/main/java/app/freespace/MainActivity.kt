package app.freespace

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.freespace.ui.FreespaceApp
import app.freespace.ui.theme.FreespaceTheme

/** Entry point freespace. Seluruh UI ada di [FreespaceApp]. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Untuk menyalin data eksternal aplikasi saat clone dibuat
        // (Android/data host). Di Android baru akses ini terbatas dan
        // penyalinan akan dilewati bila tidak diizinkan.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2 &&
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                1001
            )
        }
        setContent {
            FreespaceTheme {
                FreespaceApp()
            }
        }
    }
}
