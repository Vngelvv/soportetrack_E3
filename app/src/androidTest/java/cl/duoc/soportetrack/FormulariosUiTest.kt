package cl.duoc.soportetrack

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import cl.duoc.soportetrack.repository.UsuarioRepository
import cl.duoc.soportetrack.view.LoginScreen
import cl.duoc.soportetrack.view.RegistroScreen
import cl.duoc.soportetrack.view.theme.SoporteTrackTheme
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.RegistroViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test

// Pruebas instrumentadas de interfaz (carpeta androidTest): se ejecutan en el emulador.
// Verifican que la retroalimentación visual por campo aparece en pantalla.
class FormulariosUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun mostrarLogin() {
        val loginViewModel = LoginViewModel(mockk<UsuarioRepository>(relaxed = true))
        val solicitudesViewModel = SolicitudesViewModel(mockk(relaxed = true), mockk(relaxed = true))
        composeRule.setContent {
            SoporteTrackTheme {
                LoginScreen(rememberNavController(), loginViewModel, solicitudesViewModel)
            }
        }
    }

    @Test
    fun login_vacio_muestra_errores_por_campo() {
        mostrarLogin()

        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.onNodeWithText("Ingresa tu correo").assertIsDisplayed()
        composeRule.onNodeWithText("Ingresa tu contraseña").assertIsDisplayed()
    }

    @Test
    fun login_con_correo_invalido_muestra_mensaje() {
        mostrarLogin()

        composeRule.onNodeWithTag("campo_Correo").performTextInput("correo-sin-arroba")
        composeRule.onNodeWithText("Ingresar").performClick()

        composeRule.onNodeWithText("El correo no tiene un formato válido").assertIsDisplayed()
    }

    @Test
    fun registro_con_claves_distintas_muestra_error() {
        val viewModel = RegistroViewModel(mockk(relaxed = true))
        composeRule.setContent {
            SoporteTrackTheme {
                RegistroScreen(rememberNavController(), viewModel)
            }
        }

        composeRule.onNodeWithTag("campo_Contraseña").performTextInput("clave123")
        composeRule.onNodeWithTag("campo_Repetir contraseña").performTextInput("otra123")
        composeRule.onNodeWithText("Registrarme").performScrollTo().performClick()

        composeRule.onNodeWithText("Las contraseñas no coinciden").performScrollTo().assertIsDisplayed()
    }
}
