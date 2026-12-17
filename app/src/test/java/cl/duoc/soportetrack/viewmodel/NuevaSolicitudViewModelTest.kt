package cl.duoc.soportetrack.viewmodel

import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.EvidenciaFicticia
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.ServicioCatalogo
import cl.duoc.soportetrack.model.Servicios
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.repository.CatalogoRepository
import cl.duoc.soportetrack.repository.SolicitudRepository

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class NuevaSolicitudViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    val cliente = DatosFicticios.usuarios.first { it.perfil == Perfiles.CLIENTE }

    beforeSpec {
        Dispatchers.setMain(dispatcher)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    fun crearViewModel(
        repository: SolicitudRepository = mockk(relaxed = true),
        catalogo: CatalogoRepository = mockk(relaxed = true)
    ) = NuevaSolicitudViewModel(repository, catalogo)

    fun completarFormulario(viewModel: NuevaSolicitudViewModel) {
        viewModel.onTituloChange("Error en formulario")
        viewModel.onDescripcionChange("El formulario de contacto no envía los mensajes.")
        viewModel.onCategoriaChange("Incidente técnico")
        viewModel.onServicioChange("Mantenimiento web")
        viewModel.onSitioWebChange("https://panaderia.demo.test")
    }

    val creada = SolicitudEntity(
        id = 7,
        codigo = "SOL-0007",
        clienteCorreo = cliente.correo,
        clienteNombre = cliente.nombre,
        empresa = cliente.empresa,
        titulo = "Error en formulario",
        descripcion = "El formulario de contacto no envía los mensajes.",
        categoria = "Incidente técnico",
        servicio = "Mantenimiento web",
        fechaCreacion = 1L,
        fechaActualizacion = 1L
    )

    "un formulario vacío no es válido y muestra los errores" {
        val viewModel = crearViewModel()

        viewModel.validarFormulario() shouldBe false
        viewModel.estado.value.errores.titulo shouldBe "El título es obligatorio"
        viewModel.estado.value.errores.categoria shouldBe "Selecciona una categoría"
    }

    "un formulario completo es válido" {
        val viewModel = crearViewModel()
        completarFormulario(viewModel)

        viewModel.validarFormulario() shouldBe true
    }

    "al iniciar se muestra el catálogo local de respaldo" {
        crearViewModel().estado.value.servicios.map { it.nombre } shouldBe Servicios.todos
    }

    "cargarCatalogo usa los servicios del microservicio" {
        runTest(dispatcher) {
            val catalogo = mockk<CatalogoRepository>()
            coEvery { catalogo.obtenerServicios() } returns Result.success(
                listOf(ServicioCatalogo(1, "Hosting", "Infraestructura", "Alojamiento y gestión de sitios"))
            )
            val viewModel = crearViewModel(catalogo = catalogo)

            viewModel.cargarCatalogo()
            advanceUntilIdle()

            viewModel.estado.value.servicios.size shouldBe 1
            viewModel.estado.value.catalogoDesdeServidor shouldBe true
        }
    }

    "si el catálogo no responde se mantiene la lista local" {
        runTest(dispatcher) {
            val catalogo = mockk<CatalogoRepository>()
            coEvery { catalogo.obtenerServicios() } returns Result.failure(SinConexionException())
            val viewModel = crearViewModel(catalogo = catalogo)

            viewModel.cargarCatalogo()
            advanceUntilIdle()

            viewModel.estado.value.catalogoDesdeServidor shouldBe false
            viewModel.estado.value.servicios.size shouldBe Servicios.todos.size
        }
    }

    "una evidencia no permitida muestra error y al quitarla se limpia" {
        val viewModel = crearViewModel()

        viewModel.onEvidenciaChange("video_falla.mp4")
        viewModel.estado.value.errores.evidencia shouldBe "Formato no permitido. Solo se aceptan PNG, JPG o PDF"

        viewModel.onQuitarEvidencia()
        viewModel.estado.value.evidencia shouldBe null
        viewModel.estado.value.errores.evidencia shouldBe null
    }

    "una foto de la cámara queda adjunta y una demasiado grande se rechaza" {
        val viewModel = crearViewModel()

        viewModel.onFotoSeleccionada(EvidenciaFicticia("foto_1.jpg", "jpg", 300, "file:///foto_1.jpg"))
        viewModel.estado.value.evidencia?.uri shouldBe "file:///foto_1.jpg"
        viewModel.estado.value.errores.evidencia shouldBe null

        viewModel.onFotoSeleccionada(EvidenciaFicticia("foto_2.jpg", "jpg", 9000, "file:///foto_2.jpg"))
        viewModel.estado.value.errores.evidencia shouldBe "El archivo supera el tamaño máximo de 5 MB"
    }

    "un permiso de cámara denegado se muestra como error" {
        val viewModel = crearViewModel()
        viewModel.onErrorRecurso("Permiso de cámara denegado")
        viewModel.estado.value.errores.evidencia shouldBe "Permiso de cámara denegado"
    }

    "salir sin guardar borrador descarta lo escrito" {
        val viewModel = crearViewModel()
        completarFormulario(viewModel)

        viewModel.salirDelFormulario()

        viewModel.estado.value.titulo shouldBe ""
    }

    "con el borrador guardado se conserva lo escrito al salir" {
        val viewModel = crearViewModel()
        completarFormulario(viewModel)

        viewModel.guardarBorrador()
        viewModel.salirDelFormulario()

        viewModel.estado.value.titulo shouldBe "Error en formulario"
        viewModel.estado.value.borradorGuardado shouldBe true
    }

    "enviar guarda en el repositorio y deja lista la solicitud creada" {
        runTest(dispatcher) {
            val fakeRepository = mockk<SolicitudRepository>()
            coEvery { fakeRepository.registrarSolicitud(any(), any(), any()) } returns Result.success(creada)

            val viewModel = crearViewModel(repository = fakeRepository)
            completarFormulario(viewModel)

            var listo = false
            viewModel.enviar(cliente) { listo = true }
            advanceUntilIdle()

            listo shouldBe true
            viewModel.estado.value.solicitudCreada shouldBe creada
            viewModel.estado.value.solicitudCreada?.estado shouldBe Estados.RECIBIDA
            viewModel.mensajeWhatsApp().contains("SOL-0007") shouldBe true
            coVerify(exactly = 1) { fakeRepository.registrarSolicitud(any(), cliente, any()) }
        }
    }

    "si el microservicio no responde se mantiene el formulario y se muestra el error" {
        runTest(dispatcher) {
            val fakeRepository = mockk<SolicitudRepository>()
            coEvery { fakeRepository.registrarSolicitud(any(), any(), any()) } returns Result.failure(SinConexionException())

            val viewModel = crearViewModel(repository = fakeRepository)
            completarFormulario(viewModel)

            var listo = false
            viewModel.enviar(cliente) { listo = true }
            advanceUntilIdle()

            listo shouldBe false
            viewModel.estado.value.enviando shouldBe false
            viewModel.estado.value.titulo shouldBe "Error en formulario"
            viewModel.estado.value.mensajeError shouldBe "No se pudo registrar: ${SinConexionException().message}"
        }
    }

    "sin solicitud creada el mensaje de WhatsApp está vacío y limpiar reinicia el estado" {
        val viewModel = crearViewModel()
        completarFormulario(viewModel)

        viewModel.mensajeWhatsApp() shouldBe ""
        viewModel.limpiar()
        viewModel.estado.value.descripcion shouldBe ""
    }
})
