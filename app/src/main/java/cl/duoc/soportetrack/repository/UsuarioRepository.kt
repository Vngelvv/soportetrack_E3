package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.LoginRequest
import cl.duoc.soportetrack.model.MensajeRespuesta
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.RecuperarRequest
import cl.duoc.soportetrack.model.RestablecerRequest
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.remote.UsuarioApiService
import cl.duoc.soportetrack.remote.llamarApi
import cl.duoc.soportetrack.remote.verificar

// Acceso a ms-usuarios. Cada función devuelve Result: éxito con el dato o fallo con un mensaje claro.
class UsuarioRepository(private val api: UsuarioApiService) {

    suspend fun login(correo: String, clave: String): Result<Usuario> =
        llamarApi { api.login(LoginRequest(correo.trim(), clave)) }

    suspend fun registrar(usuario: Usuario): Result<Usuario> =
        llamarApi { api.crear(usuario) }

    suspend fun actualizar(usuario: Usuario): Result<Usuario> =
        llamarApi { api.actualizar(usuario.id, usuario) }

    suspend fun listar(): Result<List<Usuario>> =
        llamarApi { api.listar() }

    suspend fun tecnicos(): Result<List<Usuario>> =
        llamarApi { api.listar(Perfiles.TECNICO) }

    suspend fun eliminar(id: Int): Result<Unit> =
        llamarApi { verificar(api.eliminar(id)) }

    suspend fun solicitarCodigo(correo: String): Result<MensajeRespuesta> =
        llamarApi { api.recuperar(RecuperarRequest(correo.trim())) }

    suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Result<MensajeRespuesta> =
        llamarApi { api.restablecer(RestablecerRequest(correo.trim(), codigo.trim(), nuevaClave)) }
}
