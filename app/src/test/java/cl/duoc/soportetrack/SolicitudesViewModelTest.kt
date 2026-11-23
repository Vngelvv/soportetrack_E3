package cl.duoc.soportetrack

import cl.duoc.soportetrack.model.Acciones
import cl.duoc.soportetrack.model.AvisoEntity
import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.HistorialEntity
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.Prioridades
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.repository.SolicitudRepository
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SolicitudesViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()

    val cliente1 = DatosFicticios.usuarios.first { it.correo == "cliente1@demo.test" }
    val cliente2 = DatosFicticios.usuarios.first { it.correo == "cliente2@demo.test" }
    val admin = DatosFicticios.usuarios.first { it.perfil == Perfiles.ADMINISTRADOR }
    val tecnico = DatosFicticios.usuarios.first { it.correo == "tecnico1@demo.test" }
    val ahora = System.currentTimeMillis()

    beforeSpec {
        Dispatchers.setMain(dispatcher)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    fun solicitud(id: Int, cliente: Usuario, estado: String, responsable: Usuario? = null, prioridad: String = "") =
        SolicitudEntity(
            id = id,
            codigo = "SOL-000$id",
            clienteCorreo = cliente.correo,
            clienteNombre = cliente.nombre,
            empresa = cliente.empresa,
            titulo = "Solicitud de prueba $id",
            descripcion = "Descripción ficticia de la solicitud $id",
            categoria = "Consulta",
            prioridad = prioridad,
            servicio = "Sitio web corporativo",
            estado = estado,
            responsableCorreo = responsable?.correo ?: "",
            responsableNombre = responsable?.nombre ?: "",
            fechaCreacion = ahora,
            fechaActualizacion = ahora
        )

    // Datos simulados: 1 y 3 son de cliente1; 2 y 3 están asignadas a tecnico1
    val fakeSolicitudes = listOf(
        solicitud(1, cliente1, Estados.RECIBIDA),
        solicitud(2, cliente2, Estados.EN_PROCESO, tecnico, Prioridades.ALTA),
        solicitud(3, cliente1, Estados.RESUELTA, tecnico, Prioridades.BAJA)
    )

    val fakeHistorial = listOf(
        HistorialEntity(solicitudId = 1, estadoAnterior = "", estadoNuevo = Estados.RECIBIDA, accion = "Solicitud registrada",
            perfil = Perfiles.CLIENTE, usuarioNombre = cliente1.nombre, fecha = ahora),
        HistorialEntity(solicitudId = 1, estadoAnterior = Estados.RECIBIDA, estadoNuevo = Estados.RECIBIDA, accion = "Comentario interno",
            perfil = Perfiles.ADMINISTRADOR, usuarioNombre = admin.nombre, fecha = ahora, visibleCliente = false)
    )

    val fakeAvisos = listOf(
        AvisoEntity(destinatario = Perfiles.ADMINISTRADOR, codigoSolicitud = "SOL-0001", mensaje = "Nueva solicitud recibida", fecha = ahora),
        AvisoEntity(destinatario = cliente1.correo, codigoSolicitud = "SOL-0003", mensaje = "Solicitud resuelta", fecha = ahora)
    )

    fun crearRepositorioFalso(): SolicitudRepository {
        val fakeRepository = mockk<SolicitudRepository>(relaxed = true)
        every { fakeRepository.obtenerSolicitudes() } returns flowOf(fakeSolicitudes)
        every { fakeRepository.obtenerHistorial() } returns flowOf(fakeHistorial)
        every { fakeRepository.obtenerEvidencias() } returns flowOf(emptyList())
        every { fakeRepository.obtenerAvisos() } returns flowOf(fakeAvisos)
        return fakeRepository
    }

    // ----- Carga inicial y visibilidad por perfil -----

    "al iniciar carga los datos de prueba y observa el repositorio" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()

            coVerify { fakeRepository.cargarDatosDePrueba(any()) }
            viewModel.estado.value.todas.size shouldBe 3
        }
    }

    "el cliente solo ve sus propias solicitudes" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.establecerUsuario(cliente1)

            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(1, 3)
        }
    }

    "el técnico solo ve las solicitudes asignadas a él" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.establecerUsuario(tecnico)

            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(2, 3)
        }
    }

    // ----- Búsqueda y filtros -----

    "el administrador ve todas y puede buscar y filtrar" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()
            viewModel.establecerUsuario(admin)

            viewModel.estado.value.visibles.size shouldBe 3

            viewModel.onFiltroEstadoChange(Estados.EN_PROCESO)
            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(2)

            viewModel.onLimpiarFiltros()
            viewModel.onFiltroPrioridadChange(Prioridades.BAJA)
            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(3)

            viewModel.onLimpiarFiltros()
            viewModel.onFiltroClienteChange(cliente2.nombre)
            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(2)

            viewModel.onLimpiarFiltros()
            viewModel.onFiltroResponsableChange(tecnico.nombre)
            viewModel.estado.value.visibles.size shouldBe 2

            viewModel.onLimpiarFiltros()
            viewModel.onTextoBusquedaChange("SOL-0003")
            viewModel.estado.value.visibles.map { it.id } shouldBe listOf(3)

            viewModel.onLimpiarFiltros()
            viewModel.onSoloAtrasadasChange()
            viewModel.estado.value.visibles.size shouldBe 0
        }
    }

    "mostrar filtros y abrir paneles alternan su valor" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.onMostrarFiltros()
            viewModel.estado.value.mostrarFiltros shouldBe true
            viewModel.onAbrirPanel(Acciones.ASIGNAR)
            viewModel.estado.value.panelAbierto shouldBe Acciones.ASIGNAR
            viewModel.onAbrirPanel(Acciones.ASIGNAR)
            viewModel.estado.value.panelAbierto shouldBe ""
        }
    }

    // ----- Resumen, avisos e historial -----

    "el resumen coincide con los registros" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()
            viewModel.establecerUsuario(admin)

            val resumen = viewModel.estado.value.resumen
            resumen.total shouldBe 3
            resumen.porEstado.find { it.first == Estados.RECIBIDA }?.second shouldBe 1
            resumen.porResponsable.find { it.first == tecnico.nombre }?.second shouldBe 2
        }
    }

    "cada usuario ve solo sus avisos" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.establecerUsuario(admin)
            viewModel.estado.value.avisosUsuario.size shouldBe 1

            viewModel.establecerUsuario(cliente2)
            viewModel.estado.value.avisosUsuario.size shouldBe 0
        }
    }

    "el cliente no ve los comentarios internos del historial" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.establecerUsuario(cliente1)
            viewModel.seleccionar(1)
            viewModel.estado.value.historialSeleccionada.size shouldBe 1

            viewModel.establecerUsuario(admin)
            viewModel.seleccionar(1)
            viewModel.estado.value.historialSeleccionada.size shouldBe 2
        }
    }

    // ----- Acciones por perfil -----

    "las acciones disponibles dependen del perfil" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()

            viewModel.establecerUsuario(admin)
            viewModel.seleccionar(1)
            viewModel.estado.value.acciones.contains(Acciones.TOMAR_REVISION) shouldBe true

            viewModel.establecerUsuario(cliente1)
            viewModel.seleccionar(1)
            viewModel.estado.value.acciones.contains(Acciones.TOMAR_REVISION) shouldBe false
        }
    }

    "el administrador toma en revisión y el cambio se guarda con su usuario" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()
            viewModel.establecerUsuario(admin)
            viewModel.seleccionar(1)

            viewModel.onTomarEnRevision()
            advanceUntilIdle()

            coVerify {
                fakeRepository.guardarCambio(match {
                    it.solicitud.estado == Estados.EN_REVISION && it.evento.usuarioNombre == admin.nombre
                })
            }
            viewModel.estado.value.mensaje shouldBe "Solicitud tomada en revisión"
        }
    }

    "una acción no permitida muestra el error y no guarda nada" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()
            viewModel.establecerUsuario(cliente1)
            viewModel.seleccionar(1)

            viewModel.onAsignar(tecnico.nombre)
            advanceUntilIdle()

            viewModel.estado.value.mensaje shouldBe "Tu perfil no puede realizar esta acción"
            coVerify(exactly = 0) { fakeRepository.guardarCambio(any()) }
        }
    }

    "un comentario vacío no se guarda" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()
            viewModel.establecerUsuario(admin)
            viewModel.seleccionar(1)

            viewModel.onComentar(false)
            advanceUntilIdle()

            viewModel.estado.value.mensaje shouldBe "Escribe un comentario"
            coVerify(exactly = 0) { fakeRepository.guardarCambio(any()) }
        }
    }

    "el técnico registra la solución y la solicitud queda Resuelta" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()
            viewModel.establecerUsuario(tecnico)
            viewModel.seleccionar(2)

            viewModel.onComentarioChange("Se corrigió la configuración del servidor")
            viewModel.onRegistrarSolucion()
            advanceUntilIdle()

            coVerify { fakeRepository.guardarCambio(match { it.solicitud.estado == Estados.RESUELTA }) }
            viewModel.estado.value.comentario shouldBe ""
        }
    }

    "el cliente confirma la resolución" {
        runTest(dispatcher) {
            val fakeRepository = crearRepositorioFalso()
            val viewModel = SolicitudesViewModel(fakeRepository)
            advanceUntilIdle()
            viewModel.establecerUsuario(cliente1)
            viewModel.seleccionar(3)

            viewModel.onConfirmarResolucion()
            advanceUntilIdle()

            coVerify { fakeRepository.guardarCambio(match { it.solicitud.confirmacionCierre }) }
        }
    }

    "cerrarSesion deja el listado vacío" {
        runTest(dispatcher) {
            val viewModel = SolicitudesViewModel(crearRepositorioFalso())
            advanceUntilIdle()
            viewModel.establecerUsuario(admin)

            viewModel.cerrarSesion()

            viewModel.estado.value.usuario shouldBe null
            viewModel.estado.value.visibles.size shouldBe 0
        }
    }
})
