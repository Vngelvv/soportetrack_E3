package cl.duoc.soportetrack.view

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.duoc.soportetrack.model.AppDatabase
import cl.duoc.soportetrack.remote.RetrofitInstance
import cl.duoc.soportetrack.repository.CatalogoRepository
import cl.duoc.soportetrack.repository.FeriadoRepository
import cl.duoc.soportetrack.repository.SolicitudRepository
import cl.duoc.soportetrack.repository.UsuarioRepository
import cl.duoc.soportetrack.viewmodel.FeriadosViewModel
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.PerfilViewModel
import cl.duoc.soportetrack.viewmodel.RecuperarClaveViewModel
import cl.duoc.soportetrack.viewmodel.RegistroViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel
import cl.duoc.soportetrack.viewmodel.UsuariosViewModel

// Controla la navegación y crea una sola instancia de cada ViewModel,
// compartida por todas las pantallas (guía "Resumen ViewModel-Navigation", parte 4)
//
// Jerarquía de navegación:
//   login ─┬─ registro
//          ├─ recuperar
//          └─ lista (inicio) ─┬─ nueva ── confirmacion
//                             ├─ detalle
//                             ├─ avisos · perfil · feriados
//                             └─ resumen (gestores) · usuarios (administrador)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // Repositorios: reciben su fuente de datos por constructor (Room y/o Retrofit)
    val context = LocalContext.current
    val solicitudRepository = remember {
        SolicitudRepository(AppDatabase.getDatabase(context).solicitudDao(), RetrofitInstance.solicitudApi)
    }
    val usuarioRepository = remember { UsuarioRepository(RetrofitInstance.usuarioApi) }
    val catalogoRepository = remember { CatalogoRepository(RetrofitInstance.catalogoApi) }
    val feriadoRepository = remember { FeriadoRepository(RetrofitInstance.feriadosApi) }

    val loginViewModel: LoginViewModel = viewModel { LoginViewModel(usuarioRepository) }
    val registroViewModel: RegistroViewModel = viewModel { RegistroViewModel(usuarioRepository) }
    val recuperarViewModel: RecuperarClaveViewModel = viewModel { RecuperarClaveViewModel(usuarioRepository) }
    val perfilViewModel: PerfilViewModel = viewModel { PerfilViewModel(usuarioRepository) }
    val usuariosViewModel: UsuariosViewModel = viewModel { UsuariosViewModel(usuarioRepository) }
    val nuevaSolicitudViewModel: NuevaSolicitudViewModel = viewModel { NuevaSolicitudViewModel(solicitudRepository, catalogoRepository) }
    val solicitudesViewModel: SolicitudesViewModel = viewModel { SolicitudesViewModel(solicitudRepository, usuarioRepository) }
    val feriadosViewModel: FeriadosViewModel = viewModel { FeriadosViewModel(feriadoRepository) }

    // Transiciones animadas entre pantallas: deslizamiento lateral + desvanecido
    NavHost(
        navController = navController,
        startDestination = "login",
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeIn(tween(300))
        },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeOut(tween(300))
        }
    ) {
        composable("login") {
            LoginScreen(navController, loginViewModel, solicitudesViewModel)
        }
        composable("registro") {
            RegistroScreen(navController, registroViewModel)
        }
        composable("recuperar") {
            RecuperarClaveScreen(navController, recuperarViewModel)
        }
        composable("lista") {
            ListaSolicitudesScreen(navController, solicitudesViewModel, loginViewModel, nuevaSolicitudViewModel, feriadosViewModel)
        }
        composable("nueva") {
            NuevaSolicitudScreen(navController, nuevaSolicitudViewModel, solicitudesViewModel)
        }
        composable("confirmacion") {
            ConfirmacionScreen(navController, nuevaSolicitudViewModel)
        }
        composable("detalle") {
            DetalleSolicitudScreen(navController, solicitudesViewModel)
        }
        composable("resumen") {
            ResumenScreen(navController, solicitudesViewModel)
        }
        composable("avisos") {
            AvisosScreen(navController, solicitudesViewModel)
        }
        composable("perfil") {
            PerfilScreen(navController, perfilViewModel, solicitudesViewModel)
        }
        composable("usuarios") {
            UsuariosScreen(navController, usuariosViewModel, solicitudesViewModel)
        }
        composable("feriados") {
            FeriadosScreen(navController, feriadosViewModel)
        }
    }
}
