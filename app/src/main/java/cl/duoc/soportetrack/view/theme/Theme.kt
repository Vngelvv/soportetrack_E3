package cl.duoc.soportetrack.view.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ===== Identidad visual propia del equipo =====
// Azul (confianza / soporte técnico) + turquesa (acción) sobre un fondo gris muy claro.
// Los colores tienen buen contraste con el texto (accesibilidad).
val AzulSoporte = Color(0xFF0B3D91)
val AzulClaro = Color(0xFFD9E4FF)
val Turquesa = Color(0xFF12A4B5)
val TurquesaClaro = Color(0xFFCDF3F6)
val FondoApp = Color(0xFFF4F7FB)
val RojoError = Color(0xFFB3261E)

private val colores = lightColorScheme(
    primary = AzulSoporte,
    onPrimary = Color.White,
    primaryContainer = AzulClaro,
    onPrimaryContainer = Color(0xFF001A43),
    secondary = Turquesa,
    onSecondary = Color.White,
    secondaryContainer = TurquesaClaro,
    onSecondaryContainer = Color(0xFF00363D),
    background = FondoApp,
    surface = Color.White,
    surfaceVariant = Color(0xFFE6ECF5),
    error = RojoError,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

@Composable
fun SoporteTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colores,
        typography = Typography(),
        content = content
    )
}
