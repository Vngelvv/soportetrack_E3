package cl.duoc.soportetrack.view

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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

// Panel del administrador: las cantidades se calculan desde los registros guardados en Room
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumenScreen(
    navController: NavController,
    viewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val resumen = estado.resumen

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Resumen general") })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (estado.usuario?.perfil != Perfiles.ADMINISTRADOR) {
                Text(
                    text = "Solo el administrador puede ver el resumen",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = "Total de solicitudes: ${resumen.total}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Atrasadas: ${resumen.atrasadas}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(text = "Por estado", style = MaterialTheme.typography.titleMedium)
                resumen.porEstado.forEach { (nombre, cantidad) ->
                    Text(text = "$nombre: $cantidad", color = colorEstado(nombre))
                }

                Text(text = "Por prioridad", style = MaterialTheme.typography.titleMedium)
                resumen.porPrioridad.forEach { (nombre, cantidad) ->
                    Text("$nombre: $cantidad")
                }

                Text(text = "Por responsable", style = MaterialTheme.typography.titleMedium)
                resumen.porResponsable.forEach { (nombre, cantidad) ->
                    Text("$nombre: $cantidad")
                }
            }

            Button(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}
