package cl.duoc.soportetrack.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class ModelTest : StringSpec({

    val cliente = DatosFicticios.usuarios.find { it.correo == "cliente1@demo.test" }!!
    val otroCliente = DatosFicticios.usuarios.find { it.correo == "cliente2@demo.test" }!!
    val admin = DatosFicticios.usuarios.find { it.correo == "admin@demo.test" }!!
    val coordinador = DatosFicticios.usuarios.find { it.correo == "coordinador@demo.test" }!!
    val tecnicos = DatosFicticios.tecnicos()
    val tecnico = DatosFicticios.usuarios.find { it.correo == "tecnico1@demo.test" }!!
    val hora = 60L * 60L * 1000L

    val formularioCompleto = NuevaSolicitudUiState(
        titulo = "Error en formulario",
        descripcion = "El formulario de contacto no envía los mensajes.",
        categoria = "Incidente técnico",
        servicio = "Sitio web corporativo"
    )

    fun solicitudBase(estado: String = Estados.RECIBIDA): SolicitudEntity =
        crearSolicitud(formularioCompleto, cliente, 0L).copy(id = 1, codigo = "SOL-0001", estado = estado)

    // ----- Login -----

    "validarLogin muestra errores con campos vacíos" {
        val errores = validarLogin(LoginUiState())
        loginValido(errores) shouldBe false
        errores.correo shouldBe "Ingresa tu correo"
    }

    "autenticarUsuario acepta una cuenta ficticia válida" {
        runTest {
            val resultado = autenticarUsuario("admin@demo.test", "demo123")
            (resultado is ResultadoLogin.Exito) shouldBe true
        }
    }

    "autenticarUsuario rechaza credenciales inválidas" {
        runTest {
            val resultado = autenticarUsuario("admin@demo.test", "otraclave")
            (resultado is ResultadoLogin.Error) shouldBe true
        }
    }

    // ----- Nueva solicitud -----

    "un formulario vacío no es válido" {
        val errores = validarNuevaSolicitud(NuevaSolicitudUiState())
        formularioValido(errores) shouldBe false
        errores.categoria shouldBe "Selecciona una categoría"
    }

    "un formulario completo es válido" {
        formularioValido(validarNuevaSolicitud(formularioCompleto)) shouldBe true
    }

    "se rechaza una evidencia con formato no permitido" {
        val conVideo = formularioCompleto.copy(evidencia = EvidenciasFicticias.buscar("video_falla.mp4"))
        validarNuevaSolicitud(conVideo).evidencia shouldBe "Formato no permitido. Solo se aceptan PNG, JPG o PDF"
    }

    "extraerCodigoQr acepta solo códigos de SoporteTrack" {
        extraerCodigoQr("SOL-0042") shouldBe "SOL-0042"
        extraerCodigoQr("  sol-0007 ") shouldBe "SOL-0007"
        extraerCodigoQr("https://otra-pagina.cl") shouldBe null
        extraerCodigoQr(null) shouldBe null
    }

    "la solicitud nueva comienza en estado Recibida con fecha de creación" {
        val nueva = crearSolicitud(formularioCompleto, cliente, 1000L)
        nueva.estado shouldBe Estados.RECIBIDA
        nueva.fechaCreacion shouldBe 1000L
    }

    "el mensaje de WhatsApp incluye código y referencia de seguimiento" {
        val mensaje = construirMensajeWhatsApp(solicitudBase())
        mensaje.contains("SOL-0001") shouldBe true
        mensaje.contains("Seguimiento:") shouldBe true
    }

    // ----- Control de acceso -----

    "el cliente solo ve sus propias solicitudes" {
        val lista = listOf(solicitudBase(), solicitudBase().copy(id = 2, clienteCorreo = otroCliente.correo))
        solicitudesPermitidas(lista, cliente).size shouldBe 1
        solicitudesPermitidas(lista, admin).size shouldBe 2
    }

    "el cliente no puede asignar responsables" {
        val enRevision = solicitudBase(Estados.EN_REVISION).copy(prioridad = Prioridades.ALTA)
        asignarResponsable(enRevision, cliente, tecnico.nombre, tecnicos, 0L).isFailure shouldBe true
    }

    "no se puede asignar sin prioridad definida" {
        val enRevision = solicitudBase(Estados.EN_REVISION)
        asignarResponsable(enRevision, admin, tecnico.nombre, tecnicos, 0L).isFailure shouldBe true
    }

    // ----- Flujo completo -----

    "flujo completo desde el registro hasta el cierre con historial" {
        val s0 = solicitudBase()
        val r1 = tomarEnRevision(s0, admin, 1L).getOrThrow()
        r1.evento.estadoNuevo shouldBe Estados.EN_REVISION

        val r2 = definirPrioridad(r1.solicitud, admin, Prioridades.ALTA, 2L).getOrThrow()
        val r3 = asignarResponsable(r2.solicitud, coordinador, tecnico.nombre, tecnicos, 3L).getOrThrow()
        r3.solicitud.estado shouldBe Estados.ASIGNADA
        r3.evento.usuarioNombre shouldBe coordinador.nombre

        val r4 = iniciarTrabajo(r3.solicitud, tecnico, 4L).getOrThrow()
        val r5 = registrarSolucion(r4.solicitud, tecnico, "Se corrigió la configuración del formulario", 5L).getOrThrow()
        r5.solicitud.estado shouldBe Estados.RESUELTA

        // El administrador no puede cerrar sin la conformidad del cliente
        cerrarSolicitud(r5.solicitud, admin, 6L).isFailure shouldBe true

        val r6 = confirmarResolucion(r5.solicitud, cliente, 6L).getOrThrow()
        val r7 = cerrarSolicitud(r6.solicitud, admin, 7L).getOrThrow()
        r7.solicitud.estado shouldBe Estados.CERRADA
        r7.evento.fecha shouldBe 7L

        // Reapertura solicitada por el cliente
        val r8 = solicitarReapertura(r7.solicitud, cliente, "El problema volvió a ocurrir", 8L).getOrThrow()
        r8.solicitud.estado shouldBe Estados.EN_REVISION
    }

    "el técnico no puede iniciar una solicitud que no tiene asignada" {
        val asignadaAOtro = solicitudBase(Estados.ASIGNADA).copy(responsableCorreo = "tecnico2@demo.test")
        iniciarTrabajo(asignadaAOtro, tecnico, 0L).isFailure shouldBe true
    }

    // ----- Atrasos, filtros y resumen -----

    "una solicitud activa fuera de plazo está atrasada" {
        val urgente = solicitudBase().copy(prioridad = Prioridades.URGENTE, fechaCreacion = 0L)
        esAtrasada(urgente, 5L * hora) shouldBe true
        esAtrasada(urgente.copy(estado = Estados.CERRADA), 5L * hora) shouldBe false
    }

    "filtrar por estado y por responsable" {
        val lista = listOf(
            solicitudBase(),
            solicitudBase(Estados.EN_PROCESO).copy(id = 2, responsableNombre = tecnico.nombre)
        )
        filtrarSolicitudes(lista, FiltrosSolicitud(estado = Estados.EN_PROCESO), 0L).size shouldBe 1
        filtrarSolicitudes(lista, FiltrosSolicitud(responsable = tecnico.nombre), 0L).size shouldBe 1
    }

    "el resumen coincide con los registros" {
        val lista = listOf(
            solicitudBase(),
            solicitudBase().copy(id = 2),
            solicitudBase(Estados.CERRADA).copy(id = 3)
        )
        val resumen = calcularResumen(lista, 0L)
        resumen.total shouldBe 3
        resumen.porEstado.find { it.first == Estados.RECIBIDA }?.second shouldBe 2
        resumen.porEstado.find { it.first == Estados.CERRADA }?.second shouldBe 1
    }

    // ----- Acciones restantes -----

    "el administrador clasifica la solicitud y se rechaza una categoría inexistente" {
        val s = solicitudBase()
        clasificar(s, admin, Categorias.todas[0], 1L).getOrThrow().solicitud.categoria shouldBe Categorias.todas[0]
        clasificar(s, admin, "Inventada", 1L).isFailure shouldBe true
    }

    "solicitar información y la respuesta del cliente devuelven la solicitud al flujo" {
        val enRevision = solicitudBase(Estados.EN_REVISION)
        solicitarInformacion(enRevision, admin, "", 1L).isFailure shouldBe true

        val pendiente = solicitarInformacion(enRevision, admin, "Adjunta una captura del error", 1L).getOrThrow()
        pendiente.solicitud.estado shouldBe Estados.PENDIENTE_INFO

        val respuesta = responderInformacion(pendiente.solicitud, cliente, "Ya adjunté la captura", 2L).getOrThrow()
        respuesta.solicitud.estado shouldBe Estados.EN_REVISION

        val conResponsable = pendiente.solicitud.copy(responsableCorreo = tecnico.correo, responsableNombre = tecnico.nombre)
        responderInformacion(conResponsable, cliente, "Ya adjunté la captura", 2L).getOrThrow().solicitud.estado shouldBe Estados.ASIGNADA
    }

    "un comentario interno no es visible para el cliente" {
        val s = solicitudBase()
        agregarComentario(s, admin, "Revisar hosting del cliente", true, 1L).getOrThrow().evento.visibleCliente shouldBe false
        // el cliente no puede dejar comentarios internos
        agregarComentario(s, cliente, "Agrego más antecedentes", true, 1L).getOrThrow().evento.visibleCliente shouldBe true
    }

    "el técnico registra avances y adjunta evidencia válida" {
        val enProceso = solicitudBase(Estados.EN_PROCESO).copy(responsableCorreo = tecnico.correo)
        registrarAvance(enProceso, tecnico, "Se revisó el código del formulario", 1L).getOrThrow().evento.accion shouldBe "Avance registrado"

        val conArchivo = adjuntarEvidencia(enProceso, tecnico, EvidenciasFicticias.buscar("informe_incidente.pdf"), "Informe", 2L).getOrThrow()
        conArchivo.evidencia?.nombreArchivo shouldBe "informe_incidente.pdf"

        adjuntarEvidencia(enProceso, tecnico, EvidenciasFicticias.buscar("manual_completo.pdf"), "", 2L).isFailure shouldBe true
        adjuntarEvidencia(enProceso, tecnico, null, "", 2L).isFailure shouldBe true
        validarEvidencia(EvidenciasFicticias.buscar("manual_completo.pdf")) shouldBe "El archivo supera el tamaño máximo de 5 MB"
    }

    "cancelar exige motivo y registra la razón" {
        val s = solicitudBase()
        cancelarSolicitud(s, admin, "", 1L).isFailure shouldBe true
        val cancelada = cancelarSolicitud(s, admin, "El cliente desistió del cambio", 1L).getOrThrow()
        cancelada.solicitud.estado shouldBe Estados.CANCELADA
        cancelada.solicitud.motivoCancelacion shouldBe "El cliente desistió del cambio"
    }

    "los avisos llegan al cliente, al responsable y a la gestión según corresponda" {
        val asignada = solicitudBase(Estados.ASIGNADA).copy(responsableCorreo = tecnico.correo)
        val avisos = generarAvisos(asignada, "Trabajo iniciado", tecnico, true, 1L)
        avisos.map { it.destinatario } shouldBe listOf(cliente.correo, Perfiles.GESTION)

        avisosPara(avisos, admin).size shouldBe 1
        avisosPara(avisos, coordinador).size shouldBe 1
        avisosPara(avisos, tecnico).size shouldBe 0
        avisosPara(avisos, cliente).size shouldBe 1
        formatearFecha(0L) shouldBe "-"
    }
    // ----- POO: herencia y polimorfismo de los roles -----

    "cada perfil entrega su propio Rol (polimorfismo)" {
        rolDe(Perfiles.CLIENTE).puedeCrearSolicitudes() shouldBe true
        rolDe(Perfiles.TECNICO).puedeCrearSolicitudes() shouldBe false
        rolDe(Perfiles.COORDINADOR).esGestor() shouldBe true
        rolDe(Perfiles.COORDINADOR).puedeGestionarUsuarios() shouldBe false
        rolDe(Perfiles.ADMINISTRADOR).puedeGestionarUsuarios() shouldBe true
        rolDe("Desconocido").nombre shouldBe Perfiles.CLIENTE
    }

    "el administrador hereda del coordinador" {
        val rol = admin.rol()
        (rol is RolCoordinador) shouldBe true
        rol.esGestor() shouldBe true
        rol.puedeVerResumen() shouldBe true
        rol.puedeEliminarSolicitudes() shouldBe true
    }

    "solo el administrador elimina, y solo solicitudes terminadas" {
        val cerrada = solicitudBase(Estados.CERRADA)
        validarAccion(cerrada, admin, Acciones.ELIMINAR) shouldBe null
        validarAccion(cerrada, coordinador, Acciones.ELIMINAR) shouldBe "Tu perfil no puede realizar esta acción"
        (validarAccion(solicitudBase(Estados.EN_PROCESO), admin, Acciones.ELIMINAR) != null) shouldBe true
    }

    "el coordinador gestiona igual que el administrador" {
        val s = solicitudBase()
        tomarEnRevision(s, coordinador, 1L).isSuccess shouldBe true
        solicitudesPermitidas(listOf(s), coordinador).size shouldBe 1
    }

    // ----- Conversión entre Room y el microservicio -----

    "una solicitud se convierte a DTO y vuelve igual" {
        val original = solicitudBase(Estados.ASIGNADA).copy(prioridad = Prioridades.ALTA)
        original.aDto().aEntidad() shouldBe original
    }

    "las fechas de la API externa se muestran en formato chileno" {
        formatearFechaFeriado("2026-12-25") shouldBe "25/12/2026"
        formatearFechaFeriado("fecha rara") shouldBe "fecha rara"
    }

    "la foto se convierte en evidencia con tipo y tamaño en KB" {
        val foto = evidenciaDesdeFoto("foto_1.jpeg", 2048L, "file:///foto_1.jpeg")
        foto.tipo shouldBe "jpg"
        foto.tamanoKb shouldBe 2
        validarEvidencia(foto) shouldBe null
    }

    "el catálogo de respaldo tiene los servicios locales" {
        catalogoDeRespaldo().map { it.nombre } shouldBe Servicios.todos
    }
})
