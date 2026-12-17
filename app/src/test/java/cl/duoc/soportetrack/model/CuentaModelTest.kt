package cl.duoc.soportetrack.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

// Validaciones de los formularios de cuenta (registro, recuperación, perfil, usuarios)
class CuentaModelTest : StringSpec({

    val registroCompleto = RegistroUiState(
        nombre = "Pía Prueba",
        correo = "pia@demo.test",
        empresa = "Florería Demo",
        telefono = "+56912345678",
        clave = "clave123",
        confirmarClave = "clave123",
        aceptaTerminos = true
    )

    "validarCorreo detecta formatos inválidos" {
        validarCorreo("") shouldBe "Ingresa tu correo"
        validarCorreo("pia@demo") shouldBe "El correo no tiene un formato válido"
        validarCorreo("pia@demo.test") shouldBe null
    }

    "la contraseña nueva exige largo, letras y números" {
        validarClaveNueva("abc") shouldBe "La contraseña debe tener al menos 6 caracteres"
        validarClaveNueva("solotexto") shouldBe "Usa al menos una letra y un número"
        validarClaveNueva("clave123") shouldBe null
    }

    "el nombre no acepta números y el teléfono usa formato chileno" {
        validarNombre("Ana 2") shouldBe "El nombre no puede contener números"
        validarTelefono("") shouldBe null
        validarTelefono("12345") shouldBe "Usa el formato +569XXXXXXXX"
        validarTelefono("+569 1234 5678") shouldBe null
    }

    "un registro completo es válido y crea un Cliente" {
        registroValido(validarRegistro(registroCompleto)) shouldBe true
        val usuario = usuarioDesdeRegistro(registroCompleto.copy(correo = " PIA@demo.test "))
        usuario.perfil shouldBe Perfiles.CLIENTE
        usuario.correo shouldBe "pia@demo.test"
    }

    "el registro exige contraseñas iguales y aceptar términos" {
        val errores = validarRegistro(registroCompleto.copy(confirmarClave = "otra123", aceptaTerminos = false))
        errores.confirmarClave shouldBe "Las contraseñas no coinciden"
        errores.terminos shouldBe "Debes aceptar los términos"
        registroValido(errores) shouldBe false
    }

    "el código de recuperación debe tener 6 números" {
        validarCodigoRecuperacion("12a") shouldBe "El código tiene 6 números"
        validarCodigoRecuperacion("123456") shouldBe null
        val errores = validarPasoRestablecer(RecuperarUiState(codigo = "123456", clave = "nueva123", confirmarClave = "nueva123"))
        recuperarValido(errores) shouldBe true
    }

    "en el perfil la contraseña es opcional" {
        val usuario = DatosFicticios.usuarios.first()
        val sinClave = PerfilUiState(usuario = usuario, nombre = usuario.nombre, empresa = usuario.empresa)
        perfilValido(validarPerfil(sinClave)) shouldBe true

        val claveCorta = sinClave.copy(claveNueva = "a1", confirmarClave = "a1")
        validarPerfil(claveCorta).claveNueva shouldBe "La contraseña debe tener al menos 6 caracteres"

        usuarioDesdePerfil(sinClave.copy(nombre = "Camila Actualizada"))?.nombre shouldBe "Camila Actualizada"
    }

    "al crear un usuario la contraseña es obligatoria, al editar no" {
        val nuevo = UsuarioFormulario(nombre = "Nuevo Técnico", correo = "nuevo@demo.test", perfil = Perfiles.TECNICO)
        validarUsuarioFormulario(nuevo).clave shouldBe "Ingresa una contraseña"

        val edicion = formularioDesdeUsuario(DatosFicticios.tecnicos().first())
        usuarioFormularioValido(validarUsuarioFormulario(edicion)) shouldBe true
        usuarioDesdeFormulario(edicion).id shouldBe edicion.idEditando
    }
})
