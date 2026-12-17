package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import cl.duoc.soportetrack.viewmodel.PerfilViewModel
import cl.duoc.soportetrack.viewmodel.RecuperarClaveViewModel
import cl.duoc.soportetrack.viewmodel.RegistroViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

// Barra superior con botón de volver, usada por las pantallas secundarias
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, onVolver: (() -> Unit)?) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        }
    )
}

// ===================================================================
//  Registro de usuario
// ===================================================================
@Composable
fun RegistroScreen(navController: NavController, viewModel: RegistroViewModel) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(
        topBar = {
            BarraSuperior("Crear cuenta") {
                viewModel.limpiar()
                navController.popBackStack()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Cuando el registro termina se cambia el contenido con animación
            AnimatedContent(targetState = estado.registrado, label = "registro") { registrado ->
                if (registrado) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MensajeAnimado("Cuenta creada. Ya puedes iniciar sesión con ${estado.correo}", esError = false)
                        BotonCarga(texto = "Ir al inicio de sesión", cargando = false, onClick = {
                            viewModel.limpiar()
                            navController.popBackStack()
                        })
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Las cuentas nuevas se crean con perfil Cliente", style = MaterialTheme.typography.bodyMedium)
                        CampoTexto(estado.nombre, viewModel::onNombreChange, "Nombre completo", Icons.Filled.Person, estado.errores.nombre)
                        CampoTexto(estado.correo, viewModel::onCorreoChange, "Correo", Icons.Filled.Email, estado.errores.correo, teclado = KeyboardType.Email)
                        CampoTexto(estado.empresa, viewModel::onEmpresaChange, "Empresa u organización", Icons.Filled.Business, estado.errores.empresa)
                        CampoTexto(
                            estado.telefono, viewModel::onTelefonoChange, "Teléfono (opcional)", Icons.Filled.Phone,
                            estado.errores.telefono, teclado = KeyboardType.Phone, ayuda = "Formato +569XXXXXXXX"
                        )
                        CampoTexto(
                            estado.clave, viewModel::onClaveChange, "Contraseña", Icons.Filled.Lock, estado.errores.clave,
                            esClave = true, ayuda = "Mínimo 6 caracteres, con letras y números"
                        )
                        CampoTexto(estado.confirmarClave, viewModel::onConfirmarClaveChange, "Repetir contraseña", Icons.Filled.Lock, estado.errores.confirmarClave, esClave = true)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = estado.aceptaTerminos, onCheckedChange = viewModel::onTerminosChange)
                            Text("Acepto los términos y condiciones de uso")
                        }
                        estado.errores.terminos?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        MensajeAnimado(texto = estado.mensajeError, esError = true)
                        BotonCarga(texto = "Registrarme", cargando = estado.enviando, onClick = viewModel::registrar)
                    }
                }
            }
        }
    }
}

// ===================================================================
//  Recuperación de contraseña (2 pasos)
// ===================================================================
@Composable
fun RecuperarClaveScreen(navController: NavController, viewModel: RecuperarClaveViewModel) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(
        topBar = {
            BarraSuperior("Recuperar contraseña") {
                viewModel.limpiar()
                navController.popBackStack()
            }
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
            Text("Paso ${estado.paso} de 2", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            // Transición animada entre el paso 1 y el paso 2
            AnimatedContent(targetState = estado.paso, label = "pasoRecuperar") { paso ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (paso == 1) {
                        Text("Ingresa el correo de tu cuenta. Te enviaremos un código de 6 números.")
                        CampoTexto(estado.correo, viewModel::onCorreoChange, "Correo", Icons.Filled.Email, estado.errores.correo, teclado = KeyboardType.Email)
                        MensajeAnimado(texto = estado.mensajeError, esError = true)
                        BotonCarga(texto = "Enviar código", cargando = estado.enviando, onClick = viewModel::solicitarCodigo)
                    } else if (estado.terminado) {
                        MensajeAnimado(texto = estado.mensaje, esError = false)
                        BotonCarga(texto = "Ir al inicio de sesión", cargando = false, onClick = {
                            viewModel.limpiar()
                            navController.popBackStack()
                        })
                    } else {
                        // Aviso simulado: en un sistema real el código llegaría por correo
                        Seccion(titulo = "Aviso simulado") {
                            Text("${estado.mensaje ?: ""} a ${estado.correo}")
                            Text(
                                text = "Código: ${estado.codigoSimulado}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        CampoTexto(estado.codigo, viewModel::onCodigoChange, "Código de 6 números", Icons.Filled.Password, estado.errores.codigo, teclado = KeyboardType.Number)
                        CampoTexto(estado.clave, viewModel::onClaveChange, "Nueva contraseña", Icons.Filled.Lock, estado.errores.clave, esClave = true)
                        CampoTexto(estado.confirmarClave, viewModel::onConfirmarClaveChange, "Repetir contraseña", Icons.Filled.Lock, estado.errores.confirmarClave, esClave = true)
                        MensajeAnimado(texto = estado.mensajeError, esError = true)
                        BotonCarga(texto = "Cambiar contraseña", cargando = estado.enviando, onClick = viewModel::restablecer)
                        TextButton(onClick = viewModel::volverAlPaso1) { Text("Usar otro correo") }
                    }
                }
            }
        }
    }
}

// ===================================================================
//  Mi perfil (modificación de perfil)
// ===================================================================
@Composable
fun PerfilScreen(
    navController: NavController,
    viewModel: PerfilViewModel,
    solicitudesViewModel: SolicitudesViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val sesion by solicitudesViewModel.estado.collectAsState()
    val usuario = sesion.usuario

    // Al entrar se copian los datos del usuario conectado al formulario
    LaunchedEffect(usuario?.id) {
        if (usuario != null) viewModel.cargar(usuario)
    }

    Scaffold(topBar = { BarraSuperior("Mi perfil") { navController.popBackStack() } }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (usuario == null) {
                Text("No hay una sesión activa")
                return@Column
            }
            Seccion(titulo = usuario.nombre) {
                Text("Correo: ${usuario.correo}")
                Text("Perfil: ${usuario.perfil}")
                Text(usuario.rol().descripcion(), style = MaterialTheme.typography.bodySmall)
            }
            CampoTexto(estado.nombre, viewModel::onNombreChange, "Nombre", Icons.Filled.Person, estado.errores.nombre)
            CampoTexto(estado.empresa, viewModel::onEmpresaChange, "Empresa", Icons.Filled.Business, estado.errores.empresa)
            CampoTexto(estado.telefono, viewModel::onTelefonoChange, "Teléfono (opcional)", Icons.Filled.Phone, estado.errores.telefono, teclado = KeyboardType.Phone, ayuda = "Formato +569XXXXXXXX")

            Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            CampoTexto(estado.claveNueva, viewModel::onClaveNuevaChange, "Nueva contraseña", Icons.Filled.Lock, estado.errores.claveNueva, esClave = true)
            CampoTexto(estado.confirmarClave, viewModel::onConfirmarClaveChange, "Repetir contraseña", Icons.Filled.Lock, estado.errores.confirmarClave, esClave = true)

            MensajeAnimado(texto = estado.mensaje, esError = false)
            MensajeAnimado(texto = estado.mensajeError, esError = true)

            BotonCarga(
                texto = "Guardar cambios",
                cargando = estado.guardando,
                icono = Icons.Filled.Save,
                onClick = { viewModel.guardar { actualizado -> solicitudesViewModel.actualizarUsuarioSesion(actualizado) } }
            )
            OutlinedButton(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}
