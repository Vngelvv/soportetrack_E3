package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.DatosFicticios
import cl.duoc.soportetrack.model.Estados
import cl.duoc.soportetrack.model.Prioridades
import cl.duoc.soportetrack.model.TODOS
import cl.duoc.soportetrack.model.formatearFecha
import cl.duoc.soportetrack.model.formatearFechaFeriado
import cl.duoc.soportetrack.viewmodel.FeriadosViewModel
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaSolicitudesScreen(
    navController: NavController,
    viewModel: SolicitudesViewModel,
    loginViewModel: LoginViewModel,
    nuevaSolicitudViewModel: NuevaSolicitudViewModel,
    feriadosViewModel: FeriadosViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val feriados by feriadosViewModel.estado.collectAsState()
    val usuario = estado.usuario

    // Lector QR (recurso nativo: cámara). Al leer un código válido se abre el detalle.
    val escanearQr = rememberLectorQr(
        onLeido = { texto ->
            if (viewModel.abrirPorCodigoQr(texto)) navController.navigate("detalle")
        },
        onError = viewModel::onErrorRecurso
    )

    fun cerrarSesion() {
        loginViewModel.cerrarSesion()
        viewModel.cerrarSesion()
        nuevaSolicitudViewModel.limpiar()
        navController.navigate("login") {
            popUpTo("lista") { inclusive = true }
            launchSingleTop = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Solicitudes") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { navController.navigate("avisos") }) {
                        BadgedBox(badge = {
                            if (estado.avisosUsuario.isNotEmpty()) Badge { Text("${estado.avisosUsuario.size}") }
                        }) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Avisos")
                        }
                    }
                    IconButton(onClick = { navController.navigate("perfil") }) {
                        Icon(Icons.Filled.Person, contentDescription = "Mi perfil")
                    }
                    IconButton(onClick = { cerrarSesion() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                }
            )
        },
        floatingActionButton = {
            // Solo los roles que pueden crear solicitudes ven el botón (polimorfismo)
            if (usuario != null && usuario.rol().puedeCrearSolicitudes()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        nuevaSolicitudViewModel.cargarCatalogo()
                        navController.navigate("nueva")
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva solicitud") }
                )
            }
        }
    ) { innerPadding ->
        if (usuario == null) {
            Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
                Text("No hay una sesión activa")
                OutlinedButton(onClick = { navController.navigate("login") }) { Text("Ir al inicio de sesión") }
            }
            return@Scaffold
        }
        val rol = usuario.rol()

        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ----- Encabezado -----
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (estado.sincronizando) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${usuario.perfil} · ${usuario.empresa}", color = MaterialTheme.colorScheme.primary)
                    Text(rol.descripcion(), style = MaterialTheme.typography.bodySmall)

                    // Aviso cuando el microservicio no respondió (se muestran datos de Room)
                    AnimatedVisibility(visible = estado.avisoConexion != null) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CloudOff, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(estado.avisoConexion ?: "", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                IconButton(onClick = viewModel::sincronizar) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Reintentar")
                                }
                            }
                        }
                    }
                    MensajeAnimado(texto = estado.mensaje, esError = estado.mensajeEsError)
                }
            }

            // ----- Accesos según el rol -----
            item {
                Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AssistChip(onClick = escanearQr, label = { Text("Escanear QR") }, leadingIcon = { Icon(Icons.Filled.QrCodeScanner, null) })
                    AssistChip(onClick = viewModel::sincronizar, label = { Text("Actualizar") }, leadingIcon = { Icon(Icons.Filled.Refresh, null) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (rol.puedeVerResumen()) {
                        AssistChip(onClick = { navController.navigate("resumen") }, label = { Text("Resumen") }, leadingIcon = { Icon(Icons.Filled.BarChart, null) })
                    }
                    if (rol.puedeGestionarUsuarios()) {
                        AssistChip(onClick = { navController.navigate("usuarios") }, label = { Text("Usuarios") }, leadingIcon = { Icon(Icons.Filled.Group, null) })
                    }
                    AssistChip(onClick = { navController.navigate("feriados") }, label = { Text("Feriados") }, leadingIcon = { Icon(Icons.Filled.Event, null) })
                }
                }
            }

            // ----- API externa: próximo feriado -----
            item {
                val proximo = feriados.feriados.firstOrNull()
                if (proximo != null) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate("feriados") }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Event, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Próximo feriado: ${proximo.localName} (${formatearFechaFeriado(proximo.date)}). Sin atención técnica ese día.")
                        }
                    }
                }
            }

            // ----- Búsqueda y filtros -----
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estado.filtros.texto,
                        onValueChange = viewModel::onTextoBusquedaChange,
                        label = { Text("Buscar por código o título") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = viewModel::onMostrarFiltros) {
                                Icon(Icons.Filled.FilterList, contentDescription = "Filtros")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // El panel de filtros se despliega con animación
                    AnimatedVisibility(
                        visible = estado.mostrarFiltros,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Seccion(titulo = "Filtros") {
                            SelectorOpciones("Estado", listOf(TODOS) + Estados.todos, estado.filtros.estado, viewModel::onFiltroEstadoChange)
                            SelectorOpciones("Prioridad", listOf(TODOS) + Prioridades.todas, estado.filtros.prioridad, viewModel::onFiltroPrioridadChange)
                            if (rol.esGestor()) {
                                SelectorOpciones("Cliente", listOf(TODOS) + DatosFicticios.clientes().map { it.nombre }, estado.filtros.cliente, viewModel::onFiltroClienteChange)
                                SelectorOpciones("Responsable", listOf(TODOS) + estado.tecnicos.map { it.nombre }, estado.filtros.responsable, viewModel::onFiltroResponsableChange)
                            }
                            SelectorOpciones(
                                "Plazo",
                                listOf("Todas", "Solo atrasadas"),
                                if (estado.filtros.soloAtrasadas) "Solo atrasadas" else "Todas",
                                { opcion ->
                                    if ((opcion == "Solo atrasadas") != estado.filtros.soloAtrasadas) viewModel.onSoloAtrasadasChange()
                                }
                            )
                            OutlinedButton(onClick = viewModel::onLimpiarFiltros, modifier = Modifier.fillMaxWidth()) {
                                Text("Limpiar filtros")
                            }
                        }
                    }
                    Text("Resultados: ${estado.visibles.size}", style = MaterialTheme.typography.titleMedium)
                    if (estado.visibles.isEmpty()) {
                        Text("No hay solicitudes para mostrar")
                    }
                }
            }

            // ----- Listado -----
            items(estado.visibles, key = { it.id }) { solicitud ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .animateContentSize()
                        .clickable {
                            viewModel.seleccionar(solicitud.id)
                            navController.navigate("detalle")
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = solicitud.codigo,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            InsigniaEstado(solicitud.estado)
                        }
                        Text(solicitud.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Prioridad: ${if (solicitud.prioridad.isBlank()) "Sin definir" else solicitud.prioridad} · ${solicitud.servicio}", style = MaterialTheme.typography.bodySmall)
                        if (rol.esGestor()) {
                            Text("Cliente: ${solicitud.clienteNombre} (${solicitud.empresa})", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Responsable: ${if (solicitud.responsableNombre.isBlank()) "Sin asignar" else solicitud.responsableNombre}", style = MaterialTheme.typography.bodySmall)
                        Text("Actualizada: ${formatearFecha(solicitud.fechaActualizacion)}", style = MaterialTheme.typography.bodySmall)
                        if (estado.idsAtrasadas.contains(solicitud.id)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Atrasada", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
