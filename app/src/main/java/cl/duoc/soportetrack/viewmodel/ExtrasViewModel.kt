package cl.duoc.soportetrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.soportetrack.model.Feriado
import cl.duoc.soportetrack.repository.FeriadoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de la API externa (feriados de Chile)
data class FeriadosUiState(
    val cargando: Boolean = false,
    val feriados: List<Feriado> = emptyList(),
    val mensajeError: String? = null
)

// Consume la API externa Nager.Date con Retrofit. Igual que PostViewModel de la guía:
// recibe el repositorio por constructor y carga los datos al crearse.
class FeriadosViewModel(private val repository: FeriadoRepository) : ViewModel() {

    private val _estado = MutableStateFlow(FeriadosUiState())
    val estado: StateFlow<FeriadosUiState> = _estado

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensajeError = null) }
            val resultado = repository.proximosFeriados()

            resultado.onSuccess { lista ->
                _estado.update { it.copy(cargando = false, feriados = lista) }
            }
            resultado.onFailure { error ->
                _estado.update { it.copy(cargando = false, mensajeError = "No se pudieron cargar los feriados: ${error.message}") }
            }
        }
    }
}
