package cl.duoc.soportetrack.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.duoc.soportetrack.model.AppDatabase
import cl.duoc.soportetrack.repository.SolicitudRepository
import cl.duoc.soportetrack.viewmodel.LoginViewModel
import cl.duoc.soportetrack.viewmodel.NuevaSolicitudViewModel
import cl.duoc.soportetrack.viewmodel.SolicitudesViewModel

// Controla la navegación y crea una sola instancia de cada ViewModel,
// compartida por todas las pantallas (guía "Resumen ViewModel-Navigation", parte 4)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // El repositorio se entrega a los ViewModel por constructor (igual que PostViewModel(repository))
    val context = LocalContext.current
    val repository = SolicitudRepository(AppDatabase.getDatabase(context).solicitudDao())

    val loginViewModel: LoginViewModel = viewModel()
    val nuevaSolicitudViewModel: NuevaSolicitudViewModel = viewModel { NuevaSolicitudViewModel(repository) }
    val solicitudesViewModel: SolicitudesViewModel = viewModel { SolicitudesViewModel(repository) }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(navController, loginViewModel, solicitudesViewModel)
        }
        composable("lista") {
            ListaSolicitudesScreen(navController, solicitudesViewModel, loginViewModel, nuevaSolicitudViewModel)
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
    }
}
