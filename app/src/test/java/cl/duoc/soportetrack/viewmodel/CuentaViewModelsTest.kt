package cl.duoc.soportetrack.viewmodel

import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.ErrorServidorException
import cl.duoc.soportetrack.model.Feriado
import cl.duoc.soportetrack.model.MensajeRespuesta
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.SinConexionException
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.repository.FeriadoRepository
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

// Registro, recuperación de contraseña, perfil, gestión de usuarios y API externa
@OptIn(ExperimentalCoroutinesApi::class)
class CuentaViewModelsTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    val cliente = DatosFicticios.usuarios.first { it.perfil == Perfiles.CLIENTE }
    val admin = DatosFicticios.usuarios.first { it.perfil == Perfiles.ADMINISTRADOR }

    beforeSpec {
        Dispatchers.setMain(dispatcher)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    fun completarRegistro(vm: RegistroViewModel) {
        vm.onNombreChange("Pía Prueba")
        vm.onCorreoChange("pia@demo.test")
        vm.onEmpresaChange("Florería Demo")
        vm.onTelefonoChange("+56912345678")
        vm.onClaveChange("clave123")
        vm.onConfirmarClaveChange("clave123")
        vm.onTerminosChange(true)
    }

    // ----- Registro -----

    "registrar con datos inválidos no llama al servidor" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>(relaxed = true)
            val vm = RegistroViewModel(repo)

            vm.registrar()
            advanceUntilIdle()

            vm.estado.value.errores.nombre shouldBe "Ingresa tu nombre"
            coVerify(exactly = 0) { repo.registrar(any()) }
        }
    }

    "registrar con datos válidos crea la cuenta" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.registrar(any()) } returns Result.success(Usuario(id = 9, nombre = "Pía Prueba"))
            val vm = RegistroViewModel(repo)
            completarRegistro(vm)

            vm.registrar()
            advanceUntilIdle()

            vm.estado.value.registrado shouldBe true
            coVerify { repo.registrar(match { it.perfil == Perfiles.CLIENTE && it.correo == "pia@demo.test" }) }
        }
    }

    "un correo repetido muestra el mensaje del servidor" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.registrar(any()) } returns Result.failure(ErrorServidorException(409, "Ya existe una cuenta con el correo pia@demo.test"))
            val vm = RegistroViewModel(repo)
            completarRegistro(vm)

            vm.registrar()
            advanceUntilIdle()

            vm.estado.value.registrado shouldBe false
            vm.estado.value.mensajeError shouldBe "Ya existe una cuenta con el correo pia@demo.test"
        }
    }

    // ----- Recuperación de contraseña -----

    "recuperar: el paso 1 avanza al paso 2 con el código simulado" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.solicitarCodigo(any()) } returns Result.success(MensajeRespuesta("Código enviado (simulado)", "654321"))
            val vm = RecuperarClaveViewModel(repo)

            vm.solicitarCodigo()
            vm.estado.value.errores.correo shouldBe "Ingresa tu correo"

            vm.onCorreoChange("cliente1@demo.test")
            vm.solicitarCodigo()
            advanceUntilIdle()

            vm.estado.value.paso shouldBe 2
            vm.estado.value.codigoSimulado shouldBe "654321"
        }
    }

    "recuperar: el paso 2 cambia la contraseña" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.restablecerClave(any(), any(), any()) } returns Result.success(MensajeRespuesta("Contraseña actualizada"))
            val vm = RecuperarClaveViewModel(repo)
            vm.onCorreoChange("cliente1@demo.test")
            vm.onCodigoChange("654321")
            vm.onClaveChange("nueva123")
            vm.onConfirmarClaveChange("nueva123")

            vm.restablecer()
            advanceUntilIdle()

            vm.estado.value.terminado shouldBe true
            vm.volverAlPaso1()
            vm.estado.value.paso shouldBe 1
        }
    }

    // ----- Perfil -----

    "guardar perfil envía los cambios y actualiza la sesión" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.actualizar(any()) } answers { Result.success(firstArg<Usuario>().copy(clave = "")) }
            val vm = PerfilViewModel(repo)
            vm.cargar(cliente)
            vm.onNombreChange("Camila Actualizada")

            var sesion: Usuario? = null
            vm.guardar { sesion = it }
            advanceUntilIdle()

            sesion?.nombre shouldBe "Camila Actualizada"
            vm.estado.value.mensaje shouldBe "Perfil actualizado"
        }
    }

    "un perfil inválido no se envía" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>(relaxed = true)
            val vm = PerfilViewModel(repo)
            vm.cargar(cliente)
            vm.onTelefonoChange("123")

            vm.guardar { }
            advanceUntilIdle()

            vm.estado.value.errores.telefono shouldBe "Usa el formato +569XXXXXXXX"
            coVerify(exactly = 0) { repo.actualizar(any()) }
        }
    }

    // ----- Gestión de usuarios (administrador) -----

    "cargar lista los usuarios del servidor" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.listar() } returns Result.success(DatosFicticios.usuarios)
            val vm = UsuariosViewModel(repo)

            vm.cargar()
            advanceUntilIdle()

            vm.estado.value.usuarios.size shouldBe DatosFicticios.usuarios.size
        }
    }

    "crear un usuario nuevo usa POST y editar usa PUT" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.listar() } returns Result.success(emptyList())
            coEvery { repo.registrar(any()) } returns Result.success(Usuario(id = 10))
            coEvery { repo.actualizar(any()) } returns Result.success(Usuario(id = 5))
            val vm = UsuariosViewModel(repo)

            vm.nuevoUsuario()
            vm.onNombreChange("Nuevo Técnico")
            vm.onCorreoChange("nuevo@demo.test")
            vm.onClaveChange("clave123")
            vm.onPerfilChange(Perfiles.TECNICO)
            vm.guardar()
            advanceUntilIdle()
            coVerify(exactly = 1) { repo.registrar(any()) }
            vm.estado.value.mensaje shouldBe "Usuario creado"

            vm.editar(DatosFicticios.tecnicos().first())
            vm.onActivoChange(false)
            vm.guardar()
            advanceUntilIdle()
            coVerify(exactly = 1) { repo.actualizar(match { !it.activo }) }
            vm.estado.value.mostrarFormulario shouldBe false
        }
    }

    "el administrador no puede eliminar su propia cuenta" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>(relaxed = true)
            val vm = UsuariosViewModel(repo)

            vm.eliminar(admin, admin)
            advanceUntilIdle()

            vm.estado.value.mensajeError shouldBe "No puedes eliminar tu propia cuenta"
            coVerify(exactly = 0) { repo.eliminar(any()) }
        }
    }

    "eliminar otro usuario llama al DELETE" {
        runTest(dispatcher) {
            val repo = mockk<UsuarioRepository>()
            coEvery { repo.eliminar(any()) } returns Result.success(Unit)
            coEvery { repo.listar() } returns Result.success(emptyList())
            val vm = UsuariosViewModel(repo)

            vm.eliminar(cliente, admin)
            advanceUntilIdle()

            coVerify { repo.eliminar(cliente.id) }
        }
    }

    // ----- API externa -----

    "FeriadosViewModel carga los feriados al iniciar" {
        runTest(dispatcher) {
            val repo = mockk<FeriadoRepository>()
            coEvery { repo.proximosFeriados() } returns Result.success(listOf(Feriado("2026-12-25", "Navidad")))
            val vm = FeriadosViewModel(repo)
            advanceUntilIdle()

            vm.estado.value.feriados.first().localName shouldBe "Navidad"
            vm.estado.value.cargando shouldBe false
        }
    }

    "si la API externa falla se muestra el error" {
        runTest(dispatcher) {
            val repo = mockk<FeriadoRepository>()
            coEvery { repo.proximosFeriados() } returns Result.failure(SinConexionException())
            val vm = FeriadosViewModel(repo)
            advanceUntilIdle()

            (vm.estado.value.mensajeError != null) shouldBe true
        }
    }
})
