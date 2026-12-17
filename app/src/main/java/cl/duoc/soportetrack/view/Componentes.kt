package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.soportetrack.R
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.view.theme.AzulSoporte

// ===================================================================
//  Componentes reutilizables (Material Design 3)
// ===================================================================

// Campo de texto con retroalimentación visual por campo:
//  - ícono a la izquierda que indica qué se escribe
//  - borde y etiqueta rojos (isError) + ícono de error a la derecha
//  - mensaje de error que aparece con animación (AnimatedVisibility)
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    modifier: Modifier = Modifier,
    esClave: Boolean = false,
    mostrarClave: Boolean = false,
    onMostrarClave: (() -> Unit)? = null,
    teclado: KeyboardType = KeyboardType.Text,
    lineas: Int = 1,
    ayuda: String? = null
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            if (error != null) {
                Icon(Icons.Filled.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
            } else if (esClave && onMostrarClave != null) {
                IconButton(onClick = onMostrarClave) {
                    Icon(
                        if (mostrarClave) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (mostrarClave) "Ocultar contraseña" else "Mostrar contraseña"
                    )
                }
            }
        },
        isError = error != null,
        supportingText = {
            // El texto de error entra y sale con animación
            AnimatedVisibility(visible = error != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Text(text = error ?: "", color = MaterialTheme.colorScheme.error)
            }
            if (error == null && ayuda != null) {
                Text(ayuda)
            }
        },
        visualTransformation = if (esClave && !mostrarClave) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (esClave) KeyboardType.Password else teclado),
        singleLine = lineas == 1,
        minLines = lineas,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("campo_$etiqueta")
    )
}

// Botón principal que muestra un indicador de carga mientras trabaja (AnimatedContent)
@Composable
fun BotonCarga(
    texto: String,
    cargando: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        AnimatedContent(targetState = cargando, label = "botonCarga") { enCurso ->
            if (enCurso) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Procesando...")
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icono != null) {
                        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(texto)
                }
            }
        }
    }
}

// Mensaje (éxito o error) que aparece y desaparece con animación
@Composable
fun MensajeAnimado(texto: String?, esError: Boolean) {
    AnimatedVisibility(visible = texto != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        val fondo = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
        val color = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
        Surface(color = fondo, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (esError) Icons.Filled.Error else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = color
                )
                Spacer(Modifier.width(8.dp))
                Text(text = texto ?: "", color = color)
            }
        }
    }
}

// Tarjeta con título para agrupar información (jerarquía visual)
@Composable
fun Seccion(
    titulo: String,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}

// Logo propio del equipo (res/drawable/logo_soportetrack.xml) sobre un círculo azul
@Composable
fun LogoApp(tamano: Dp = 96.dp) {
    Box(
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(AzulSoporte),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_soportetrack),
            contentDescription = "Logo SoporteTrack",
            modifier = Modifier.size(tamano)
        )
    }
}

// Selección de una opción con chips de Material 3 (se adaptan al ancho de la pantalla)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorOpciones(
    titulo: String,
    opciones: List<String>,
    seleccion: String,
    onSeleccionar: (String) -> Unit,
    error: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleSmall,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { opcion ->
                FilterChip(
                    selected = opcion == seleccion,
                    onClick = { onSeleccionar(opcion) },
                    label = { Text(opcion) }
                )
            }
        }
        AnimatedVisibility(visible = error != null) {
            Text(text = error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Diferenciación visual de los estados (sección 3.3)
fun colorEstado(estado: String): Color {
    return when (estado) {
        Estados.RECIBIDA -> Color(0xFF0D47A1)
        Estados.EN_REVISION -> Color(0xFF6A1B9A)
        Estados.PENDIENTE_INFO -> Color(0xFFB45309)
        Estados.ASIGNADA -> Color(0xFF00838F)
        Estados.EN_PROCESO -> Color(0xFF1B5E20)
        Estados.RESUELTA -> Color(0xFF2E7D32)
        Estados.CERRADA -> Color(0xFF424242)
        Estados.CANCELADA -> Color(0xFFB71C1C)
        else -> Color.Black
    }
}

// Insignia del estado: el color cambia con animación cuando la solicitud cambia de estado
@Composable
fun InsigniaEstado(estado: String) {
    val color by animateColorAsState(targetValue = colorEstado(estado), label = "colorEstado")
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = "● $estado",
            color = color,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
