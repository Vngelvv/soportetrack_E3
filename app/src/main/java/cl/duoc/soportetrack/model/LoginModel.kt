package cl.duoc.soportetrack.model

import kotlinx.coroutines.delay

// ===== Estado de la pantalla de inicio de sesión =====
data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val autenticando: Boolean = false,
    val mostrarClave: Boolean = false,
    val mensajeError: String? = null,
    val errores: LoginErrores = LoginErrores()
)

// null = campo válido; texto = mensaje de error a mostrar
data class LoginErrores(
    val correo: String? = null,
    val clave: String? = null
)

// ===== Jerarquía de estados del login (guía "Suspend") =====
sealed class ResultadoLogin {
    data class Exito(val usuario: Usuario) : ResultadoLogin()
    data class Error(val mensaje: String) : ResultadoLogin()
    object Autenticando : ResultadoLogin()
}

// ===== Validaciones del formulario =====
fun validarLogin(estado: LoginUiState): LoginErrores {
    val errorCorreo = validarCorreo(estado.correo)

    val errorClave = if (estado.clave.isBlank()) {
        "Ingresa tu contraseña"
    } else if (estado.clave.length < 6) {
        "La contraseña debe tener al menos 6 caracteres"
    } else {
        null
    }

    return LoginErrores(correo = errorCorreo, clave = errorClave)
}

fun loginValido(errores: LoginErrores): Boolean {
    return errores.correo == null && errores.clave == null
}

// ===== Respaldo sin conexión: cuentas ficticias locales =====
// Se usa SOLO cuando ms-usuarios no responde (SinConexionException)
suspend fun autenticarUsuario(correo: String, clave: String): ResultadoLogin {
    delay(1000L)

    val usuario = DatosFicticios.usuarios.find {
        it.correo.equals(correo.trim(), ignoreCase = true) && it.clave == clave
    }

    return if (usuario == null) {
        ResultadoLogin.Error("Correo o contraseña incorrectos")
    } else if (!usuario.activo) {
        ResultadoLogin.Error("La cuenta está desactivada")
    } else {
        ResultadoLogin.Exito(usuario)
    }
}
