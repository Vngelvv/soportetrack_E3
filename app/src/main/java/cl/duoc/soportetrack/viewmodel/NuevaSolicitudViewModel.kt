package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.EvidenciaFicticia
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.catalogoDeRespaldo
import cl.duoc.soportetrack.model.construirMensajeWhatsApp
import cl.duoc.soportetrack.model.formularioValido
import cl.duoc.soportetrack.model.validarEvidencia
import cl.duoc.soportetrack.model.validarNuevaSolicitud
import cl.duoc.soportetrack.repository.CatalogoRepository
import cl.duoc.soportetrack.repository.SolicitudRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Sin data class ni reglas de validación: todo eso está en model/NuevaSolicitudModel.kt
class NuevaSolicitudViewModel(
    private val repository: SolicitudRepository,
    private val catalogoRepository: CatalogoRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(NuevaSolicitudUiState(servicios = catalogoDeRespaldo()))
    val estado: StateFlow<NuevaSolicitudUiState> = _estado

    // ----- Catálogo de servicios (ms-catalogo) -----
    // Ayuda al cliente a elegir el tipo de servicio. Si falla, queda la lista local de respaldo.
    fun cargarCatalogo() {
        viewModelScope.launch {
            val resultado = catalogoRepository.obtenerServicios()
            resultado.onSuccess { lista ->
                if (lista.isNotEmpty()) {
                    _estado.update { it.copy(servicios = lista, catalogoDesdeServidor = true) }
                }
            }
            resultado.onFailure {
                _estado.update { it.copy(servicios = catalogoDeRespaldo(), catalogoDesdeServidor = false) }
            }
        }
    }

    // ----- Eventos de los campos: actualizan el valor y limpian su error -----

    fun onTituloChange(valor: String) {
        _estado.update { it.copy(titulo = valor, mensaje = null, errores = it.errores.copy(titulo = null)) }
    }

    fun onDescripcionChange(valor: String) {
        _estado.update { it.copy(descripcion = valor, mensaje = null, errores = it.errores.copy(descripcion = null)) }
    }

    fun onCategoriaChange(valor: String) {
        _estado.update { it.copy(categoria = valor, mensaje = null, errores = it.errores.copy(categoria = null)) }
    }

    fun onServicioChange(valor: String) {
        _estado.update { it.copy(servicio = valor, mensaje = null, errores = it.errores.copy(servicio = null)) }
    }

    fun onSitioWebChange(valor: String) {
        _estado.update { it.copy(sitioWeb = valor, mensaje = null, errores = it.errores.copy(sitioWeb = null)) }
    }

    fun onEvidenciaChange(nombre: String) {
        val evidencia = EvidenciasFicticias.buscar(nombre)
        _estado.update {
            it.copy(
                evidencia = evidencia,
                mensaje = null,
                errores = it.errores.copy(evidencia = validarEvidencia(evidencia))
            )
        }
    }

    // Foto tomada con la cámara o elegida de la galería (recurso nativo)
    fun onFotoSeleccionada(evidencia: EvidenciaFicticia) {
        _estado.update {
            it.copy(
                evidencia = evidencia,
                mensaje = null,
                errores = it.errores.copy(evidencia = validarEvidencia(evidencia))
            )
        }
    }

    // La pantalla informa errores de cámara o permisos (ej. permiso denegado)
    fun onErrorRecurso(texto: String) {
        _estado.update { it.copy(errores = it.errores.copy(evidencia = texto)) }
    }

    fun onQuitarEvidencia() {
        _estado.update { it.copy(evidencia = null, errores = it.errores.copy(evidencia = null)) }
    }

    // ----- Validación (delegada al model) -----

    fun validarFormulario(): Boolean {
        val errores = validarNuevaSolicitud(_estado.value)
        _estado.update { it.copy(errores = errores) }
        return formularioValido(errores)
    }

    // ----- Guardar temporalmente -----

    fun guardarBorrador() {
        _estado.update {
            it.copy(
                borradorGuardado = true,
                mensaje = "Borrador guardado. Lo encontrarás al volver a \"Nueva solicitud\"."
            )
        }
    }

    // Si sale sin guardar el borrador, se descarta lo escrito
    fun salirDelFormulario() {
        if (!_estado.value.borradorGuardado) {
            limpiar()
        }
    }

    // ----- Envío: el repositorio guarda y luego se avisa a la pantalla -----

    fun enviar(cliente: Usuario, onListo: () -> Unit) {
        if (_estado.value.enviando) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensaje = null, mensajeError = null) }
            val resultado = repository.registrarSolicitud(_estado.value, cliente, System.currentTimeMillis())

            resultado.onSuccess { creada ->
                val servicios = _estado.value.servicios
                _estado.value = NuevaSolicitudUiState(solicitudCreada = creada, servicios = servicios)
                onListo()
            }
            // Ej.: microservicio apagado -> se mantiene el formulario y se muestra el motivo
            resultado.onFailure { error ->
                _estado.update { it.copy(enviando = false, mensajeError = "No se pudo registrar: ${error.message}") }
            }
        }
    }

    fun mensajeWhatsApp(): String {
        val creada = _estado.value.solicitudCreada
        return if (creada == null) "" else construirMensajeWhatsApp(creada)
    }

    fun limpiar() {
        _estado.update { NuevaSolicitudUiState(servicios = it.servicios, catalogoDesdeServidor = it.catalogoDesdeServidor) }
    }
}
