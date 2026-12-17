package cl.duoc.soportetrack.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.Acciones
import cl.duoc.soportetrack.model.Categorias
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.Prioridades
import cl.duoc.soportetrack.model.formatearFecha
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel
import coil.compose.AsyncImage

@Composable
fun DetalleSolicitudScreen(
    navController: NavController,
    viewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val solicitud = estado.seleccionada
    val usuario = estado.usuario
    val acciones = estado.acciones

    // Recursos nativos para adjuntar una foto como evidencia
    val fotos = rememberAccionesFoto(
        onFoto = viewModel::onAdjuntarFoto,
        onError = viewModel::onErrorRecurso
    )

    Scaffold(
        topBar = { BarraSuperior(solicitud?.codigo ?: "Detalle") { navController.popBackStack() } }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (solicitud == null || usuario == null) {
                Text("La solicitud no existe o no tienes acceso a ella")
                Button(onClick = { navController.popBackStack() }) { Text("Volver") }
                return@Column
            }

            // ===== Antecedentes =====
            Text(text = solicitud.titulo, style = MaterialTheme.typography.headlineSmall)
            InsigniaEstado(solicitud.estado)
            MensajeAnimado(texto = estado.mensaje, esError = estado.mensajeEsError)
            if (estado.idsAtrasadas.contains(solicitud.id)) {
                Text(text = "⚠ Solicitud atrasada", color = MaterialTheme.colorScheme.error)
            }
            Seccion(titulo = "Antecedentes") {
            Text(solicitud.descripcion)
            Text("Cliente: ${solicitud.clienteNombre} (${solicitud.empresa})")
            Text("Categoría: ${solicitud.categoria}")
            Text("Prioridad: ${if (solicitud.prioridad.isBlank()) "Sin definir" else solicitud.prioridad}")
            Text("Servicio: ${solicitud.servicio}")
            if (solicitud.sitioWeb.isNotBlank()) {
                Text("Sitio web: ${solicitud.sitioWeb}")
            }
            Text("Responsable: ${if (solicitud.responsableNombre.isBlank()) "Sin asignar" else solicitud.responsableNombre}")
            Text("Creada: ${formatearFecha(solicitud.fechaCreacion)}")
            Text("Última actualización: ${formatearFecha(solicitud.fechaActualizacion)}")
            estado.historialSeleccionada.lastOrNull()?.let {
                Text("Último movimiento: ${it.accion}")
            }
            if (solicitud.solucion.isNotBlank()) {
                Text("Solución: ${solicitud.solucion}")
                Text("Resuelta: ${formatearFecha(solicitud.fechaResolucion)}")
                Text(if (solicitud.confirmacionCierre) "Conformidad del cliente: confirmada" else "Conformidad del cliente: pendiente")
            }
            if (solicitud.motivoCancelacion.isNotBlank()) {
                Text("Motivo de cancelación: ${solicitud.motivoCancelacion}")
            }
            }

            // ===== Código QR de la solicitud (se puede escanear desde la lista) =====
            Seccion(titulo = "Código QR") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CodigoQr(solicitud.codigo)
                    Text(
                        "  Escanéalo con \"Escanear QR\" para abrir esta solicitud",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // ===== Acciones permitidas para este perfil y estado =====
            if (acciones.isNotEmpty()) {
                Text(text = "Acciones", style = MaterialTheme.typography.titleMedium)

                CampoTexto(
                    valor = estado.comentario,
                    onCambio = viewModel::onComentarioChange,
                    etiqueta = "Comentario, respuesta, solución o motivo",
                    icono = Icons.AutoMirrored.Filled.Comment,
                    error = null,
                    lineas = 2
                )
            }

            if (acciones.contains(Acciones.TOMAR_REVISION)) {
                BotonAccion(Acciones.TOMAR_REVISION, viewModel::onTomarEnRevision)
            }
            if (acciones.contains(Acciones.CLASIFICAR)) {
                BotonAccion(Acciones.CLASIFICAR) { viewModel.onAbrirPanel(Acciones.CLASIFICAR) }
                if (estado.panelAbierto == Acciones.CLASIFICAR) {
                    SelectorOpciones("Categoría", Categorias.todas, solicitud.categoria, viewModel::onClasificar)
                }
            }
            if (acciones.contains(Acciones.PRIORIZAR)) {
                BotonAccion(Acciones.PRIORIZAR) { viewModel.onAbrirPanel(Acciones.PRIORIZAR) }
                if (estado.panelAbierto == Acciones.PRIORIZAR) {
                    SelectorOpciones("Prioridad", Prioridades.todas, solicitud.prioridad, viewModel::onDefinirPrioridad)
                }
            }
            if (acciones.contains(Acciones.ASIGNAR)) {
                val texto = if (solicitud.responsableCorreo.isBlank()) Acciones.ASIGNAR else "Reasignar responsable"
                BotonAccion(texto) { viewModel.onAbrirPanel(Acciones.ASIGNAR) }
                if (estado.panelAbierto == Acciones.ASIGNAR) {
                    SelectorOpciones(
                        "Técnico",
                        estado.tecnicos.map { it.nombre },
                        solicitud.responsableNombre,
                        viewModel::onAsignar
                    )
                }
            }
            if (acciones.contains(Acciones.SOLICITAR_INFO)) {
                BotonAccion(Acciones.SOLICITAR_INFO, viewModel::onSolicitarInformacion)
            }
            if (acciones.contains(Acciones.RESPONDER_INFO)) {
                BotonAccion(Acciones.RESPONDER_INFO, viewModel::onResponderInformacion)
            }
            if (acciones.contains(Acciones.INICIAR)) {
                BotonAccion(Acciones.INICIAR, viewModel::onIniciarTrabajo)
            }
            if (acciones.contains(Acciones.AVANCE)) {
                BotonAccion(Acciones.AVANCE, viewModel::onRegistrarAvance)
            }
            if (acciones.contains(Acciones.COMENTAR)) {
                BotonAccion("Comentario visible para el cliente") { viewModel.onComentar(false) }
                if (usuario.perfil != Perfiles.CLIENTE) {
                    BotonAccion("Comentario interno") { viewModel.onComentar(true) }
                }
            }
            if (acciones.contains(Acciones.EVIDENCIA)) {
                BotonAccion(Acciones.EVIDENCIA) { viewModel.onAbrirPanel(Acciones.EVIDENCIA) }
                if (estado.panelAbierto == Acciones.EVIDENCIA) {
                    Text("El comentario escrito se guarda como descripción del archivo")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = fotos.tomarFoto, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Text(" Tomar foto")
                        }
                        OutlinedButton(onClick = fotos.elegirDeGaleria, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                            Text(" Galería")
                        }
                    }
                    SelectorOpciones(
                        "Archivo de prueba (PNG, JPG o PDF hasta 5 MB)",
                        EvidenciasFicticias.todas.map { it.nombre },
                        "",
                        viewModel::onAdjuntarEvidencia
                    )
                }
            }
            if (acciones.contains(Acciones.SOLUCION)) {
                BotonAccion(Acciones.SOLUCION, viewModel::onRegistrarSolucion)
            }
            if (acciones.contains(Acciones.CONFIRMAR)) {
                BotonAccion(Acciones.CONFIRMAR, viewModel::onConfirmarResolucion)
            }
            if (acciones.contains(Acciones.REABRIR)) {
                BotonAccion(Acciones.REABRIR, viewModel::onSolicitarReapertura)
            }
            if (acciones.contains(Acciones.CERRAR)) {
                BotonAccion(Acciones.CERRAR, viewModel::onCerrar)
            }
            if (acciones.contains(Acciones.CANCELAR)) {
                BotonAccion(Acciones.CANCELAR, viewModel::onCancelar)
            }
            // DELETE en ms-solicitudes: solo Administrador y solicitudes cerradas o canceladas
            if (acciones.contains(Acciones.ELIMINAR)) {
                Button(
                    onClick = { viewModel.onEliminar { navController.popBackStack() } },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(Acciones.ELIMINAR)
                }
            }

            // ===== Evidencias =====
            Text(text = "Evidencias (${estado.evidenciasSeleccionada.size})", style = MaterialTheme.typography.titleMedium)
            if (estado.evidenciasSeleccionada.isEmpty()) {
                Text("Sin archivos adjuntos")
            }
            estado.evidenciasSeleccionada.forEach { evidencia ->
                if (evidencia.uri.isNotBlank()) {
                    AsyncImage(
                        model = evidencia.uri,
                        contentDescription = evidencia.nombreArchivo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
                Text("📎 ${evidencia.nombreArchivo} · ${evidencia.tipo.uppercase()} · ${evidencia.tamanoKb} KB")
                Text("Adjuntado por ${evidencia.usuarioNombre} el ${formatearFecha(evidencia.fecha)} · ${evidencia.estadoRevision}")
                if (evidencia.descripcion.isNotBlank()) {
                    Text(evidencia.descripcion)
                }
            }

            // ===== Historial cronológico =====
            Text(text = "Historial", style = MaterialTheme.typography.titleMedium)
            estado.historialSeleccionada.forEach { evento ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${formatearFecha(evento.fecha)} · ${evento.accion}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (evento.estadoAnterior.isNotBlank() && evento.estadoAnterior != evento.estadoNuevo) {
                        Text("${evento.estadoAnterior} → ${evento.estadoNuevo}")
                    }
                    Text("Por ${evento.usuarioNombre} (${evento.perfil})")
                    if (evento.comentario.isNotBlank()) {
                        Text("\"${evento.comentario}\"")
                    }
                    if (evento.evidencia.isNotBlank()) {
                        Text("Archivo: ${evento.evidencia}")
                    }
                    if (!evento.visibleCliente) {
                        Text(text = "Interno: no visible para el cliente", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedButton(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}

@Composable
fun BotonAccion(texto: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(texto)
    }
}

