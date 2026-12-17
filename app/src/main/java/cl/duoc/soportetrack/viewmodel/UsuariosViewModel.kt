package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.UsuarioFormulario
import cl.duoc.soportetrack.model.UsuarioFormularioErrores
import cl.duoc.soportetrack.model.UsuariosUiState
import cl.duoc.soportetrack.model.formularioDesdeUsuario
import cl.duoc.soportetrack.model.usuarioDesdeFormulario
import cl.duoc.soportetrack.model.usuarioFormularioValido
import cl.duoc.soportetrack.model.validarUsuarioFormulario
import cl.duoc.soportetrack.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// CRUD completo de usuarios contra ms-usuarios (solo perfil Administrador):
//   GET (listar) · POST (crear) · PUT (editar / activar-desactivar) · DELETE (eliminar)
class UsuariosViewModel(private val repository: UsuarioRepository) : ViewModel() {

    private val _estado = MutableStateFlow(UsuariosUiState())
    val estado: StateFlow<UsuariosUiState> = _estado

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensajeError = null) }
            val resultado = repository.listar()

            resultado.onSuccess { lista ->
                _estado.update { it.copy(cargando = false, usuarios = lista.sortedBy { u -> u.perfil }) }
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(cargando = false, mensajeError = error.message) }
            }
        }
    }

    // ----- Formulario -----

    fun nuevoUsuario() {
        _estado.update {
            it.copy(mostrarFormulario = true, formulario = UsuarioFormulario(), errores = UsuarioFormularioErrores(), mensaje = null)
        }
    }

    fun editar(usuario: Usuario) {
        _estado.update {
            it.copy(mostrarFormulario = true, formulario = formularioDesdeUsuario(usuario), errores = UsuarioFormularioErrores(), mensaje = null)
        }
    }

    fun cerrarFormulario() {
        _estado.update { it.copy(mostrarFormulario = false, errores = UsuarioFormularioErrores()) }
    }

    fun onNombreChange(v: String) = _estado.update { it.copy(formulario = it.formulario.copy(nombre = v), errores = it.errores.copy(nombre = null)) }
    fun onCorreoChange(v: String) = _estado.update { it.copy(formulario = it.formulario.copy(correo = v), errores = it.errores.copy(correo = null)) }
    fun onEmpresaChange(v: String) = _estado.update { it.copy(formulario = it.formulario.copy(empresa = v), errores = it.errores.copy(empresa = null)) }
    fun onPerfilChange(v: String) = _estado.update { it.copy(formulario = it.formulario.copy(perfil = v), errores = it.errores.copy(perfil = null)) }
    fun onClaveChange(v: String) = _estado.update { it.copy(formulario = it.formulario.copy(clave = v), errores = it.errores.copy(clave = null)) }
    fun onActivoChange(v: Boolean) = _estado.update { it.copy(formulario = it.formulario.copy(activo = v)) }

    fun validarFormulario(): Boolean {
        val errores = validarUsuarioFormulario(_estado.value.formulario)
        _estado.update { it.copy(errores = errores) }
        return usuarioFormularioValido(errores)
    }

    // Crea (POST) si idEditando es 0, si no actualiza (PUT)
    fun guardar() {
        if (!validarFormulario()) return
        val formulario = _estado.value.formulario
        val usuario = usuarioDesdeFormulario(formulario)

        viewModelScope.launch {
            val resultado = if (formulario.idEditando == 0) {
                repository.registrar(usuario)
            } else {
                repository.actualizar(usuario)
            }

            resultado.onSuccess {
                val texto = if (formulario.idEditando == 0) "Usuario creado" else "Usuario actualizado"
                _estado.update { it.copy(mostrarFormulario = false, mensaje = texto, mensajeError = null) }
                cargar()
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(mensajeError = error.message) }
            }
        }
    }

    // El administrador no puede eliminar su propia cuenta
    fun eliminar(usuario: Usuario, conectado: Usuario?) {
        if (conectado != null && conectado.id == usuario.id) {
            _estado.update { it.copy(mensajeError = "No puedes eliminar tu propia cuenta") }
            return
        }
        viewModelScope.launch {
            val resultado = repository.eliminar(usuario.id)

            resultado.onSuccess {
                _estado.update { it.copy(mensaje = "Usuario ${usuario.nombre} eliminado", mensajeError = null) }
                cargar()
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(mensajeError = error.message) }
            }
        }
    }
}
