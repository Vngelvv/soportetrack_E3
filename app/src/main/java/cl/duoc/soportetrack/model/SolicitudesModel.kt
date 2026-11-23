package cl.duoc.soportetrack.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ===================================================================
//  Estados (data class) usados por SolicitudesViewModel
// ===================================================================

data class FiltrosSolicitud(
    val texto: String = "",
    val estado: String = TODOS,
    val prioridad: String = TODOS,
    val cliente: String = TODOS,
    val responsable: String = TODOS,
    val soloAtrasadas: Boolean = false
)

data class ResumenSolicitudes(
    val total: Int = 0,
    val porEstado: List<Pair<String, Int>> = emptyList(),
    val porPrioridad: List<Pair<String, Int>> = emptyList(),
    val porResponsable: List<Pair<String, Int>> = emptyList(),
    val atrasadas: Int = 0
)

data class SolicitudesUiState(
    val usuario: Usuario? = null,
    // Datos tal como vienen de Room
    val todas: List<SolicitudEntity> = emptyList(),
    val historial: List<HistorialEntity> = emptyList(),
    val evidencias: List<EvidenciaEntity> = emptyList(),
    val avisos: List<AvisoEntity> = emptyList(),
    // Datos ya preparados para la pantalla según el perfil
    val visibles: List<SolicitudEntity> = emptyList(),
    val idsAtrasadas: List<Int> = emptyList(),
    val avisosUsuario: List<AvisoEntity> = emptyList(),
    val resumen: ResumenSolicitudes = ResumenSolicitudes(),
    val filtros: FiltrosSolicitud = FiltrosSolicitud(),
    val mostrarFiltros: Boolean = false,
    // Detalle
    val seleccionadaId: Int = 0,
    val seleccionada: SolicitudEntity? = null,
    val historialSeleccionada: List<HistorialEntity> = emptyList(),
    val evidenciasSeleccionada: List<EvidenciaEntity> = emptyList(),
    val acciones: List<String> = emptyList(),
    val panelAbierto: String = "",
    val comentario: String = "",
    val mensaje: String? = null
)

// Resultado de una acción: lo que se debe guardar en Room
data class CambioSolicitud(
    val solicitud: SolicitudEntity,
    val evento: HistorialEntity,
    val avisos: List<AvisoEntity> = emptyList(),
    val evidencia: EvidenciaEntity? = null
)

// Regla de una acción: qué perfiles la pueden ejecutar y en qué estados
data class ReglaAccion(
    val perfiles: List<String>,
    val estados: List<String>
)

// ===================================================================
//  Acciones disponibles y control de acceso por perfil
// ===================================================================

object Acciones {
    val TOMAR_REVISION = "Tomar en revisión"
    val CLASIFICAR = "Clasificar"
    val PRIORIZAR = "Definir prioridad"
    val ASIGNAR = "Asignar responsable"
    val SOLICITAR_INFO = "Solicitar información"
    val RESPONDER_INFO = "Responder información"
    val COMENTAR = "Agregar comentario"
    val INICIAR = "Iniciar trabajo"
    val AVANCE = "Registrar avance"
    val EVIDENCIA = "Adjuntar evidencia"
    val SOLUCION = "Registrar solución"
    val CONFIRMAR = "Confirmar resolución"
    val REABRIR = "Solicitar reapertura"
    val CERRAR = "Cerrar solicitud"
    val CANCELAR = "Cancelar solicitud"

    val todas = listOf(
        TOMAR_REVISION, CLASIFICAR, PRIORIZAR, ASIGNAR, SOLICITAR_INFO,
        RESPONDER_INFO, COMENTAR, INICIAR, AVANCE, EVIDENCIA, SOLUCION,
        CONFIRMAR, REABRIR, CERRAR, CANCELAR
    )
}

fun reglaDe(accion: String): ReglaAccion {
    val cliente = Perfiles.CLIENTE
    val admin = Perfiles.ADMINISTRADOR
    val tecnico = Perfiles.TECNICO

    return when (accion) {
        Acciones.TOMAR_REVISION -> ReglaAccion(listOf(admin), listOf(Estados.RECIBIDA))
        Acciones.CLASIFICAR -> ReglaAccion(listOf(admin), Estados.activos)
        Acciones.PRIORIZAR -> ReglaAccion(listOf(admin), Estados.activos)
        Acciones.ASIGNAR -> ReglaAccion(
            listOf(admin),
            listOf(Estados.EN_REVISION, Estados.ASIGNADA, Estados.EN_PROCESO)
        )
        Acciones.SOLICITAR_INFO -> ReglaAccion(
            listOf(admin, tecnico),
            listOf(Estados.EN_REVISION, Estados.ASIGNADA, Estados.EN_PROCESO)
        )
        Acciones.RESPONDER_INFO -> ReglaAccion(listOf(cliente), listOf(Estados.PENDIENTE_INFO))
        Acciones.COMENTAR -> ReglaAccion(listOf(cliente, admin, tecnico), Estados.activos + Estados.RESUELTA)
        Acciones.INICIAR -> ReglaAccion(listOf(tecnico), listOf(Estados.ASIGNADA))
        Acciones.AVANCE -> ReglaAccion(listOf(tecnico), listOf(Estados.EN_PROCESO))
        Acciones.EVIDENCIA -> ReglaAccion(listOf(cliente, tecnico), Estados.activos)
        Acciones.SOLUCION -> ReglaAccion(listOf(tecnico), listOf(Estados.EN_PROCESO))
        Acciones.CONFIRMAR -> ReglaAccion(listOf(cliente), listOf(Estados.RESUELTA))
        Acciones.REABRIR -> ReglaAccion(listOf(cliente), listOf(Estados.RESUELTA, Estados.CERRADA))
        Acciones.CERRAR -> ReglaAccion(listOf(admin), listOf(Estados.RESUELTA))
        Acciones.CANCELAR -> ReglaAccion(listOf(admin), Estados.activos)
        else -> ReglaAccion(emptyList(), emptyList())
    }
}

// Devuelve null si la acción está permitida, o el motivo por el que no lo está
fun validarAccion(solicitud: SolicitudEntity, usuario: Usuario, accion: String): String? {
    val regla = reglaDe(accion)

    if (!regla.perfiles.contains(usuario.perfil)) {
        return "Tu perfil no puede realizar esta acción"
    }
    if (usuario.perfil == Perfiles.CLIENTE && solicitud.clienteCorreo != usuario.correo) {
        return "Solo puedes gestionar tus propias solicitudes"
    }
    if (usuario.perfil == Perfiles.TECNICO && solicitud.responsableCorreo != usuario.correo) {
        return "Esta solicitud no está asignada a ti"
    }
    if (!regla.estados.contains(solicitud.estado)) {
        return "No se puede \"$accion\" en estado ${solicitud.estado}"
    }
    if (accion == Acciones.CONFIRMAR && solicitud.confirmacionCierre) {
        return "La resolución ya fue confirmada"
    }
    if (accion == Acciones.CERRAR && !solicitud.confirmacionCierre) {
        return "El cliente aún no confirma la resolución"
    }
    return null
}

fun accionesDisponibles(solicitud: SolicitudEntity, usuario: Usuario): List<String> {
    return Acciones.todas.filter { validarAccion(solicitud, usuario, it) == null }
}

// ===================================================================
//  Consultas: visibilidad, filtros, atrasos y resumen
// ===================================================================

// Cliente: solo las suyas. Técnico: solo las asignadas. Administrador: todas.
fun solicitudesPermitidas(todas: List<SolicitudEntity>, usuario: Usuario): List<SolicitudEntity> {
    return when (usuario.perfil) {
        Perfiles.CLIENTE -> todas.filter { it.clienteCorreo == usuario.correo }
        Perfiles.TECNICO -> todas.filter { it.responsableCorreo == usuario.correo }
        else -> todas
    }
}

fun esAtrasada(solicitud: SolicitudEntity, ahora: Long): Boolean {
    if (!Estados.activos.contains(solicitud.estado)) {
        return false
    }
    val plazoMillis = Prioridades.plazoHoras(solicitud.prioridad) * 60L * 60L * 1000L
    return ahora - solicitud.fechaCreacion > plazoMillis
}

fun filtrarSolicitudes(
    lista: List<SolicitudEntity>,
    filtros: FiltrosSolicitud,
    ahora: Long
): List<SolicitudEntity> {
    return lista.filter { s ->
        val coincideTexto = filtros.texto.isBlank() ||
                s.codigo.contains(filtros.texto.trim(), ignoreCase = true) ||
                s.titulo.contains(filtros.texto.trim(), ignoreCase = true)
        val coincideEstado = filtros.estado == TODOS || s.estado == filtros.estado
        val coincidePrioridad = filtros.prioridad == TODOS || s.prioridad == filtros.prioridad
        val coincideCliente = filtros.cliente == TODOS || s.clienteNombre == filtros.cliente
        val coincideResponsable = filtros.responsable == TODOS || s.responsableNombre == filtros.responsable
        val coincideAtraso = !filtros.soloAtrasadas || esAtrasada(s, ahora)

        coincideTexto && coincideEstado && coincidePrioridad &&
                coincideCliente && coincideResponsable && coincideAtraso
    }
}

fun calcularResumen(lista: List<SolicitudEntity>, ahora: Long): ResumenSolicitudes {
    val porEstado = Estados.todos.map { estado ->
        estado to lista.count { it.estado == estado }
    }
    val porPrioridad = Prioridades.todas.map { prioridad ->
        prioridad to lista.count { it.prioridad == prioridad }
    } + ("Sin definir" to lista.count { it.prioridad.isBlank() })

    val porResponsable = DatosFicticios.tecnicos().map { tecnico ->
        tecnico.nombre to lista.count { it.responsableCorreo == tecnico.correo }
    } + ("Sin asignar" to lista.count { it.responsableCorreo.isBlank() })

    return ResumenSolicitudes(
        total = lista.size,
        porEstado = porEstado,
        porPrioridad = porPrioridad,
        porResponsable = porResponsable,
        atrasadas = lista.count { esAtrasada(it, ahora) }
    )
}

// El cliente no ve comentarios internos
fun historialDeSolicitud(
    historial: List<HistorialEntity>,
    solicitudId: Int,
    usuario: Usuario
): List<HistorialEntity> {
    return historial.filter {
        it.solicitudId == solicitudId && (usuario.perfil != Perfiles.CLIENTE || it.visibleCliente)
    }
}

fun evidenciasDeSolicitud(evidencias: List<EvidenciaEntity>, solicitudId: Int): List<EvidenciaEntity> {
    return evidencias.filter { it.solicitudId == solicitudId }
}

fun avisosPara(avisos: List<AvisoEntity>, usuario: Usuario): List<AvisoEntity> {
    return avisos.filter { it.destinatario == usuario.correo || it.destinatario == usuario.perfil }
}

fun formatearFecha(millis: Long): String {
    return if (millis == 0L) "-" else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

// ===================================================================
//  Acciones sobre una solicitud: cada una devuelve Result (guía "Result")
// ===================================================================

private fun fallo(mensaje: String): Result<CambioSolicitud> {
    return Result.failure(IllegalArgumentException(mensaje))
}

private fun validarTexto(texto: String, campo: String, minimo: Int = 5): String? {
    return if (texto.isBlank()) {
        "Escribe $campo"
    } else if (texto.trim().length < minimo) {
        "El texto de $campo debe tener al menos $minimo caracteres"
    } else {
        null
    }
}

// Avisos simulados: al cliente (si el evento es visible), al responsable y a los administradores
fun generarAvisos(
    solicitud: SolicitudEntity,
    accion: String,
    autor: Usuario,
    visibleCliente: Boolean,
    ahora: Long
): List<AvisoEntity> {
    val mensaje = "${solicitud.codigo}: $accion (estado ${solicitud.estado})"

    val alCliente = if (visibleCliente && autor.correo != solicitud.clienteCorreo) {
        listOf(AvisoEntity(destinatario = solicitud.clienteCorreo, codigoSolicitud = solicitud.codigo, mensaje = mensaje, fecha = ahora))
    } else {
        emptyList()
    }
    val alResponsable = if (solicitud.responsableCorreo.isNotBlank() && autor.correo != solicitud.responsableCorreo) {
        listOf(AvisoEntity(destinatario = solicitud.responsableCorreo, codigoSolicitud = solicitud.codigo, mensaje = mensaje, fecha = ahora))
    } else {
        emptyList()
    }
    val alAdministrador = if (autor.perfil != Perfiles.ADMINISTRADOR) {
        listOf(AvisoEntity(destinatario = Perfiles.ADMINISTRADOR, codigoSolicitud = solicitud.codigo, mensaje = mensaje, fecha = ahora))
    } else {
        emptyList()
    }
    return alCliente + alResponsable + alAdministrador
}

// Arma el cambio con su evento de historial (fecha, usuario, perfil y acción)
private fun construirCambio(
    anterior: SolicitudEntity,
    actualizada: SolicitudEntity,
    usuario: Usuario,
    accion: String,
    comentario: String,
    ahora: Long,
    visibleCliente: Boolean = true,
    evidencia: EvidenciaEntity? = null
): CambioSolicitud {
    val solicitudFinal = actualizada.copy(fechaActualizacion = ahora)
    val evento = HistorialEntity(
        solicitudId = anterior.id,
        estadoAnterior = anterior.estado,
        estadoNuevo = solicitudFinal.estado,
        accion = accion,
        comentario = comentario.trim(),
        perfil = usuario.perfil,
        usuarioNombre = usuario.nombre,
        fecha = ahora,
        evidencia = evidencia?.nombreArchivo ?: "",
        visibleCliente = visibleCliente
    )
    return CambioSolicitud(
        solicitud = solicitudFinal,
        evento = evento,
        avisos = generarAvisos(solicitudFinal, accion, usuario, visibleCliente, ahora),
        evidencia = evidencia
    )
}

fun tomarEnRevision(s: SolicitudEntity, u: Usuario, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.TOMAR_REVISION)
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(estado = Estados.EN_REVISION), u, "Solicitud tomada en revisión", "", ahora))
    }
}

fun clasificar(s: SolicitudEntity, u: Usuario, categoria: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.CLASIFICAR)
        ?: if (!Categorias.todas.contains(categoria)) "Categoría no válida" else null
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(categoria = categoria), u, "Clasificada como: $categoria", "Categoría anterior: ${s.categoria}", ahora))
    }
}

fun definirPrioridad(s: SolicitudEntity, u: Usuario, prioridad: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.PRIORIZAR)
        ?: if (!Prioridades.todas.contains(prioridad)) "Prioridad no válida" else null
    val anterior = if (s.prioridad.isBlank()) "Sin definir" else s.prioridad
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(prioridad = prioridad), u, "Cambio de prioridad: $anterior → $prioridad", "", ahora))
    }
}

fun asignarResponsable(s: SolicitudEntity, u: Usuario, nombreTecnico: String, ahora: Long): Result<CambioSolicitud> {
    val tecnico = DatosFicticios.tecnicos().find { it.nombre == nombreTecnico }
    val error = validarAccion(s, u, Acciones.ASIGNAR)
        ?: if (tecnico == null) "Selecciona un técnico válido"
        else if (s.prioridad.isBlank()) "Define la prioridad antes de asignar"
        else if (s.responsableCorreo == tecnico.correo) "La solicitud ya está asignada a ${tecnico.nombre}"
        else null

    if (error != null || tecnico == null) {
        return fallo(error ?: "Selecciona un técnico válido")
    }
    val accion = if (s.responsableCorreo.isBlank()) {
        "Asignada a ${tecnico.nombre}"
    } else {
        "Reasignada de ${s.responsableNombre} a ${tecnico.nombre}"
    }
    val actualizada = s.copy(
        estado = Estados.ASIGNADA,
        responsableCorreo = tecnico.correo,
        responsableNombre = tecnico.nombre
    )
    return Result.success(construirCambio(s, actualizada, u, accion, "", ahora))
}

fun solicitarInformacion(s: SolicitudEntity, u: Usuario, comentario: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.SOLICITAR_INFO) ?: validarTexto(comentario, "qué información necesitas")
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(estado = Estados.PENDIENTE_INFO), u, "Solicitud de información al cliente", comentario, ahora))
    }
}

// Al responder vuelve a revisión, o a "Asignada" si ya tenía responsable
fun responderInformacion(s: SolicitudEntity, u: Usuario, comentario: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.RESPONDER_INFO) ?: validarTexto(comentario, "tu respuesta")
    val nuevoEstado = if (s.responsableCorreo.isBlank()) Estados.EN_REVISION else Estados.ASIGNADA
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(estado = nuevoEstado), u, "Respuesta del cliente", comentario, ahora))
    }
}

// El cliente siempre comenta de forma visible; administrador y técnico pueden comentar en forma interna
fun agregarComentario(s: SolicitudEntity, u: Usuario, comentario: String, interno: Boolean, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.COMENTAR) ?: validarTexto(comentario, "un comentario")
    val esInterno = interno && u.perfil != Perfiles.CLIENTE
    val accion = if (esInterno) "Comentario interno" else "Comentario"
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s, u, accion, comentario, ahora, visibleCliente = !esInterno))
    }
}

fun iniciarTrabajo(s: SolicitudEntity, u: Usuario, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.INICIAR)
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(estado = Estados.EN_PROCESO), u, "Trabajo iniciado", "", ahora))
    }
}

fun registrarAvance(s: SolicitudEntity, u: Usuario, comentario: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.AVANCE) ?: validarTexto(comentario, "el avance")
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s, u, "Avance registrado", comentario, ahora))
    }
}

fun adjuntarEvidencia(
    s: SolicitudEntity,
    u: Usuario,
    evidencia: EvidenciaFicticia?,
    descripcion: String,
    ahora: Long
): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.EVIDENCIA)
        ?: if (evidencia == null) "Selecciona un archivo de prueba" else validarEvidencia(evidencia)

    if (error != null || evidencia == null) {
        return fallo(error ?: "Selecciona un archivo de prueba")
    }
    val archivo = EvidenciaEntity(
        solicitudId = s.id,
        nombreArchivo = evidencia.nombre,
        tipo = evidencia.tipo,
        tamanoKb = evidencia.tamanoKb,
        fecha = ahora,
        usuarioNombre = u.nombre,
        descripcion = descripcion.trim()
    )
    return Result.success(construirCambio(s, s, u, "Evidencia adjuntada", descripcion, ahora, evidencia = archivo))
}

fun registrarSolucion(s: SolicitudEntity, u: Usuario, solucion: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.SOLUCION) ?: validarTexto(solucion, "la solución", 10)
    val actualizada = s.copy(
        estado = Estados.RESUELTA,
        solucion = solucion.trim(),
        fechaResolucion = ahora,
        confirmacionCierre = false
    )
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, actualizada, u, "Solución registrada", solucion, ahora))
    }
}

fun confirmarResolucion(s: SolicitudEntity, u: Usuario, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.CONFIRMAR)
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(confirmacionCierre = true), u, "Cliente confirma la resolución", "", ahora))
    }
}

fun solicitarReapertura(s: SolicitudEntity, u: Usuario, motivo: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.REABRIR) ?: validarTexto(motivo, "el motivo de la reapertura")
    val actualizada = s.copy(
        estado = Estados.EN_REVISION,
        confirmacionCierre = false,
        fechaResolucion = 0L
    )
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, actualizada, u, "Solicitud reabierta", motivo, ahora))
    }
}

fun cerrarSolicitud(s: SolicitudEntity, u: Usuario, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.CERRAR)
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, s.copy(estado = Estados.CERRADA), u, "Solicitud cerrada", "Cierre con conformidad del cliente", ahora))
    }
}

fun cancelarSolicitud(s: SolicitudEntity, u: Usuario, motivo: String, ahora: Long): Result<CambioSolicitud> {
    val error = validarAccion(s, u, Acciones.CANCELAR) ?: validarTexto(motivo, "el motivo de cancelación")
    val actualizada = s.copy(estado = Estados.CANCELADA, motivoCancelacion = motivo.trim())
    return if (error != null) {
        fallo(error)
    } else {
        Result.success(construirCambio(s, actualizada, u, "Solicitud cancelada", motivo, ahora))
    }
}

// ===================================================================
//  Datos simulados de respaldo (se cargan solo si la base está vacía)
// ===================================================================

fun solicitudesDePrueba(ahora: Long): List<SolicitudEntity> {
    val hora = 60L * 60L * 1000L
    return listOf(
        SolicitudEntity(
            codigo = "SOL-0001",
            clienteCorreo = "cliente1@demo.test",
            clienteNombre = "Camila Cliente",
            empresa = "Panadería Ficticia SpA",
            titulo = "Formulario de contacto no envía",
            descripcion = "El formulario de contacto del sitio muestra un error al presionar Enviar.",
            categoria = "Incidente técnico",
            servicio = "Sitio web corporativo",
            sitioWeb = "https://panaderia.demo.test",
            fechaCreacion = ahora - 72L * hora,   // atrasada
            fechaActualizacion = ahora - 72L * hora
        ),
        SolicitudEntity(
            codigo = "SOL-0002",
            clienteCorreo = "cliente2@demo.test",
            clienteNombre = "Diego Cliente",
            empresa = "Ferretería Demo Ltda.",
            titulo = "Crear casilla de correo nueva",
            descripcion = "Necesitamos una casilla para el área de ventas con reenvío a gerencia.",
            categoria = "Soporte de correo",
            prioridad = Prioridades.MEDIA,
            servicio = "Correo corporativo",
            estado = Estados.PENDIENTE_INFO,
            fechaCreacion = ahora - 5L * hora,
            fechaActualizacion = ahora - 4L * hora
        ),
        SolicitudEntity(
            codigo = "SOL-0003",
            clienteCorreo = "cliente1@demo.test",
            clienteNombre = "Camila Cliente",
            empresa = "Panadería Ficticia SpA",
            titulo = "Actualizar banner de temporada",
            descripcion = "Cambiar el banner principal de la portada por la promoción de invierno.",
            categoria = "Mantenimiento web",
            prioridad = Prioridades.BAJA,
            servicio = "Sitio web corporativo",
            estado = Estados.RESUELTA,
            responsableCorreo = "tecnico1@demo.test",
            responsableNombre = "Tomás Técnico",
            solucion = "Banner reemplazado y verificado en versión móvil y escritorio.",
            fechaCreacion = ahora - 30L * hora,
            fechaActualizacion = ahora - 2L * hora,
            fechaResolucion = ahora - 2L * hora
        )
    )
}

fun eventoDatoPrueba(solicitud: SolicitudEntity): HistorialEntity {
    return HistorialEntity(
        solicitudId = solicitud.id,
        estadoAnterior = "",
        estadoNuevo = solicitud.estado,
        accion = "Dato de prueba cargado",
        comentario = "Registro ficticio para la demostración",
        perfil = "Sistema",
        usuarioNombre = "Sistema",
        fecha = solicitud.fechaActualizacion
    )
}
