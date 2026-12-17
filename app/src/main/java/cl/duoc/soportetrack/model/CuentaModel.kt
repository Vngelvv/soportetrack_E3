package cl.duoc.soportetrack.model

// ===================================================================
//  Formularios de cuenta: registro, recuperación de contraseña,
//  modificación de perfil y gestión de usuarios (administrador).
//  Igual que en los otros formularios: un UiState, un objeto de errores
//  (null = campo válido) y funciones de validación fuera de la UI.
// ===================================================================

// ----- Validaciones reutilizables -----

fun validarNombre(nombre: String): String? {
    return if (nombre.isBlank()) {
        "Ingresa tu nombre"
    } else if (nombre.trim().length < 3) {
        "El nombre debe tener al menos 3 caracteres"
    } else if (nombre.length > 60) {
        "El nombre no puede superar los 60 caracteres"
    } else if (nombre.any { it.isDigit() }) {
        "El nombre no puede contener números"
    } else {
        null
    }
}

fun validarCorreo(correo: String): String? {
    val patron = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    return if (correo.isBlank()) {
        "Ingresa tu correo"
    } else if (!patron.matches(correo.trim())) {
        "El correo no tiene un formato válido"
    } else {
        null
    }
}

// La contraseña debe tener 6 caracteres o más, con al menos una letra y un número
fun validarClaveNueva(clave: String): String? {
    return if (clave.isBlank()) {
        "Ingresa una contraseña"
    } else if (clave.length < 6) {
        "La contraseña debe tener al menos 6 caracteres"
    } else if (!clave.any { it.isDigit() } || !clave.any { it.isLetter() }) {
        "Usa al menos una letra y un número"
    } else {
        null
    }
}

fun validarConfirmacion(clave: String, confirmacion: String): String? {
    return if (confirmacion.isBlank()) {
        "Repite la contraseña"
    } else if (clave != confirmacion) {
        "Las contraseñas no coinciden"
    } else {
        null
    }
}

// Teléfono opcional en formato chileno: +569XXXXXXXX
fun validarTelefono(telefono: String): String? {
    val limpio = telefono.replace(" ", "")
    return if (limpio.isBlank()) {
        null
    } else if (!Regex("^\\+569\\d{8}$").matches(limpio)) {
        "Usa el formato +569XXXXXXXX"
    } else {
        null
    }
}

fun validarEmpresa(empresa: String): String? {
    return if (empresa.isBlank()) "Ingresa la empresa u organización" else null
}

// ===================================================================
//  Registro de usuario (siempre se registra como Cliente)
// ===================================================================

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val empresa: String = "",
    val telefono: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val aceptaTerminos: Boolean = false,
    val enviando: Boolean = false,
    val mensajeError: String? = null,
    val registrado: Boolean = false,
    val errores: RegistroErrores = RegistroErrores()
)

data class RegistroErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val empresa: String? = null,
    val telefono: String? = null,
    val clave: String? = null,
    val confirmarClave: String? = null,
    val terminos: String? = null
)

fun validarRegistro(estado: RegistroUiState): RegistroErrores {
    return RegistroErrores(
        nombre = validarNombre(estado.nombre),
        correo = validarCorreo(estado.correo),
        empresa = validarEmpresa(estado.empresa),
        telefono = validarTelefono(estado.telefono),
        clave = validarClaveNueva(estado.clave),
        confirmarClave = validarConfirmacion(estado.clave, estado.confirmarClave),
        terminos = if (estado.aceptaTerminos) null else "Debes aceptar los términos"
    )
}

fun registroValido(e: RegistroErrores): Boolean {
    return e.nombre == null && e.correo == null && e.empresa == null && e.telefono == null &&
            e.clave == null && e.confirmarClave == null && e.terminos == null
}

fun usuarioDesdeRegistro(estado: RegistroUiState): Usuario {
    return Usuario(
        nombre = estado.nombre.trim(),
        correo = estado.correo.trim().lowercase(),
        clave = estado.clave,
        perfil = Perfiles.CLIENTE,
        empresa = estado.empresa.trim(),
        telefono = estado.telefono.replace(" ", "")
    )
}

// ===================================================================
//  Recuperación de contraseña (2 pasos)
//  1) correo -> el servidor genera un código (aviso simulado)
//  2) código + nueva contraseña
// ===================================================================

data class RecuperarUiState(
    val paso: Int = 1,
    val correo: String = "",
    val codigo: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val codigoSimulado: String = "",   // lo que "llegaría por correo"
    val enviando: Boolean = false,
    val mensaje: String? = null,
    val mensajeError: String? = null,
    val terminado: Boolean = false,
    val errores: RecuperarErrores = RecuperarErrores()
)

data class RecuperarErrores(
    val correo: String? = null,
    val codigo: String? = null,
    val clave: String? = null,
    val confirmarClave: String? = null
)

fun validarCodigoRecuperacion(codigo: String): String? {
    return if (codigo.isBlank()) {
        "Ingresa el código"
    } else if (!Regex("^\\d{6}$").matches(codigo.trim())) {
        "El código tiene 6 números"
    } else {
        null
    }
}

fun validarPasoRestablecer(estado: RecuperarUiState): RecuperarErrores {
    return RecuperarErrores(
        codigo = validarCodigoRecuperacion(estado.codigo),
        clave = validarClaveNueva(estado.clave),
        confirmarClave = validarConfirmacion(estado.clave, estado.confirmarClave)
    )
}

fun recuperarValido(e: RecuperarErrores): Boolean {
    return e.correo == null && e.codigo == null && e.clave == null && e.confirmarClave == null
}

// ===================================================================
//  Modificación de perfil (usuario conectado)
// ===================================================================

data class PerfilUiState(
    val usuario: Usuario? = null,
    val nombre: String = "",
    val empresa: String = "",
    val telefono: String = "",
    val claveNueva: String = "",      // opcional: vacía = no cambia
    val confirmarClave: String = "",
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val mensajeError: String? = null,
    val errores: PerfilErrores = PerfilErrores()
)

data class PerfilErrores(
    val nombre: String? = null,
    val empresa: String? = null,
    val telefono: String? = null,
    val claveNueva: String? = null,
    val confirmarClave: String? = null
)

fun validarPerfil(estado: PerfilUiState): PerfilErrores {
    val cambiaClave = estado.claveNueva.isNotEmpty() || estado.confirmarClave.isNotEmpty()
    return PerfilErrores(
        nombre = validarNombre(estado.nombre),
        empresa = validarEmpresa(estado.empresa),
        telefono = validarTelefono(estado.telefono),
        claveNueva = if (cambiaClave) validarClaveNueva(estado.claveNueva) else null,
        confirmarClave = if (cambiaClave) validarConfirmacion(estado.claveNueva, estado.confirmarClave) else null
    )
}

fun perfilValido(e: PerfilErrores): Boolean {
    return e.nombre == null && e.empresa == null && e.telefono == null &&
            e.claveNueva == null && e.confirmarClave == null
}

fun usuarioDesdePerfil(estado: PerfilUiState): Usuario? {
    val actual = estado.usuario ?: return null
    return actual.copy(
        nombre = estado.nombre.trim(),
        empresa = estado.empresa.trim(),
        telefono = estado.telefono.replace(" ", ""),
        clave = estado.claveNueva   // "" = el servidor mantiene la contraseña anterior
    )
}

// ===================================================================
//  Gestión de usuarios (solo Administrador): crear, editar, activar, eliminar
// ===================================================================

data class UsuarioFormulario(
    val idEditando: Int = 0,   // 0 = usuario nuevo
    val nombre: String = "",
    val correo: String = "",
    val empresa: String = "SoporteTrack",
    val perfil: String = Perfiles.TECNICO,
    val clave: String = "",
    val activo: Boolean = true
)

data class UsuarioFormularioErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val empresa: String? = null,
    val perfil: String? = null,
    val clave: String? = null
)

data class UsuariosUiState(
    val usuarios: List<Usuario> = emptyList(),
    val cargando: Boolean = false,
    val mostrarFormulario: Boolean = false,
    val formulario: UsuarioFormulario = UsuarioFormulario(),
    val errores: UsuarioFormularioErrores = UsuarioFormularioErrores(),
    val mensaje: String? = null,
    val mensajeError: String? = null
)

fun validarUsuarioFormulario(f: UsuarioFormulario): UsuarioFormularioErrores {
    val esNuevo = f.idEditando == 0
    return UsuarioFormularioErrores(
        nombre = validarNombre(f.nombre),
        correo = validarCorreo(f.correo),
        empresa = validarEmpresa(f.empresa),
        perfil = if (Perfiles.todos.contains(f.perfil)) null else "Selecciona un perfil",
        // Al editar, la contraseña es opcional
        clave = if (esNuevo || f.clave.isNotEmpty()) validarClaveNueva(f.clave) else null
    )
}

fun usuarioFormularioValido(e: UsuarioFormularioErrores): Boolean {
    return e.nombre == null && e.correo == null && e.empresa == null && e.perfil == null && e.clave == null
}

fun usuarioDesdeFormulario(f: UsuarioFormulario): Usuario {
    return Usuario(
        id = f.idEditando,
        nombre = f.nombre.trim(),
        correo = f.correo.trim().lowercase(),
        clave = f.clave,
        perfil = f.perfil,
        empresa = f.empresa.trim(),
        activo = f.activo
    )
}

fun formularioDesdeUsuario(u: Usuario): UsuarioFormulario {
    return UsuarioFormulario(
        idEditando = u.id,
        nombre = u.nombre,
        correo = u.correo,
        empresa = u.empresa,
        perfil = u.perfil,
        clave = "",
        activo = u.activo
    )
}
