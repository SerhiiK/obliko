package app.obliko

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val ledgerColors = lightColorScheme(
    primary = Color(0xFF17443D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F49A),
    onPrimaryContainer = Color(0xFF173D2D),
    secondaryContainer = Color(0xFFE0EFE8),
    onSecondaryContainer = Color(0xFF17443D),
    background = Color(0xFFF7F9F6),
    surface = Color(0xFFF7F9F6),
    onSurface = Color(0xFF162822),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = ledgerColors) { AccountsScreen() }
        }
    }
}
