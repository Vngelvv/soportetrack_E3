package cl.duoc.soportetrack

import cl.duoc.soportetrack.model.CambioSolicitud
import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.HistorialEntity
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.SolicitudDao
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.model.AvisoEntity
import cl.duoc.soportetrack.repository.SolicitudRepository

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class SolicitudRepositoryTest : StringSpec({

    val cliente = DatosFicticios.usuarios.first { it.perfil == Perfiles.CLIENTE }

    val formulario = NuevaSolicitudUiState(
        titulo = "Error en formulario",
        descripcion = "El formulario de contacto no envía los mensajes.",
        categoria = "Incidente técnico",
        servicio = "Sitio web corporativo"
    )

    "registrarSolicitud genera el código y guarda historial, evidencia y aviso" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            coEvery { fakeDao.obtenerUltimoId() } returns 4
            coEvery { fakeDao.insertarSolicitud(any()) } returns 5L
            val repository = SolicitudRepository(fakeDao)

            val conEvidencia = formulario.copy(evidencia = EvidenciasFicticias.buscar("captura_error_sitio.png"))
            val creada = repository.registrarSolicitud(conEvidencia, cliente, 100L)

            creada.id shouldBe 5
            creada.codigo shouldBe "SOL-0005"
            creada.estado shouldBe Estados.RECIBIDA
            creada.fechaCreacion shouldBe 100L
            coVerify { fakeDao.insertarHistorial(match { it.solicitudId == 5 && it.estadoNuevo == Estados.RECIBIDA }) }
            coVerify { fakeDao.insertarEvidencia(match { it.nombreArchivo == "captura_error_sitio.png" }) }
            coVerify { fakeDao.insertarAviso(match { it.destinatario == Perfiles.ADMINISTRADOR }) }
        }
    }

    "sin evidencia no se guarda ningún archivo" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            coEvery { fakeDao.obtenerUltimoId() } returns null
            coEvery { fakeDao.insertarSolicitud(any()) } returns 1L
            val repository = SolicitudRepository(fakeDao)

            val creada = repository.registrarSolicitud(formulario, cliente, 100L)

            creada.codigo shouldBe "SOL-0001"
            coVerify(exactly = 0) { fakeDao.insertarEvidencia(any()) }
        }
    }

    "guardarCambio actualiza la solicitud y registra historial y avisos" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val repository = SolicitudRepository(fakeDao)
            val solicitud = SolicitudEntity(
                id = 3, codigo = "SOL-0003", clienteCorreo = cliente.correo, clienteNombre = cliente.nombre,
                empresa = cliente.empresa, titulo = "Prueba", descripcion = "Descripción de prueba",
                categoria = "Consulta", servicio = "Hosting y dominio", estado = Estados.EN_REVISION,
                fechaCreacion = 1L, fechaActualizacion = 2L
            )
            val cambio = CambioSolicitud(
                solicitud = solicitud,
                evento = HistorialEntity(solicitudId = 3, estadoAnterior = Estados.RECIBIDA, estadoNuevo = Estados.EN_REVISION,
                    accion = "Solicitud tomada en revisión", perfil = Perfiles.ADMINISTRADOR, usuarioNombre = "Ana Coordinadora", fecha = 2L),
                avisos = listOf(
                    AvisoEntity(destinatario = cliente.correo, codigoSolicitud = "SOL-0003", mensaje = "En revisión", fecha = 2L)
                )
            )

            repository.guardarCambio(cambio)

            coVerify(exactly = 1) { fakeDao.actualizarSolicitud(solicitud) }
            coVerify(exactly = 1) { fakeDao.insertarHistorial(cambio.evento) }
            coVerify(exactly = 1) { fakeDao.insertarAviso(any()) }
            coVerify(exactly = 0) { fakeDao.insertarEvidencia(any()) }
        }
    }

    "cargarDatosDePrueba inserta 3 solicitudes cuando la base está vacía" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            coEvery { fakeDao.contarSolicitudes() } returns 0
            coEvery { fakeDao.insertarSolicitud(any()) } returnsMany listOf(1L, 2L, 3L)
            val repository = SolicitudRepository(fakeDao)

            repository.cargarDatosDePrueba(1000L)

            coVerify(exactly = 3) { fakeDao.insertarSolicitud(any()) }
            coVerify(exactly = 3) { fakeDao.insertarHistorial(any()) }
        }
    }

    "cargarDatosDePrueba no inserta nada si ya hay registros" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            coEvery { fakeDao.contarSolicitudes() } returns 2
            val repository = SolicitudRepository(fakeDao)

            repository.cargarDatosDePrueba(1000L)

            coVerify(exactly = 0) { fakeDao.insertarSolicitud(any()) }
        }
    }

    "las consultas entregan los datos del DAO" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            every { fakeDao.obtenerSolicitudes() } returns flowOf(emptyList())
            every { fakeDao.obtenerHistorial() } returns flowOf(emptyList())
            every { fakeDao.obtenerEvidencias() } returns flowOf(emptyList())
            every { fakeDao.obtenerAvisos() } returns flowOf(emptyList())
            val repository = SolicitudRepository(fakeDao)

            repository.obtenerSolicitudes().first().size shouldBe 0
            repository.obtenerHistorial().first().size shouldBe 0
            repository.obtenerEvidencias().first().size shouldBe 0
            repository.obtenerAvisos().first().size shouldBe 0
        }
    }
})
