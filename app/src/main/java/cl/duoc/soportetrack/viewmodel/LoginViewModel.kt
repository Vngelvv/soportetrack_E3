package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.LoginUiState
import cl.duoc.soportetrack.model.ResultadoLogin
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.autenticarUsuario
import cl.duoc.soportetrack.model.loginValido
import cl.duoc.soportetrack.model.validarLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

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

    // Las reglas viven en el model; aquí solo se guarda el resultado en el estado
    fun validarFormulario(): Boolean {
        val errores = validarLogin(_estado.value)
        _estado.update { it.copy(errores = errores) }
        return loginValido(errores)
    }

    fun iniciarSesion(onExito: (Usuario) -> Unit) {
        viewModelScope.launch {
            _estado.update { it.copy(autenticando = true, mensajeError = null) }

            val resultado = autenticarUsuario(_estado.value.correo, _estado.value.clave)

            when (resultado) {
                is ResultadoLogin.Exito -> {
                    _estado.value = LoginUiState()
                    onExito(resultado.usuario)
                }
                is ResultadoLogin.Error -> {
                    _estado.update { it.copy(autenticando = false, mensajeError = resultado.mensaje) }
                }
                ResultadoLogin.Autenticando -> {
                    _estado.update { it.copy(autenticando = true) }
                }
            }
        }
    }

    fun cerrarSesion() {
        _estado.value = LoginUiState()
    }
}
