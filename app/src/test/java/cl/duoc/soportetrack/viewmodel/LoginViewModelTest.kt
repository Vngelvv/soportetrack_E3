package cl.duoc.soportetrack.viewmodel

import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.ErrorServidorException
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.repository.UsuarioRepository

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
class LoginViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    val coordinador = DatosFicticios.usuarios.first { it.perfil == Perfiles.COORDINADOR }

    beforeSpec {
        Dispatchers.setMain(dispatcher)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    "validarFormulario marca errores cuando los campos están vacíos" {
        val viewModel = LoginViewModel(mockk(relaxed = true))

        viewModel.validarFormulario() shouldBe false
        viewModel.estado.value.errores.correo shouldBe "Ingresa tu correo"
        viewModel.estado.value.errores.clave shouldBe "Ingresa tu contraseña"
    }

    "al escribir de nuevo se limpia el error del campo" {
        val viewModel = LoginViewModel(mockk(relaxed = true))
        viewModel.validarFormulario()

        viewModel.onCorreoChange("admin@demo.test")
        viewModel.onClaveChange("demo123")

        viewModel.estado.value.errores.correo shouldBe null
        viewModel.estado.value.errores.clave shouldBe null
        viewModel.validarFormulario() shouldBe true
    }

    "mostrar contraseña alterna su valor" {
        val viewModel = LoginViewModel(mockk(relaxed = true))
        viewModel.onMostrarClave()
        viewModel.estado.value.mostrarClave shouldBe true
    }

    "iniciarSesion entrega el usuario que responde el microservicio" {
        runTest(dispatcher) {
            // Se "mockea" el repositorio: no se llama al servidor real
            val fakeRepository = mockk<UsuarioRepository>()
            coEvery { fakeRepository.login("coordinador@demo.test", "demo123") } returns Result.success(coordinador)

            val viewModel = LoginViewModel(fakeRepository)
            viewModel.onCorreoChange("coordinador@demo.test")
            viewModel.onClaveChange("demo123")

            var usuario: Usuario? = null
            viewModel.iniciarSesion { usuario = it }
            advanceUntilIdle()

            usuario?.perfil shouldBe Perfiles.COORDINADOR
            viewModel.estado.value.autenticando shouldBe false
            coVerify(exactly = 1) { fakeRepository.login(any(), any()) }
        }
    }

    "si el servidor responde 401 se muestra su mensaje" {
        runTest(dispatcher) {
            val fakeRepository = mockk<UsuarioRepository>()
            coEvery { fakeRepository.login(any(), any()) } returns
                    Result.failure(ErrorServidorException(401, "Correo o contraseña incorrectos"))

            val viewModel = LoginViewModel(fakeRepository)
            viewModel.onCorreoChange("admin@demo.test")
            viewModel.onClaveChange("otraclave")

            var usuario: Usuario? = null
            viewModel.iniciarSesion { usuario = it }
            advanceUntilIdle()

            usuario shouldBe null
            viewModel.estado.value.mensajeError shouldBe "Correo o contraseña incorrectos"
            viewModel.estado.value.autenticando shouldBe false
        }
    }

    "sin conexión se usa la cuenta local de respaldo" {
        runTest(dispatcher) {
            val fakeRepository = mockk<UsuarioRepository>()
            coEvery { fakeRepository.login(any(), any()) } returns Result.failure(SinConexionException())

            val viewModel = LoginViewModel(fakeRepository)
            viewModel.onCorreoChange("admin@demo.test")
            viewModel.onClaveChange("demo123")

            var usuario: Usuario? = null
            viewModel.iniciarSesion { usuario = it }
            advanceUntilIdle()

            usuario?.perfil shouldBe Perfiles.ADMINISTRADOR
        }
    }

    "sin conexión y con clave incorrecta se informa la falta de conexión" {
        runTest(dispatcher) {
            val fakeRepository = mockk<UsuarioRepository>()
            coEvery { fakeRepository.login(any(), any()) } returns Result.failure(SinConexionException())

            val viewModel = LoginViewModel(fakeRepository)
            viewModel.onCorreoChange("admin@demo.test")
            viewModel.onClaveChange("otraclave")

            viewModel.iniciarSesion { }
            advanceUntilIdle()

            viewModel.estado.value.mensajeError shouldBe SinConexionException().message
        }
    }

    "cerrarSesion deja el formulario vacío" {
        val viewModel = LoginViewModel(mockk(relaxed = true))
        viewModel.onCorreoChange("cliente1@demo.test")

        viewModel.cerrarSesion()

        viewModel.estado.value.correo shouldBe ""
    }
})
