package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.construirMensajeWhatsApp
import cl.duoc.soportetrack.model.formularioValido
import cl.duoc.soportetrack.model.validarEvidencia
import cl.duoc.soportetrack.model.validarNuevaSolicitud
import cl.duoc.soportetrack.repository.SolicitudRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Sin data class ni reglas de validación: todo eso está en model/NuevaSolicitudModel.kt
class NuevaSolicitudViewModel(private val repository: SolicitudRepository) : ViewModel() {

    private val _estado = MutableStateFlow(NuevaSolicitudUiState())
    val estado: StateFlow<NuevaSolicitudUiState> = _estado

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
            _estado.value = NuevaSolicitudUiState()
        }
    }

    // ----- Envío: el repositorio guarda y luego se avisa a la pantalla -----

    fun enviar(cliente: Usuario, onListo: () -> Unit) {
        if (_estado.value.enviando) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true) }
            val creada = repository.registrarSolicitud(_estado.value, cliente, System.currentTimeMillis())
            _estado.value = NuevaSolicitudUiState(solicitudCreada = creada)
            onListo()
        }
    }

    fun mensajeWhatsApp(): String {
        val creada = _estado.value.solicitudCreada
        return if (creada == null) "" else construirMensajeWhatsApp(creada)
    }

    fun limpiar() {
        _estado.value = NuevaSolicitudUiState()
    }
}
