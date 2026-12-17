package cl.duoc.soportetrack.view

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.formatearFecha
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmacionScreen(
    navController: NavController,
    viewModel: NuevaSolicitudViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val solicitud = estado.solicitudCreada
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Solicitud registrada") })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (solicitud == null) {
                Text("No hay una solicitud recién registrada")
            } else {
                Text(
                    text = "Tu código de seguimiento es",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = solicitud.codigo,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text("Título: ${solicitud.titulo}")
                Text("Categoría: ${solicitud.categoria}")
                InsigniaEstado(solicitud.estado)
                Text("Creada: ${formatearFecha(solicitud.fechaCreacion)}")
                // QR con el código: el técnico o coordinador lo puede escanear para abrir la solicitud
                CodigoQr(solicitud.codigo)

                Text(
                    text = "Mensaje preparado para WhatsApp",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(viewModel.mensajeWhatsApp())

                // Integración simulada: solo abre la app elegida con el mensaje predefinido
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND)
                        intent.type = "text/plain"
                        intent.putExtra(Intent.EXTRA_TEXT, viewModel.mensajeWhatsApp())
                        context.startActivity(Intent.createChooser(intent, "Compartir por WhatsApp"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Compartir por WhatsApp")
                }
            }

            Button(
                onClick = {
                    navController.navigate("lista") {
                        popUpTo("lista") { inclusive = true }
                        launchSingleTop = true
                    }
                    viewModel.limpiar()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ir a mis solicitudes")
            }
        }
    }
}
