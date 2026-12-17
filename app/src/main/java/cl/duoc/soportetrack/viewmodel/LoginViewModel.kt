package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.LoginUiState
import cl.duoc.soportetrack.model.ResultadoLogin
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.autenticarUsuario
import cl.duoc.soportetrack.model.loginValido
import cl.duoc.soportetrack.model.validarLogin
import cl.duoc.soportetrack.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado

    fun onCorreoChange(valor: String) {
        _estado.update {
            it.copy(
                correo = valor,
                mensajeError = null,
                errores = it.errores.copy(correo = null)
            )
        }
    }

    fun onClaveChange(valor: String) {
        _estado.update {
            it.copy(
                clave = valor,
                mensajeError = null,
                errores = it.errores.copy(clave = null)
            )
        }
    }

    fun onMostrarClave() {
        _estado.update { it.copy(mostrarClave = !it.mostrarClave) }
    }

    // Las reglas viven en el model; aquí solo se guarda el resultado en el estado
    fun validarFormulario(): Boolean {
        val errores = validarLogin(_estado.value)
        _estado.update { it.copy(errores = errores) }
        return loginValido(errores)
    }

    // 1) Se intenta con ms-usuarios.
    // 2) Si el servidor NO responde (SinConexionException) se usan las cuentas locales de respaldo.
    // 3) Si el servidor responde con error (401, cuenta desactivada) se muestra su mensaje.
    fun iniciarSesion(onExito: (Usuario) -> Unit) {
        viewModelScope.launch {
            _estado.update { it.copy(autenticando = true, mensajeError = null) }
            val correo = _estado.value.correo
            val clave = _estado.value.clave

            val resultado = repository.login(correo, clave)
            val error = resultado.exceptionOrNull()

            if (resultado.isSuccess) {
                _estado.value = LoginUiState()
                onExito(resultado.getOrThrow())
            } else if (error is SinConexionException) {
                when (val local = autenticarUsuario(correo, clave)) {
                    is ResultadoLogin.Exito -> {
                        _estado.value = LoginUiState()
                        onExito(local.usuario)
                    }
                    is ResultadoLogin.Error -> {
                        _estado.update { it.copy(autenticando = false, mensajeError = error.message) }
                    }
                    ResultadoLogin.Autenticando -> {
                        _estado.update { it.copy(autenticando = true) }
                    }
                }
            } else {
                _estado.update { it.copy(autenticando = false, mensajeError = error?.message) }
            }
        }
    }

    fun cerrarSesion() {
        _estado.value = LoginUiState()
    }
}
