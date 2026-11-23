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
import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.Prioridades
import cl.duoc.soportetrack.model.TODOS
import cl.duoc.soportetrack.model.formatearFecha
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaSolicitudesScreen(
    navController: NavController,
    viewModel: SolicitudesViewModel,
    loginViewModel: LoginViewModel,
    nuevaSolicitudViewModel: NuevaSolicitudViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val usuario = estado.usuario

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Solicitudes") })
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
            if (usuario == null) {
                Text("No hay una sesión activa")
                Button(onClick = { navController.navigate("login") }) { Text("Ir al inicio de sesión") }
                return@Column
            }

            Text(
                text = "Bienvenido, ${usuario.nombre}",
                style = MaterialTheme.typography.headlineSmall
            )
            Text("Perfil: ${usuario.perfil} · ${usuario.empresa}")

            // ----- Acciones según el perfil -----
            if (usuario.perfil == Perfiles.CLIENTE) {
                Button(onClick = { navController.navigate("nueva") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Nueva solicitud")
                }
            }
            if (usuario.perfil == Perfiles.ADMINISTRADOR) {
                Button(onClick = { navController.navigate("resumen") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Resumen general")
                }
            }
            Button(onClick = { navController.navigate("avisos") }, modifier = Modifier.fillMaxWidth()) {
                Text("Avisos (${estado.avisosUsuario.size})")
            }
            Button(
                onClick = {
                    loginViewModel.cerrarSesion()
                    viewModel.cerrarSesion()
                    nuevaSolicitudViewModel.limpiar()
                    navController.navigate("login") {
                        popUpTo("lista") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cerrar sesión")
            }

            // ----- Búsqueda -----
            OutlinedTextField(
                value = estado.filtros.texto,
                onValueChange = viewModel::onTextoBusquedaChange,
                label = { Text("Buscar por código o título") },
                modifier = Modifier.fillMaxWidth()
            )

            // ----- Filtros -----
            Button(onClick = viewModel::onMostrarFiltros, modifier = Modifier.fillMaxWidth()) {
                Text(if (estado.mostrarFiltros) "Ocultar filtros" else "Mostrar filtros")
            }

            if (estado.mostrarFiltros) {
                SelectorOpciones(
                    titulo = "Estado",
                    opciones = listOf(TODOS) + Estados.todos,
                    seleccion = estado.filtros.estado,
                    onSeleccionar = viewModel::onFiltroEstadoChange
                )
                SelectorOpciones(
                    titulo = "Prioridad",
                    opciones = listOf(TODOS) + Prioridades.todas,
                    seleccion = estado.filtros.prioridad,
                    onSeleccionar = viewModel::onFiltroPrioridadChange
                )
                if (usuario.perfil == Perfiles.ADMINISTRADOR) {
                    SelectorOpciones(
                        titulo = "Cliente",
                        opciones = listOf(TODOS) + DatosFicticios.clientes().map { it.nombre },
                        seleccion = estado.filtros.cliente,
                        onSeleccionar = viewModel::onFiltroClienteChange
                    )
                    SelectorOpciones(
                        titulo = "Responsable",
                        opciones = listOf(TODOS) + DatosFicticios.tecnicos().map { it.nombre },
                        seleccion = estado.filtros.responsable,
                        onSeleccionar = viewModel::onFiltroResponsableChange
                    )
                }
                Button(onClick = viewModel::onSoloAtrasadasChange, modifier = Modifier.fillMaxWidth()) {
                    Text(if (estado.filtros.soloAtrasadas) "✓ Solo atrasadas" else "Solo atrasadas")
                }
                Button(onClick = viewModel::onLimpiarFiltros, modifier = Modifier.fillMaxWidth()) {
                    Text("Limpiar filtros")
                }
            }

            // ----- Listado -----
            Text(
                text = "Resultados: ${estado.visibles.size}",
                style = MaterialTheme.typography.titleMedium
            )

            if (estado.visibles.isEmpty()) {
                Text("No hay solicitudes para mostrar")
            }

            estado.visibles.forEach { solicitud ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${solicitud.codigo} · ${solicitud.titulo}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    InsigniaEstado(solicitud.estado)
                    Text("Prioridad: ${if (solicitud.prioridad.isBlank()) "Sin definir" else solicitud.prioridad}")
                    if (usuario.perfil != Perfiles.CLIENTE) {
                        Text("Cliente: ${solicitud.clienteNombre} (${solicitud.empresa})")
                    }
                    Text("Responsable: ${if (solicitud.responsableNombre.isBlank()) "Sin asignar" else solicitud.responsableNombre}")
                    Text("Actualizada: ${formatearFecha(solicitud.fechaActualizacion)}")
                    if (estado.idsAtrasadas.contains(solicitud.id)) {
                        Text(text = "⚠ Atrasada", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            viewModel.seleccionar(solicitud.id)
                            navController.navigate("detalle")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver detalle")
                    }
                }
            }
        }
    }
}
