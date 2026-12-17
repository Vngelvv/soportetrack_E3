package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.Acciones
import cl.duoc.soportetrack.model.CambioSolicitud
import cl.duoc.soportetrack.model.EvidenciaFicticia
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.FiltrosSolicitud
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.model.SolicitudesUiState
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.accionesDisponibles
import cl.duoc.soportetrack.model.adjuntarEvidencia
import cl.duoc.soportetrack.model.agregarComentario
import cl.duoc.soportetrack.model.asignarResponsable
import cl.duoc.soportetrack.model.avisosPara
import cl.duoc.soportetrack.model.calcularResumen
import cl.duoc.soportetrack.model.cancelarSolicitud
import cl.duoc.soportetrack.model.cerrarSolicitud
import cl.duoc.soportetrack.model.clasificar
import cl.duoc.soportetrack.model.confirmarResolucion
import cl.duoc.soportetrack.model.definirPrioridad
import cl.duoc.soportetrack.model.esAtrasada
import cl.duoc.soportetrack.model.extraerCodigoQr
import cl.duoc.soportetrack.model.evidenciasDeSolicitud
import cl.duoc.soportetrack.model.filtrarSolicitudes
import cl.duoc.soportetrack.model.historialDeSolicitud
import cl.duoc.soportetrack.model.iniciarTrabajo
import cl.duoc.soportetrack.model.registrarAvance
import cl.duoc.soportetrack.model.registrarSolucion
import cl.duoc.soportetrack.model.responderInformacion
import cl.duoc.soportetrack.model.solicitarInformacion
import cl.duoc.soportetrack.model.solicitarReapertura
import cl.duoc.soportetrack.model.solicitudesPermitidas
import cl.duoc.soportetrack.model.tomarEnRevision
import cl.duoc.soportetrack.model.validarAccion
import cl.duoc.soportetrack.repository.SolicitudRepository
import cl.duoc.soportetrack.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Gestiona el estado de lista, detalle, avisos y resumen.
// Las reglas (permisos, transiciones, filtros, atrasos) se piden al model; los datos, al repositorio.
class SolicitudesViewModel(
    private val repository: SolicitudRepository,
    private val usuarioRepository: UsuarioRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(SolicitudesUiState())
    val estado: StateFlow<SolicitudesUiState> = _estado

    init {
        // Observa los datos guardados y vuelve a preparar lo que muestra la pantalla
        viewModelScope.launch {
            repository.obtenerSolicitudes().collect { lista ->
                _estado.update { it.copy(todas = lista) }
                recalcular()
            }
        }
        viewModelScope.launch {
            repository.obtenerHistorial().collect { lista ->
                _estado.update { it.copy(historial = lista) }
                recalcular()
            }
        }
        viewModelScope.launch {
            repository.obtenerEvidencias().collect { lista ->
                _estado.update { it.copy(evidencias = lista) }
                recalcular()
            }
        }
        viewModelScope.launch {
            repository.obtenerAvisos().collect { lista ->
                _estado.update { it.copy(avisos = lista) }
                recalcular()
            }
        }
    }

    // Prepara lo que muestra cada pantalla según el usuario conectado
    private fun recalcular() {
        val ahora = System.currentTimeMillis()
        _estado.update { actual ->
            val usuario = actual.usuario
            if (usuario == null) {
                actual.copy(
                    visibles = emptyList(),
                    seleccionada = null,
                    acciones = emptyList(),
                    avisosUsuario = emptyList()
                )
            } else {
                val permitidas = solicitudesPermitidas(actual.todas, usuario)
                val seleccionada = permitidas.find { it.id == actual.seleccionadaId }
                actual.copy(
                    visibles = filtrarSolicitudes(permitidas, actual.filtros, ahora),
                    idsAtrasadas = permitidas.filter { esAtrasada(it, ahora) }.map { it.id },
                    resumen = calcularResumen(permitidas, ahora, actual.tecnicos),
                    avisosUsuario = avisosPara(actual.avisos, usuario),
                    seleccionada = seleccionada,
                    historialSeleccionada = historialDeSolicitud(actual.historial, actual.seleccionadaId, usuario),
                    evidenciasSeleccionada = evidenciasDeSolicitud(actual.evidencias, actual.seleccionadaId),
                    acciones = if (seleccionada == null) emptyList() else accionesDisponibles(seleccionada, usuario)
                )
            }
        }
    }

    // ----- Sincronización con los microservicios -----

    // Descarga las solicitudes de ms-solicitudes y las copia en Room.
    // Si el servidor no responde, la pantalla sigue mostrando la copia local con un aviso.
    fun sincronizar() {
        viewModelScope.launch {
            _estado.update { it.copy(sincronizando = true) }
            val resultado = repository.sincronizar()

            resultado.onSuccess {
                _estado.update { it.copy(sincronizando = false, avisoConexion = null) }
            }
            resultado.onFailure { error ->
                _estado.update {
                    it.copy(sincronizando = false, avisoConexion = "Mostrando datos guardados en el teléfono. ${error.message}")
                }
            }
        }
    }

    // Técnicos disponibles para asignar (ms-usuarios). Si falla se mantienen los de respaldo.
    fun cargarTecnicos() {
        viewModelScope.launch {
            usuarioRepository.tecnicos().onSuccess { lista ->
                if (lista.isNotEmpty()) {
                    _estado.update { it.copy(tecnicos = lista.filter { t -> t.activo }) }
                    recalcular()
                }
            }
        }
    }

    // ----- Sesión -----

    fun establecerUsuario(usuario: Usuario) {
        _estado.update {
            it.copy(usuario = usuario, filtros = FiltrosSolicitud(), seleccionadaId = 0, mensaje = null)
        }
        recalcular()
        sincronizar()
        cargarTecnicos()
    }

    // Tras modificar el perfil se actualizan los datos de la sesión sin volver a sincronizar
    fun actualizarUsuarioSesion(usuario: Usuario) {
        _estado.update { it.copy(usuario = usuario) }
        recalcular()
    }

    fun cerrarSesion() {
        _estado.update { it.copy(usuario = null, seleccionadaId = 0, comentario = "", mensaje = null) }
        recalcular()
    }

    // ----- Búsqueda y filtros -----

    fun onMostrarFiltros() {
        _estado.update { it.copy(mostrarFiltros = !it.mostrarFiltros) }
    }

    fun onTextoBusquedaChange(valor: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(texto = valor)) }
        recalcular()
    }

    fun onFiltroEstadoChange(valor: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(estado = valor)) }
        recalcular()
    }

    fun onFiltroPrioridadChange(valor: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(prioridad = valor)) }
        recalcular()
    }

    fun onFiltroClienteChange(valor: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(cliente = valor)) }
        recalcular()
    }

    fun onFiltroResponsableChange(valor: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(responsable = valor)) }
        recalcular()
    }

    fun onSoloAtrasadasChange() {
        _estado.update { it.copy(filtros = it.filtros.copy(soloAtrasadas = !it.filtros.soloAtrasadas)) }
        recalcular()
    }

    fun onLimpiarFiltros() {
        _estado.update { it.copy(filtros = FiltrosSolicitud()) }
        recalcular()
    }

    // ----- Detalle -----

    fun seleccionar(id: Int) {
        _estado.update { it.copy(seleccionadaId = id, comentario = "", panelAbierto = "", mensaje = null) }
        recalcular()
    }

    fun onComentarioChange(valor: String) {
        _estado.update { it.copy(comentario = valor) }
    }

    fun onAbrirPanel(panel: String) {
        _estado.update { it.copy(panelAbierto = if (it.panelAbierto == panel) "" else panel) }
    }

    // ----- Acciones: el model valida y devuelve Result; el repositorio guarda -----

    fun onTomarEnRevision() = conSeleccion { s, u -> ejecutar(tomarEnRevision(s, u, ahora()), "Solicitud tomada en revisión") }

    fun onClasificar(categoria: String) = conSeleccion { s, u -> ejecutar(clasificar(s, u, categoria, ahora()), "Solicitud clasificada") }

    fun onDefinirPrioridad(prioridad: String) = conSeleccion { s, u -> ejecutar(definirPrioridad(s, u, prioridad, ahora()), "Prioridad actualizada") }

    fun onAsignar(nombreTecnico: String) = conSeleccion { s, u ->
        ejecutar(asignarResponsable(s, u, nombreTecnico, _estado.value.tecnicos, ahora()), "Responsable asignado")
    }

    fun onSolicitarInformacion() = conSeleccion { s, u -> ejecutar(solicitarInformacion(s, u, _estado.value.comentario, ahora()), "Se solicitó información al cliente") }

    fun onResponderInformacion() = conSeleccion { s, u -> ejecutar(responderInformacion(s, u, _estado.value.comentario, ahora()), "Respuesta enviada") }

    fun onComentar(interno: Boolean) = conSeleccion { s, u -> ejecutar(agregarComentario(s, u, _estado.value.comentario, interno, ahora()), "Comentario registrado") }

    fun onIniciarTrabajo() = conSeleccion { s, u -> ejecutar(iniciarTrabajo(s, u, ahora()), "Trabajo iniciado") }

    fun onRegistrarAvance() = conSeleccion { s, u -> ejecutar(registrarAvance(s, u, _estado.value.comentario, ahora()), "Avance registrado") }

    fun onAdjuntarEvidencia(nombre: String) = conSeleccion { s, u ->
        ejecutar(adjuntarEvidencia(s, u, EvidenciasFicticias.buscar(nombre), _estado.value.comentario, ahora()), "Evidencia adjuntada")
    }

    // Foto real (cámara o galería) como evidencia de una solicitud existente
    fun onAdjuntarFoto(evidencia: EvidenciaFicticia) = conSeleccion { s, u ->
        ejecutar(adjuntarEvidencia(s, u, evidencia, _estado.value.comentario, ahora()), "Foto adjuntada como evidencia")
    }

    fun onErrorRecurso(texto: String) {
        _estado.update { it.copy(mensaje = texto, mensajeEsError = true) }
    }

    // DELETE en ms-solicitudes (solo Administrador y solicitudes cerradas o canceladas)
    fun onEliminar(onEliminada: () -> Unit) = conSeleccion { s, u ->
        val error = validarAccion(s, u, Acciones.ELIMINAR)
        if (error != null) {
            _estado.update { it.copy(mensaje = error, mensajeEsError = true) }
        } else {
            viewModelScope.launch {
                val resultado = repository.eliminarSolicitud(s.id)
                resultado.onSuccess {
                    _estado.update { it.copy(seleccionadaId = 0, mensaje = "Solicitud ${s.codigo} eliminada", mensajeEsError = false) }
                    recalcular()
                    onEliminada()
                }
                resultado.onFailure { e ->
                    _estado.update { it.copy(mensaje = e.message, mensajeEsError = true) }
                }
            }
        }
    }

    // ----- Código QR -----
    // Recibe el texto leído por la cámara. Devuelve true si se abrió una solicitud.
    fun abrirPorCodigoQr(texto: String?): Boolean {
        val codigo = extraerCodigoQr(texto)
        if (codigo == null) {
            _estado.update { it.copy(mensaje = "El QR no corresponde a una solicitud de SoporteTrack", mensajeEsError = true) }
            return false
        }
        val usuario = _estado.value.usuario ?: return false
        val encontrada = solicitudesPermitidas(_estado.value.todas, usuario).find { it.codigo == codigo }
        if (encontrada == null) {
            _estado.update { it.copy(mensaje = "La solicitud $codigo no existe o no tienes acceso", mensajeEsError = true) }
            return false
        }
        seleccionar(encontrada.id)
        return true
    }

    fun onRegistrarSolucion() = conSeleccion { s, u -> ejecutar(registrarSolucion(s, u, _estado.value.comentario, ahora()), "Solución registrada. Se espera la confirmación del cliente") }

    fun onConfirmarResolucion() = conSeleccion { s, u -> ejecutar(confirmarResolucion(s, u, ahora()), "Gracias, confirmaste la resolución") }

    fun onSolicitarReapertura() = conSeleccion { s, u -> ejecutar(solicitarReapertura(s, u, _estado.value.comentario, ahora()), "Solicitud reabierta") }

    fun onCerrar() = conSeleccion { s, u -> ejecutar(cerrarSolicitud(s, u, ahora()), "Solicitud cerrada") }

    fun onCancelar() = conSeleccion { s, u -> ejecutar(cancelarSolicitud(s, u, _estado.value.comentario, ahora()), "Solicitud cancelada") }

    // ----- Apoyo interno -----

    private fun ahora(): Long = System.currentTimeMillis()

    private fun conSeleccion(accion: (SolicitudEntity, Usuario) -> Unit) {
        val solicitud = _estado.value.seleccionada
        val usuario = _estado.value.usuario
        if (solicitud != null && usuario != null) {
            accion(solicitud, usuario)
        }
    }

    // 1) El model valida la acción (Result). 2) Si es válida, el repositorio la envía al
    // microservicio (PUT) y la guarda en Room. Cualquier error se muestra en pantalla.
    private fun ejecutar(resultado: Result<CambioSolicitud>, mensajeExito: String) {
        resultado.onSuccess { cambio ->
            viewModelScope.launch {
                val guardado = repository.guardarCambio(cambio)
                guardado.onSuccess {
                    _estado.update { it.copy(comentario = "", panelAbierto = "", mensaje = mensajeExito, mensajeEsError = false) }
                }
                guardado.onFailure { error ->
                    _estado.update { it.copy(mensaje = "No se guardó el cambio: ${error.message}", mensajeEsError = true) }
                }
            }
        }
        resultado.onFailure { error ->
            _estado.update { it.copy(mensaje = error.message, mensajeEsError = true) }
        }
    }
}
