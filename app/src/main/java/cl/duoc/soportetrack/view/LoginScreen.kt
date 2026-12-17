package cl.duoc.soportetrack.view

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: LoginViewModel,
    solicitudesViewModel: SolicitudesViewModel
) {
    // La View observa el estado del ViewModel
    val estado by viewModel.estado.collectAsState()

    // Animación de entrada del logo: crece con efecto rebote al abrir la pantalla
    var mostrado by remember { mutableStateOf(false) }
    val escalaLogo by animateFloatAsState(
        targetValue = if (mostrado) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "logo"
    )
    LaunchedEffect(Unit) { mostrado = true }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.scale(escalaLogo), horizontalAlignment = Alignment.CenterHorizontally) {
                LogoApp(110.dp)
            }
            Text(
                text = "SoporteTrack",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Gestión y seguimiento de solicitudes",
                style = MaterialTheme.typography.bodyLarge
            )

            CampoTexto(
                valor = estado.correo,
                onCambio = viewModel::onCorreoChange,
                etiqueta = "Correo",
                icono = Icons.Filled.Email,
                error = estado.errores.correo,
                teclado = KeyboardType.Email
            )

            CampoTexto(
                valor = estado.clave,
                onCambio = viewModel::onClaveChange,
                etiqueta = "Contraseña",
                icono = Icons.Filled.Lock,
                error = estado.errores.clave,
                esClave = true,
                mostrarClave = estado.mostrarClave,
                onMostrarClave = viewModel::onMostrarClave
            )

            MensajeAnimado(texto = estado.mensajeError, esError = true)

            BotonCarga(
                texto = "Ingresar",
                cargando = estado.autenticando,
                icono = Icons.AutoMirrored.Filled.Login,
                onClick = {
                    if (viewModel.validarFormulario()) {
                        viewModel.iniciarSesion { usuario ->
                            solicitudesViewModel.establecerUsuario(usuario)
                            navController.navigate("lista") {
                                popUpTo("login") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { navController.navigate("recuperar") }) {
                    Text("¿Olvidaste tu contraseña?")
                }
                TextButton(onClick = { navController.navigate("registro") }) {
                    Text("Crear cuenta")
                }
            }

            Seccion(titulo = "Cuentas de prueba (contraseña: demo123)") {
                Text("Cliente: cliente1@demo.test · cliente2@demo.test")
                Text("Técnico: tecnico1@demo.test · tecnico2@demo.test")
                Text("Coordinador: coordinador@demo.test")
                Text("Administrador: admin@demo.test")
            }
        }
    }
}
