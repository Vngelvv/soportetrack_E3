package cl.duoc.soportetrack.model

import kotlinx.coroutines.delay

// ===== Estado de la pantalla de inicio de sesión =====
data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val autenticando: Boolean = false,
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
    val errorCorreo = if (estado.correo.isBlank()) {
        "Ingresa tu correo"
    } else if (!estado.correo.contains("@") || !estado.correo.contains(".")) {
        "El correo no tiene un formato válido"
    } else {
        null
    }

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

// ===== Función asíncrona de autenticación con cuentas ficticias =====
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
