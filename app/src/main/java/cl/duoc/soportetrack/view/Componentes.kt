package cl.duoc.soportetrack.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.soportetrack.model.Estados

// Selección de una opción usando solo Button + Text (componentes de las guías)
@Composable
fun SelectorOpciones(
    titulo: String,
    opciones: List<String>,
    seleccion: String,
    onSeleccionar: (String) -> Unit,
    error: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = titulo, style = MaterialTheme.typography.titleSmall)
        opciones.forEach { opcion ->
            Button(
                onClick = { onSeleccionar(opcion) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (opcion == seleccion) "✓ $opcion" else opcion)
            }
        }
        error?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }
    }
}

// Diferenciación visual de los estados (sección 3.3)
fun colorEstado(estado: String): Color {
    return when (estado) {
        Estados.RECIBIDA -> Color(0xFF0D47A1)
        Estados.EN_REVISION -> Color(0xFF4A148C)
        Estados.PENDIENTE_INFO -> Color(0xFFB45309)
        Estados.ASIGNADA -> Color(0xFF006064)
        Estados.EN_PROCESO -> Color(0xFF1B5E20)
        Estados.RESUELTA -> Color(0xFF2E7D32)
        Estados.CERRADA -> Color(0xFF424242)
        Estados.CANCELADA -> Color(0xFFB71C1C)
        else -> Color.Black
    }
}

@Composable
fun InsigniaEstado(estado: String) {
    Text(
        text = "● $estado",
        color = colorEstado(estado),
        style = MaterialTheme.typography.titleSmall
    )
}
