package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.ErrorServidorException
import cl.duoc.soportetrack.model.Feriado
import cl.duoc.soportetrack.model.LoginRequest
import cl.duoc.soportetrack.model.MensajeRespuesta
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.ServicioCatalogo
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.remote.CatalogoApiService
import cl.duoc.soportetrack.remote.FeriadosApiService
import cl.duoc.soportetrack.remote.UsuarioApiService

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class UsuarioRepositoryTest : StringSpec({

    val admin = DatosFicticios.usuarios.first { it.perfil == Perfiles.ADMINISTRADOR }

    fun errorHttp(codigo: Int, json: String) =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    "login envía correo sin espacios y devuelve el usuario" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.login(LoginRequest("admin@demo.test", "demo123")) } returns admin
            val repository = UsuarioRepository(api)

            repository.login(" admin@demo.test ", "demo123").getOrThrow() shouldBe admin
        }
    }

    "un 401 se convierte en ErrorServidorException con el mensaje del servidor" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.login(any()) } throws errorHttp(401, """{"mensaje":"La cuenta está desactivada"}""")
            val error = UsuarioRepository(api).login("admin@demo.test", "demo123").exceptionOrNull()

            (error as ErrorServidorException).codigo shouldBe 401
            error.message shouldBe "La cuenta está desactivada"
        }
    }

    "sin cuerpo JSON se usa un mensaje por defecto según el código" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.crear(any()) } throws errorHttp(409, "texto que no es json")
            UsuarioRepository(api).registrar(admin).exceptionOrNull()?.message shouldBe "La operación no es válida"
        }
    }

    "sin conexión se informa SinConexionException" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.listar(any()) } throws IOException()
            (UsuarioRepository(api).listar().exceptionOrNull() is SinConexionException) shouldBe true
        }
    }

    "tecnicos filtra por perfil en el servidor" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.listar(Perfiles.TECNICO) } returns DatosFicticios.tecnicos()
            UsuarioRepository(api).tecnicos().getOrThrow().size shouldBe 2
            coVerify { api.listar(Perfiles.TECNICO) }
        }
    }

    "recuperación: solicitar código y restablecer" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.recuperar(any()) } returns MensajeRespuesta("Código enviado (simulado)", "123456")
            coEvery { api.restablecer(any()) } returns MensajeRespuesta("Contraseña actualizada")
            val repository = UsuarioRepository(api)

            repository.solicitarCodigo("admin@demo.test").getOrThrow().codigo shouldBe "123456"
            repository.restablecerClave("admin@demo.test", " 123456 ", "nueva123").isSuccess shouldBe true
            coVerify { api.restablecer(match { it.codigo == "123456" && it.nuevaClave == "nueva123" }) }
        }
    }

    "actualizar y eliminar llaman al endpoint con el id" {
        runTest {
            val api = mockk<UsuarioApiService>()
            coEvery { api.actualizar(4, any()) } returns admin
            coEvery { api.eliminar(4) } returns Response.success(Unit)
            val repository = UsuarioRepository(api)

            repository.actualizar(admin).isSuccess shouldBe true
            repository.eliminar(4).isSuccess shouldBe true
        }
    }

    "el catálogo entrega solo servicios activos" {
        runTest {
            val api = mockk<CatalogoApiService>()
            coEvery { api.listar() } returns listOf(
                ServicioCatalogo(1, "Hosting", "Infraestructura", "Alojamiento", true),
                ServicioCatalogo(2, "Antiguo", "Web", "Ya no se ofrece", false)
            )
            CatalogoRepository(api).obtenerServicios().getOrThrow().map { it.nombre } shouldBe listOf("Hosting")
        }
    }

    "la API externa de feriados se consulta para Chile" {
        runTest {
            val api = mockk<FeriadosApiService>()
            coEvery { api.proximosFeriados("CL") } returns listOf(Feriado("2026-12-25", "Navidad", "Christmas Day"))
            FeriadoRepository(api).proximosFeriados().getOrThrow().first().localName shouldBe "Navidad"
        }
    }
})
