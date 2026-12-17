package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import cl.duoc.soportetrack.model.Perfiles
import cl.duoc.soportetrack.model.formatearFechaFeriado
import cl.duoc.soportetrack.viewmodel.FeriadosViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel
import cl.duoc.soportetrack.viewmodel.UsuariosViewModel

// ===================================================================
//  Gestión de usuarios (solo Administrador) — CRUD con ms-usuarios
// ===================================================================
@Composable
fun UsuariosScreen(
    navController: NavController,
    viewModel: UsuariosViewModel,
    solicitudesViewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val sesion by solicitudesViewModel.estado.collectAsState()
    val conectado = sesion.usuario

    LaunchedEffect(Unit) { viewModel.cargar() }

    Scaffold(
        topBar = { BarraSuperior("Gestión de usuarios") { navController.popBackStack() } },
        floatingActionButton = {
            if (!estado.mostrarFormulario) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::nuevoUsuario,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nuevo usuario") }
                )
            }
        }
    ) { innerPadding ->
        // Control de acceso: el rol decide (polimorfismo)
        if (conectado == null || !conectado.rol().puedeGestionarUsuarios()) {
            Text(
                "Solo el perfil Administrador puede gestionar usuarios",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(innerPadding).padding(16.dp)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MensajeAnimado(texto = estado.mensaje, esError = false)
                    MensajeAnimado(texto = estado.mensajeError, esError = true)
                }
            }

            // Formulario de creación / edición (aparece con animación)
            item {
                AnimatedVisibility(
                    visible = estado.mostrarFormulario,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val f = estado.formulario
                    Seccion(titulo = if (f.idEditando == 0) "Nuevo usuario" else "Editar usuario") {
                        CampoTexto(f.nombre, viewModel::onNombreChange, "Nombre", Icons.Filled.Person, estado.errores.nombre)
                        CampoTexto(f.correo, viewModel::onCorreoChange, "Correo", Icons.Filled.Email, estado.errores.correo, teclado = KeyboardType.Email)
                        CampoTexto(f.empresa, viewModel::onEmpresaChange, "Empresa", Icons.Filled.Business, estado.errores.empresa)
                        SelectorOpciones("Perfil", Perfiles.todos, f.perfil, viewModel::onPerfilChange, estado.errores.perfil)
                        CampoTexto(
                            f.clave, viewModel::onClaveChange,
                            if (f.idEditando == 0) "Contraseña" else "Nueva contraseña (opcional)",
                            Icons.Filled.Lock, estado.errores.clave, esClave = true
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = f.activo, onCheckedChange = viewModel::onActivoChange)
                            Spacer(Modifier.width(8.dp))
                            Text(if (f.activo) "Cuenta activa" else "Cuenta desactivada")
                        }
                        BotonCarga(texto = "Guardar", cargando = false, onClick = viewModel::guardar)
                        OutlinedButton(onClick = viewModel::cerrarFormulario, modifier = Modifier.fillMaxWidth()) {
                            Text("Cancelar")
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Usuarios registrados (${estado.usuarios.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (estado.cargando) {
                        CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                    } else {
                        IconButton(onClick = viewModel::cargar) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
                    }
                }
            }

            items(estado.usuarios, key = { it.id }) { usuario ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(usuario.nombre, fontWeight = FontWeight.Bold)
                            Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${usuario.perfil} · ${if (usuario.activo) "Activa" else "Desactivada"}",
                                color = if (usuario.activo) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        IconButton(onClick = { viewModel.editar(usuario) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar ${usuario.nombre}")
                        }
                        IconButton(onClick = { viewModel.eliminar(usuario, conectado) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${usuario.nombre}", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// ===================================================================
//  Feriados de Chile — API EXTERNA (Nager.Date) consumida con Retrofit
// ===================================================================
@Composable
fun FeriadosScreen(navController: NavController, viewModel: FeriadosViewModel) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(topBar = { BarraSuperior("Próximos feriados") { navController.popBackStack() } }) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "En días feriados no hay atención técnica: los plazos de las solicitudes se consideran desde el siguiente día hábil.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Fuente: API pública date.nager.at", style = MaterialTheme.typography.labelSmall)
                    if (estado.cargando) {
                        CircularProgressIndicator()
                    }
                    MensajeAnimado(texto = estado.mensajeError, esError = true)
                    if (estado.mensajeError != null) {
                        OutlinedButton(onClick = viewModel::cargar) { Text("Reintentar") }
                    }
                }
            }
            items(estado.feriados) { feriado ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(feriado.localName, fontWeight = FontWeight.Bold)
                            Text(formatearFechaFeriado(feriado.date), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
