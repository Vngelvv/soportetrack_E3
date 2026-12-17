package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.AvisoEntity
import cl.duoc.soportetrack.model.CambioSolicitud
import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.ErrorServidorException
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.HistorialEntity
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.SolicitudDao
import cl.duoc.soportetrack.model.SolicitudDto
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.remote.SolicitudApiService

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Se simulan (mock) el DAO de Room y la API de Retrofit: no se usa base de datos ni red reales
class SolicitudRepositoryTest : StringSpec({

    val cliente = DatosFicticios.usuarios.first { it.perfil == Perfiles.CLIENTE }

    val formulario = NuevaSolicitudUiState(
        titulo = "Error en formulario",
        descripcion = "El formulario de contacto no envía los mensajes.",
        categoria = "Incidente técnico",
        servicio = "Mantenimiento web"
    )

    // Lo que respondería ms-solicitudes al crear: id 5 y código SOL-0005
    val respuestaServidor = SolicitudDto(
        id = 5, codigo = "SOL-0005", clienteCorreo = cliente.correo, clienteNombre = cliente.nombre,
        empresa = cliente.empresa, titulo = formulario.titulo, descripcion = formulario.descripcion,
        categoria = formulario.categoria, servicio = formulario.servicio, estado = Estados.RECIBIDA,
        fechaCreacion = 100L, fechaActualizacion = 100L
    )

    fun solicitudEntidad(id: Int) = SolicitudEntity(
        id = id, codigo = "SOL-000$id", clienteCorreo = cliente.correo, clienteNombre = cliente.nombre,
        empresa = cliente.empresa, titulo = "Prueba", descripcion = "Descripción de prueba",
        categoria = "Consulta", servicio = "Hosting", estado = Estados.EN_REVISION,
        fechaCreacion = 1L, fechaActualizacion = 2L
    )

    "registrarSolicitud usa el id y código del servidor y guarda historial, evidencia y aviso" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            coEvery { fakeApi.crear(any()) } returns respuestaServidor
            val repository = SolicitudRepository(fakeDao, fakeApi)

            val conEvidencia = formulario.copy(evidencia = EvidenciasFicticias.buscar("captura_error_sitio.png"))
            val creada = repository.registrarSolicitud(conEvidencia, cliente, 100L).getOrThrow()

            creada.id shouldBe 5
            creada.codigo shouldBe "SOL-0005"
            creada.estado shouldBe Estados.RECIBIDA
            coVerify { fakeApi.crear(match { it.clienteCorreo == cliente.correo && it.estado == Estados.RECIBIDA }) }
            coVerify { fakeDao.insertarSolicitud(match { it.id == 5 }) }
            coVerify { fakeDao.insertarHistorial(match { it.solicitudId == 5 && it.estadoNuevo == Estados.RECIBIDA }) }
            coVerify { fakeDao.insertarEvidencia(match { it.nombreArchivo == "captura_error_sitio.png" }) }
            coVerify { fakeDao.insertarAviso(match { it.destinatario == Perfiles.GESTION }) }
        }
    }

    "si no hay conexión registrarSolicitud falla y no guarda nada en Room" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            coEvery { fakeApi.crear(any()) } throws IOException("Failed to connect")
            val repository = SolicitudRepository(fakeDao, fakeApi)

            val resultado = repository.registrarSolicitud(formulario, cliente, 100L)

            resultado.isFailure shouldBe true
            (resultado.exceptionOrNull() is SinConexionException) shouldBe true
            coVerify(exactly = 0) { fakeDao.insertarSolicitud(any()) }
        }
    }

    "un error HTTP del servidor entrega su mensaje" {
        runTest {
            val fakeApi = mockk<SolicitudApiService>()
            val cuerpo = """{"mensaje":"El título debe tener entre 5 y 60 caracteres"}""".toResponseBody("application/json".toMediaType())
            coEvery { fakeApi.crear(any()) } throws HttpException(Response.error<Any>(400, cuerpo))
            val repository = SolicitudRepository(mockk(relaxed = true), fakeApi)

            val error = repository.registrarSolicitud(formulario, cliente, 100L).exceptionOrNull()

            (error as ErrorServidorException).codigo shouldBe 400
            error.message shouldBe "El título debe tener entre 5 y 60 caracteres"
        }
    }

    "sincronizar copia en Room lo que entrega el microservicio" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            coEvery { fakeApi.listar() } returns listOf(respuestaServidor, respuestaServidor.copy(id = 6, codigo = "SOL-0006"))
            val repository = SolicitudRepository(fakeDao, fakeApi)

            repository.sincronizar().getOrThrow() shouldBe 2

            coVerify { fakeDao.insertarSolicitudes(match { it.size == 2 }) }
            coVerify { fakeDao.eliminarExcepto(listOf(5, 6)) }
        }
    }

    "si sincronizar falla Room conserva su copia" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            coEvery { fakeApi.listar() } throws IOException()
            val repository = SolicitudRepository(fakeDao, fakeApi)

            repository.sincronizar().isFailure shouldBe true
            coVerify(exactly = 0) { fakeDao.eliminarExcepto(any()) }
        }
    }

    "guardarCambio envía el PUT y registra historial y avisos" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            val solicitud = solicitudEntidad(3)
            coEvery { fakeApi.actualizar(3, any()) } returns respuestaServidor.copy(id = 3, codigo = "SOL-0003", estado = Estados.EN_REVISION)
            val repository = SolicitudRepository(fakeDao, fakeApi)
            val cambio = CambioSolicitud(
                solicitud = solicitud,
                evento = HistorialEntity(solicitudId = 3, estadoAnterior = Estados.RECIBIDA, estadoNuevo = Estados.EN_REVISION,
                    accion = "Solicitud tomada en revisión", perfil = Perfiles.COORDINADOR, usuarioNombre = "Ana Coordinadora", fecha = 2L),
                avisos = listOf(
                    AvisoEntity(destinatario = cliente.correo, codigoSolicitud = "SOL-0003", mensaje = "En revisión", fecha = 2L)
                )
            )

            repository.guardarCambio(cambio).isSuccess shouldBe true

            coVerify(exactly = 1) { fakeApi.actualizar(3, match { it.estado == Estados.EN_REVISION }) }
            coVerify(exactly = 1) { fakeDao.insertarSolicitud(match { it.id == 3 }) }
            coVerify(exactly = 1) { fakeDao.insertarHistorial(cambio.evento) }
            coVerify(exactly = 1) { fakeDao.insertarAviso(any()) }
            coVerify(exactly = 0) { fakeDao.insertarEvidencia(any()) }
        }
    }

    "eliminarSolicitud borra en el servidor y luego en Room" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            coEvery { fakeApi.eliminar(4) } returns Response.success(Unit)
            val repository = SolicitudRepository(fakeDao, fakeApi)

            repository.eliminarSolicitud(4).isSuccess shouldBe true
            coVerify { fakeDao.eliminarSolicitud(4) }
        }
    }

    "si el servidor rechaza la eliminación no se borra la copia local" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            val fakeApi = mockk<SolicitudApiService>()
            val cuerpo = """{"mensaje":"Solo se eliminan solicitudes cerradas o canceladas"}""".toResponseBody("application/json".toMediaType())
            coEvery { fakeApi.eliminar(4) } returns Response.error(409, cuerpo)
            val repository = SolicitudRepository(fakeDao, fakeApi)

            val resultado = repository.eliminarSolicitud(4)

            resultado.exceptionOrNull()?.message shouldBe "Solo se eliminan solicitudes cerradas o canceladas"
            coVerify(exactly = 0) { fakeDao.eliminarSolicitud(any()) }
        }
    }

    "las consultas entregan los datos del DAO" {
        runTest {
            val fakeDao = mockk<SolicitudDao>(relaxed = true)
            every { fakeDao.obtenerSolicitudes() } returns flowOf(emptyList())
            every { fakeDao.obtenerHistorial() } returns flowOf(emptyList())
            every { fakeDao.obtenerEvidencias() } returns flowOf(emptyList())
            every { fakeDao.obtenerAvisos() } returns flowOf(emptyList())
            val repository = SolicitudRepository(fakeDao, mockk())

            repository.obtenerSolicitudes().first().size shouldBe 0
            repository.obtenerHistorial().first().size shouldBe 0
            repository.obtenerEvidencias().first().size shouldBe 0
            repository.obtenerAvisos().first().size shouldBe 0
        }
    }
})
