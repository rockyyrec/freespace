package app.freespace.support32

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.freespace.engine.AbiInspector

/**
 * APK pendamping 32-bit freespace.
 *
 * Modul ini menjadi host proses 32-bit (armeabi-v7a) untuk clone aplikasi
 * 32-bit, karena satu proses Android hanya dapat berjalan dalam satu ABI.
 * Engine virtualisasi 32-bit dipasang di modul ini pada tahap integrasi.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Support32Screen()
            }
        }
    }
}

@Composable
private fun Support32Screen() {
    val deviceAbi = remember { AbiInspector.deviceAbi() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            "freespace 32Bit Support",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Pendamping ini memungkinkan freespace menjalankan clone aplikasi " +
                "32-bit (armeabi-v7a) di perangkat yang masih mendukung ABI 32-bit."
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (deviceAbi.canRun32Bit) {
                "Perangkat ini mendukung 32-bit: " +
                    deviceAbi.supported32.joinToString()
            } else {
                "Perangkat ini 64-bit only, jadi aplikasi 32-bit tidak dapat " +
                    "berjalan native di sini."
            }
        )
    }
}
