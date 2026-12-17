package cl.duoc.soportetrack.model

// ===== Estado del formulario "Nueva solicitud" =====
data class NuevaSolicitudUiState(
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val servicio: String = "",
    val sitioWeb: String = "",
    val evidencia: EvidenciaFicticia? = null,
    val servicios: List<ServicioCatalogo> = emptyList(),  // catálogo desde ms-catalogo
    val catalogoDesdeServidor: Boolean = false,
    val borradorGuardado: Boolean = false,
    val enviando: Boolean = false,
    val mensaje: String? = null,
    val mensajeError: String? = null,
    val solicitudCreada: SolicitudEntity? = null,
    val errores: NuevaSolicitudErrores = NuevaSolicitudErrores()
)

// null = campo válido; texto = mensaje de error
data class NuevaSolicitudErrores(
    val titulo: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val servicio: String? = null,
    val sitioWeb: String? = null,
    val evidencia: String? = null
)

// ===== Catálogo =====
// Si el microservicio de catálogo no responde se usa la lista local de respaldo
fun catalogoDeRespaldo(): List<ServicioCatalogo> {
    return Servicios.todos.mapIndexed { i, nombre -> ServicioCatalogo(id = i + 1, nombre = nombre) }
}

// ===== Evidencia tomada con la cámara o elegida de la galería =====
fun evidenciaDesdeFoto(nombreArchivo: String, tamanoBytes: Long, uri: String): EvidenciaFicticia {
    val extension = nombreArchivo.substringAfterLast('.', "jpg").lowercase()
    val tipo = if (extension == "jpeg") "jpg" else extension
    val kb = ((tamanoBytes + 1023) / 1024).toInt()
    return EvidenciaFicticia(nombre = nombreArchivo, tipo = tipo, tamanoKb = kb, uri = uri)
}

// ===== Validaciones =====

fun validarEvidencia(evidencia: EvidenciaFicticia?): String? {
    return if (evidencia == null) {
        null // la evidencia es opcional
    } else if (!EvidenciasFicticias.formatosPermitidos.contains(evidencia.tipo)) {
        "Formato no permitido. Solo se aceptan PNG, JPG o PDF"
    } else if (evidencia.tamanoKb > EvidenciasFicticias.tamanoMaximoKb) {
        "El archivo supera el tamaño máximo de 5 MB"
    } else {
        null
    }
}

fun validarNuevaSolicitud(estado: NuevaSolicitudUiState): NuevaSolicitudErrores {
    val errorTitulo = if (estado.titulo.isBlank()) {
        "El título es obligatorio"
    } else if (estado.titulo.trim().length < 5) {
        "El título debe tener al menos 5 caracteres"
    } else if (estado.titulo.length > 60) {
        "El título no puede superar los 60 caracteres"
    } else {
        null
    }

    val errorDescripcion = if (estado.descripcion.isBlank()) {
        "Describe la necesidad"
    } else if (estado.descripcion.trim().length < 15) {
        "La descripción debe tener al menos 15 caracteres"
    } else if (estado.descripcion.length > 500) {
        "La descripción no puede superar los 500 caracteres"
    } else {
        null
    }

    val errorCategoria = if (estado.categoria.isBlank()) "Selecciona una categoría" else null

    val errorServicio = if (estado.servicio.isBlank()) "Selecciona el servicio relacionado" else null

    // El sitio web es opcional ("cuando corresponda")
    val errorSitio = if (estado.sitioWeb.isBlank()) {
        null
    } else if (!estado.sitioWeb.startsWith("https://") && !estado.sitioWeb.startsWith("http://")) {
        "La dirección debe comenzar con https://"
    } else if (!estado.sitioWeb.contains(".")) {
        "Ingresa una dirección web válida"
    } else {
        null
    }

    return NuevaSolicitudErrores(
        titulo = errorTitulo,
        descripcion = errorDescripcion,
        categoria = errorCategoria,
        servicio = errorServicio,
        sitioWeb = errorSitio,
        evidencia = validarEvidencia(estado.evidencia)
    )
}

fun formularioValido(errores: NuevaSolicitudErrores): Boolean {
    return errores.titulo == null &&
            errores.descripcion == null &&
            errores.categoria == null &&
            errores.servicio == null &&
            errores.sitioWeb == null &&
            errores.evidencia == null
}

// ===== Creación de la solicitud =====

// La solicitud siempre comienza en estado "Recibida".
// El id y el código único (SOL-0001, SOL-0002...) los asigna ms-solicitudes al guardarla.
fun crearSolicitud(
    estado: NuevaSolicitudUiState,
    cliente: Usuario,
    ahora: Long
): SolicitudEntity {
    return SolicitudEntity(
        codigo = "",
        clienteCorreo = cliente.correo,
        clienteNombre = cliente.nombre,
        empresa = cliente.empresa,
        titulo = estado.titulo.trim(),
        descripcion = estado.descripcion.trim(),
        categoria = estado.categoria,
        servicio = estado.servicio,
        sitioWeb = estado.sitioWeb.trim(),
        estado = Estados.RECIBIDA,
        fechaCreacion = ahora,
        fechaActualizacion = ahora
    )
}

// Registros que acompañan a una solicitud recién guardada (ya tiene id de Room)
fun registroCreacion(
    creada: SolicitudEntity,
    cliente: Usuario,
    evidencia: EvidenciaFicticia?,
    ahora: Long
): CambioSolicitud {
    val evento = HistorialEntity(
        solicitudId = creada.id,
        estadoAnterior = "",
        estadoNuevo = Estados.RECIBIDA,
        accion = "Solicitud registrada",
        comentario = "Código asignado: ${creada.codigo}",
        perfil = cliente.perfil,
        usuarioNombre = cliente.nombre,
        fecha = ahora,
        evidencia = evidencia?.nombre ?: ""
    )

    val archivo = if (evidencia == null) {
        null
    } else {
        EvidenciaEntity(
            solicitudId = creada.id,
            nombreArchivo = evidencia.nombre,
            tipo = evidencia.tipo,
            tamanoKb = evidencia.tamanoKb,
            fecha = ahora,
            usuarioNombre = cliente.nombre,
            descripcion = "Adjunto al registrar la solicitud",
            uri = evidencia.uri
        )
    }

    val aviso = AvisoEntity(
        destinatario = Perfiles.GESTION,
        codigoSolicitud = creada.codigo,
        mensaje = "Nueva solicitud recibida: ${creada.codigo} - ${creada.titulo}",
        fecha = ahora
    )

    return CambioSolicitud(
        solicitud = creada,
        evento = evento,
        avisos = listOf(aviso),
        evidencia = archivo
    )
}

// ===== Mensaje estructurado para WhatsApp (sección 3.4) =====
// Solo código, título, categoría y referencia ficticia: sin datos sensibles.
fun construirMensajeWhatsApp(solicitud: SolicitudEntity): String {
    return "Hola, registré una solicitud en SoporteTrack.\n" +
            "Código: ${solicitud.codigo}\n" +
            "Título: ${solicitud.titulo}\n" +
            "Categoría: ${solicitud.categoria}\n" +
            "Seguimiento: https://seguimiento.demo.test/${solicitud.codigo}"
}
