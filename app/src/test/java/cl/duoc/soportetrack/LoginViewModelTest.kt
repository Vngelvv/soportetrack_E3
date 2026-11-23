package cl.duoc.soportetrack

import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.viewmodel.LoginViewModel

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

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

    beforeSpec {
        Dispatchers.setMain(dispatcher)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    "validarFormulario marca errores cuando los campos están vacíos" {
        val viewModel = LoginViewModel()

        viewModel.validarFormulario() shouldBe false
        viewModel.estado.value.errores.correo shouldBe "Ingresa tu correo"
        viewModel.estado.value.errores.clave shouldBe "Ingresa tu contraseña"
    }

    "al escribir de nuevo se limpia el error del campo" {
        val viewModel = LoginViewModel()
        viewModel.validarFormulario()

        viewModel.onCorreoChange("admin@demo.test")
        viewModel.onClaveChange("demo123")

        viewModel.estado.value.errores.correo shouldBe null
        viewModel.estado.value.errores.clave shouldBe null
        viewModel.validarFormulario() shouldBe true
    }

    "iniciarSesion con una cuenta ficticia válida entrega el usuario" {
        runTest(dispatcher) {
            val viewModel = LoginViewModel()
            viewModel.onCorreoChange("admin@demo.test")
            viewModel.onClaveChange("demo123")

            var usuario: Usuario? = null
            viewModel.iniciarSesion { usuario = it }
            advanceUntilIdle()

            usuario?.perfil shouldBe Perfiles.ADMINISTRADOR
            viewModel.estado.value.autenticando shouldBe false
        }
    }

    "iniciarSesion con contraseña incorrecta muestra un mensaje de error" {
        runTest(dispatcher) {
            val viewModel = LoginViewModel()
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

    "cerrarSesion deja el formulario vacío" {
        val viewModel = LoginViewModel()
        viewModel.onCorreoChange("cliente1@demo.test")

        viewModel.cerrarSesion()

        viewModel.estado.value.correo shouldBe ""
    }
})
