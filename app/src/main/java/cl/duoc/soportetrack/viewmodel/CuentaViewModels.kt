package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.PerfilErrores
import cl.duoc.soportetrack.model.PerfilUiState
import cl.duoc.soportetrack.model.RecuperarErrores
import cl.duoc.soportetrack.model.RecuperarUiState
import cl.duoc.soportetrack.model.RegistroUiState
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.perfilValido
import cl.duoc.soportetrack.model.recuperarValido
import cl.duoc.soportetrack.model.registroValido
import cl.duoc.soportetrack.model.usuarioDesdePerfil
import cl.duoc.soportetrack.model.usuarioDesdeRegistro
import cl.duoc.soportetrack.model.validarCorreo
import cl.duoc.soportetrack.model.validarPasoRestablecer
import cl.duoc.soportetrack.model.validarPerfil
import cl.duoc.soportetrack.model.validarRegistro
import cl.duoc.soportetrack.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ===================================================================
//  Registro de usuario -> POST /api/usuarios (ms-usuarios)
// ===================================================================
class RegistroViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado

    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, mensajeError = null, errores = it.errores.copy(nombre = null)) }
    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, mensajeError = null, errores = it.errores.copy(correo = null)) }
    fun onEmpresaChange(v: String) = _estado.update { it.copy(empresa = v, mensajeError = null, errores = it.errores.copy(empresa = null)) }
    fun onTelefonoChange(v: String) = _estado.update { it.copy(telefono = v, mensajeError = null, errores = it.errores.copy(telefono = null)) }
    fun onClaveChange(v: String) = _estado.update { it.copy(clave = v, mensajeError = null, errores = it.errores.copy(clave = null)) }
    fun onConfirmarClaveChange(v: String) = _estado.update { it.copy(confirmarClave = v, mensajeError = null, errores = it.errores.copy(confirmarClave = null)) }
    fun onTerminosChange(v: Boolean) = _estado.update { it.copy(aceptaTerminos = v, errores = it.errores.copy(terminos = null)) }

    fun validarFormulario(): Boolean {
        val errores = validarRegistro(_estado.value)
        _estado.update { it.copy(errores = errores) }
        return registroValido(errores)
    }

    fun registrar() {
        if (!validarFormulario() || _estado.value.enviando) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensajeError = null) }
            val resultado = repository.registrar(usuarioDesdeRegistro(_estado.value))

            resultado.onSuccess {
                _estado.update { it.copy(enviando = false, registrado = true) }
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(enviando = false, mensajeError = error.message) }
            }
        }
    }

    fun limpiar() {
        _estado.value = RegistroUiState()
    }
}

// ===================================================================
//  Recuperación de contraseña -> /recuperar y /restablecer (ms-usuarios)
// ===================================================================
class RecuperarClaveViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado

    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, mensajeError = null, errores = it.errores.copy(correo = null)) }
    fun onCodigoChange(v: String) = _estado.update { it.copy(codigo = v, mensajeError = null, errores = it.errores.copy(codigo = null)) }
    fun onClaveChange(v: String) = _estado.update { it.copy(clave = v, mensajeError = null, errores = it.errores.copy(clave = null)) }
    fun onConfirmarClaveChange(v: String) = _estado.update { it.copy(confirmarClave = v, mensajeError = null, errores = it.errores.copy(confirmarClave = null)) }

    // Paso 1: pedir el código
    fun solicitarCodigo() {
        val errorCorreo = validarCorreo(_estado.value.correo)
        _estado.update { it.copy(errores = RecuperarErrores(correo = errorCorreo)) }
        if (errorCorreo != null || _estado.value.enviando) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensajeError = null) }
            val resultado = repository.solicitarCodigo(_estado.value.correo)

            resultado.onSuccess { respuesta ->
                _estado.update {
                    it.copy(
                        enviando = false,
                        paso = 2,
                        codigoSimulado = respuesta.codigo,
                        mensaje = respuesta.mensaje
                    )
                }
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(enviando = false, mensajeError = error.message) }
            }
        }
    }

    // Paso 2: código + nueva contraseña
    fun restablecer() {
        val errores = validarPasoRestablecer(_estado.value)
        _estado.update { it.copy(errores = errores) }
        if (!recuperarValido(errores) || _estado.value.enviando) return

        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensajeError = null) }
            val e = _estado.value
            val resultado = repository.restablecerClave(e.correo, e.codigo, e.clave)

            resultado.onSuccess { respuesta ->
                _estado.update { it.copy(enviando = false, terminado = true, mensaje = respuesta.mensaje) }
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(enviando = false, mensajeError = error.message) }
            }
        }
    }

    fun volverAlPaso1() {
        _estado.update { it.copy(paso = 1, codigo = "", codigoSimulado = "", mensaje = null, mensajeError = null) }
    }

    fun limpiar() {
        _estado.value = RecuperarUiState()
    }
}

// ===================================================================
//  Modificación de perfil -> PUT /api/usuarios/{id} (ms-usuarios)
// ===================================================================
class PerfilViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado

    // Copia los datos del usuario conectado al formulario
    fun cargar(usuario: Usuario) {
        _estado.value = PerfilUiState(
            usuario = usuario,
            nombre = usuario.nombre,
            empresa = usuario.empresa,
            telefono = usuario.telefono
        )
    }

    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, mensaje = null, errores = it.errores.copy(nombre = null)) }
    fun onEmpresaChange(v: String) = _estado.update { it.copy(empresa = v, mensaje = null, errores = it.errores.copy(empresa = null)) }
    fun onTelefonoChange(v: String) = _estado.update { it.copy(telefono = v, mensaje = null, errores = it.errores.copy(telefono = null)) }
    fun onClaveNuevaChange(v: String) = _estado.update { it.copy(claveNueva = v, mensaje = null, errores = it.errores.copy(claveNueva = null)) }
    fun onConfirmarClaveChange(v: String) = _estado.update { it.copy(confirmarClave = v, mensaje = null, errores = it.errores.copy(confirmarClave = null)) }

    fun validarFormulario(): Boolean {
        val errores = validarPerfil(_estado.value)
        _estado.update { it.copy(errores = errores) }
        return perfilValido(errores)
    }

    // onGuardado entrega el usuario actualizado para refrescar la sesión
    fun guardar(onGuardado: (Usuario) -> Unit) {
        if (!validarFormulario() || _estado.value.guardando) return
        val datos = usuarioDesdePerfil(_estado.value) ?: return

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, mensaje = null, mensajeError = null) }
            val resultado = repository.actualizar(datos)

            resultado.onSuccess { actualizado ->
                cargar(actualizado)
                _estado.update { it.copy(mensaje = "Perfil actualizado") }
                onGuardado(actualizado)
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(guardando = false, mensajeError = error.message, errores = PerfilErrores()) }
            }
        }
    }
}
