package cl.duoc.soportetrack

import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.repository.SolicitudRepository
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel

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

    fun completarFormulario(viewModel: NuevaSolicitudViewModel) {
        viewModel.onTituloChange("Error en formulario")
        viewModel.onDescripcionChange("El formulario de contacto no envía los mensajes.")
        viewModel.onCategoriaChange("Incidente técnico")
        viewModel.onServicioChange("Sitio web corporativo")
        viewModel.onSitioWebChange("https://panaderia.demo.test")
    }

    "un formulario vacío no es válido y muestra los errores" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))

        viewModel.validarFormulario() shouldBe false
        viewModel.estado.value.errores.titulo shouldBe "El título es obligatorio"
        viewModel.estado.value.errores.categoria shouldBe "Selecciona una categoría"
    }

    "un formulario completo es válido" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))
        completarFormulario(viewModel)

        viewModel.validarFormulario() shouldBe true
    }

    "una evidencia no permitida muestra error y al quitarla se limpia" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))

        viewModel.onEvidenciaChange("video_falla.mp4")
        viewModel.estado.value.errores.evidencia shouldBe "Formato no permitido. Solo se aceptan PNG, JPG o PDF"

        viewModel.onQuitarEvidencia()
        viewModel.estado.value.evidencia shouldBe null
        viewModel.estado.value.errores.evidencia shouldBe null
    }

    "una evidencia válida queda adjunta sin error" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))

        viewModel.onEvidenciaChange("captura_error_sitio.png")

        viewModel.estado.value.evidencia?.nombre shouldBe "captura_error_sitio.png"
        viewModel.estado.value.errores.evidencia shouldBe null
    }

    "salir sin guardar borrador descarta lo escrito" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))
        completarFormulario(viewModel)

        viewModel.salirDelFormulario()

        viewModel.estado.value.titulo shouldBe ""
    }

    "con el borrador guardado se conserva lo escrito al salir" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))
        completarFormulario(viewModel)

        viewModel.guardarBorrador()
        viewModel.salirDelFormulario()

        viewModel.estado.value.titulo shouldBe "Error en formulario"
        viewModel.estado.value.borradorGuardado shouldBe true
    }

    "enviar guarda en el repositorio y deja lista la solicitud creada" {
        runTest(dispatcher) {
            val creada = SolicitudEntity(
                id = 7,
                codigo = "SOL-0007",
                clienteCorreo = cliente.correo,
                clienteNombre = cliente.nombre,
                empresa = cliente.empresa,
                titulo = "Error en formulario",
                descripcion = "El formulario de contacto no envía los mensajes.",
                categoria = "Incidente técnico",
                servicio = "Sitio web corporativo",
                fechaCreacion = 1L,
                fechaActualizacion = 1L
            )
            val fakeRepository = mockk<SolicitudRepository>()
            coEvery { fakeRepository.registrarSolicitud(any(), any(), any()) } returns creada

            val viewModel = NuevaSolicitudViewModel(fakeRepository)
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

    "sin solicitud creada el mensaje de WhatsApp está vacío y limpiar reinicia el estado" {
        val viewModel = NuevaSolicitudViewModel(mockk(relaxed = true))
        completarFormulario(viewModel)

        viewModel.mensajeWhatsApp() shouldBe ""
        viewModel.limpiar()
        viewModel.estado.value.descripcion shouldBe ""
    }
})
