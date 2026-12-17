package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.Categorias
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel
import coil.compose.AsyncImage

@Composable
fun NuevaSolicitudScreen(
    navController: NavController,
    viewModel: NuevaSolicitudViewModel,
    solicitudesViewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val sesion by solicitudesViewModel.estado.collectAsState()
    val usuario = sesion.usuario
    var verArchivosPrueba by remember { mutableStateOf(false) }

    // Recursos nativos: cámara y galería
    val fotos = rememberAccionesFoto(
        onFoto = viewModel::onFotoSeleccionada,
        onError = viewModel::onErrorRecurso
    )

    fun volver() {
        viewModel.salirDelFormulario()
        navController.popBackStack()
    }

    Scaffold(topBar = { BarraSuperior("Nueva solicitud") { volver() } }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Control de acceso: solo los roles que pueden crear solicitudes (Cliente)
            if (usuario == null || !usuario.rol().puedeCrearSolicitudes()) {
                Text(
                    text = "Solo el perfil Cliente puede registrar solicitudes",
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(onClick = { navController.popBackStack() }) { Text("Volver") }
                return@Column
            }

            CampoTexto(
                valor = estado.titulo,
                onCambio = viewModel::onTituloChange,
                etiqueta = "Título",
                icono = Icons.Filled.Title,
                error = estado.errores.titulo,
                ayuda = "${estado.titulo.length}/60"
            )

            CampoTexto(
                valor = estado.descripcion,
                onCambio = viewModel::onDescripcionChange,
                etiqueta = "Descripción de la necesidad",
                icono = Icons.Filled.Description,
                error = estado.errores.descripcion,
                lineas = 3,
                ayuda = "${estado.descripcion.length}/500"
            )

            SelectorOpciones(
                titulo = "Categoría",
                opciones = Categorias.todas,
                seleccion = estado.categoria,
                onSeleccionar = viewModel::onCategoriaChange,
                error = estado.errores.categoria
            )

            // Catálogo de servicios desde ms-catalogo
            Seccion(titulo = "Servicio relacionado") {
                Text(
                    text = if (estado.catalogoDesdeServidor) "Catálogo actualizado desde el servidor" else "Catálogo local (servidor no disponible)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (estado.catalogoDesdeServidor) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
                SelectorOpciones(
                    titulo = "Elige el tipo de servicio",
                    opciones = estado.servicios.map { it.nombre },
                    seleccion = estado.servicio,
                    onSeleccionar = viewModel::onServicioChange,
                    error = estado.errores.servicio
                )
                estado.servicios.find { it.nombre == estado.servicio }?.let { servicio ->
                    if (servicio.descripcion.isNotBlank()) {
                        Text("${servicio.categoria}: ${servicio.descripcion}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            CampoTexto(
                valor = estado.sitioWeb,
                onCambio = viewModel::onSitioWebChange,
                etiqueta = "Sitio web o activo (opcional)",
                icono = Icons.Filled.Language,
                error = estado.errores.sitioWeb,
                teclado = KeyboardType.Uri
            )

            // ----- Evidencia: foto real (cámara / galería) o archivo de prueba -----
            Seccion(titulo = "Evidencia (opcional)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = fotos.tomarFoto, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Text(" Cámara")
                    }
                    OutlinedButton(onClick = fotos.elegirDeGaleria, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Text(" Galería")
                    }
                }
                TextButton(onClick = { verArchivosPrueba = !verArchivosPrueba }) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null)
                    Text(if (verArchivosPrueba) " Ocultar archivos de prueba" else " Usar un archivo de prueba")
                }
                AnimatedVisibility(visible = verArchivosPrueba, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    SelectorOpciones(
                        titulo = "Archivos ficticios (PNG, JPG o PDF hasta 5 MB)",
                        opciones = EvidenciasFicticias.todas.map { it.nombre },
                        seleccion = estado.evidencia?.nombre ?: "",
                        onSeleccionar = viewModel::onEvidenciaChange
                    )
                }

                estado.errores.evidencia?.let {
                    MensajeAnimado(texto = it, esError = true)
                }

                estado.evidencia?.let { evidencia ->
                    // Vista previa de la foto: ancho completo, alto fijo, esquinas redondeadas
                    if (evidencia.uri.isNotBlank()) {
                        AsyncImage(
                            model = evidencia.uri,
                            contentDescription = "Foto de evidencia",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Text("Adjunto: ${evidencia.nombre} · ${evidencia.tipo.uppercase()} · ${evidencia.tamanoKb} KB")
                    TextButton(onClick = viewModel::onQuitarEvidencia) { Text("Quitar evidencia") }
                }
            }

            MensajeAnimado(texto = estado.mensaje, esError = false)
            MensajeAnimado(texto = estado.mensajeError, esError = true)

            OutlinedButton(onClick = viewModel::guardarBorrador, modifier = Modifier.fillMaxWidth()) {
                Text("Guardar borrador")
            }

            BotonCarga(
                texto = "Enviar solicitud",
                cargando = estado.enviando,
                icono = Icons.AutoMirrored.Filled.Send,
                onClick = {
                    if (viewModel.validarFormulario()) {
                        viewModel.enviar(usuario) {
                            navController.navigate("confirmacion") {
                                popUpTo("lista")
                            }
                        }
                    }
                }
            )
        }
    }
}
