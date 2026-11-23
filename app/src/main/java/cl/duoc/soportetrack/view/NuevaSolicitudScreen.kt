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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.Categorias
import cl.duoc.soportetrack.model.EvidenciasFicticias
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.Servicios
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevaSolicitudScreen(
    navController: NavController,
    viewModel: NuevaSolicitudViewModel,
    solicitudesViewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val sesion by solicitudesViewModel.estado.collectAsState()
    val usuario = sesion.usuario

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Nueva solicitud") })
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
            // Control de acceso: solo el cliente registra solicitudes
            if (usuario == null || usuario.perfil != Perfiles.CLIENTE) {
                Text(
                    text = "Solo el perfil Cliente puede registrar solicitudes",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = { navController.popBackStack() }) { Text("Volver") }
                return@Column
            }

            OutlinedTextField(
                value = estado.titulo,
                onValueChange = viewModel::onTituloChange,
                label = { Text("Título") },
                isError = estado.errores.titulo != null,
                supportingText = {
                    estado.errores.titulo?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = viewModel::onDescripcionChange,
                label = { Text("Descripción de la necesidad") },
                isError = estado.errores.descripcion != null,
                supportingText = {
                    estado.errores.descripcion?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            SelectorOpciones(
                titulo = "Categoría",
                opciones = Categorias.todas,
                seleccion = estado.categoria,
                onSeleccionar = viewModel::onCategoriaChange,
                error = estado.errores.categoria
            )

            SelectorOpciones(
                titulo = "Servicio relacionado",
                opciones = Servicios.todos,
                seleccion = estado.servicio,
                onSeleccionar = viewModel::onServicioChange,
                error = estado.errores.servicio
            )

            OutlinedTextField(
                value = estado.sitioWeb,
                onValueChange = viewModel::onSitioWebChange,
                label = { Text("Sitio web o activo (opcional)") },
                isError = estado.errores.sitioWeb != null,
                supportingText = {
                    estado.errores.sitioWeb?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Evidencia ficticia: se elige un archivo de prueba (PNG, JPG o PDF hasta 5 MB)
            SelectorOpciones(
                titulo = "Evidencia ficticia (opcional)",
                opciones = EvidenciasFicticias.todas.map { it.nombre },
                seleccion = estado.evidencia?.nombre ?: "",
                onSeleccionar = viewModel::onEvidenciaChange,
                error = estado.errores.evidencia
            )
            estado.evidencia?.let { evidencia ->
                Text("Adjunto: ${evidencia.nombre} · ${evidencia.tipo.uppercase()} · ${evidencia.tamanoKb} KB")
                Button(onClick = viewModel::onQuitarEvidencia, modifier = Modifier.fillMaxWidth()) {
                    Text("Quitar evidencia")
                }
            }

            estado.mensaje?.let {
                Text(text = it, color = MaterialTheme.colorScheme.primary)
            }

            Button(onClick = viewModel::guardarBorrador, modifier = Modifier.fillMaxWidth()) {
                Text("Guardar borrador")
            }

            Button(
                onClick = {
                    if (viewModel.validarFormulario()) {
                        viewModel.enviar(usuario) {
                            navController.navigate("confirmacion") {
                                popUpTo("lista")
                            }
                        }
                    }
                },
                enabled = !estado.enviando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (estado.enviando) "Enviando..." else "Enviar solicitud")
            }

            Button(
                onClick = {
                    viewModel.salirDelFormulario()
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Volver")
            }
        }
    }
}
