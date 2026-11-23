package cl.duoc.soportetrack.view.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Tema Material 3 base del proyecto (plantilla de Android Studio simplificada)
@Composable
fun SoporteTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(),
        content = content
    )
}
