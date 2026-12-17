package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.Feriado
import cl.duoc.soportetrack.model.ServicioCatalogo
import cl.duoc.soportetrack.remote.CatalogoApiService
import cl.duoc.soportetrack.remote.FeriadosApiService
import cl.duoc.soportetrack.remote.llamarApi

// Catálogo de servicios desde el microservicio propio ms-catalogo
class CatalogoRepository(private val api: CatalogoApiService) {

    suspend fun obtenerServicios(): Result<List<ServicioCatalogo>> =
        llamarApi { api.listar().filter { it.activo } }
}

// API EXTERNA (Nager.Date). Está separada de los microservicios propios:
// solo se lee y no se guarda en Room ni se envía a ningún microservicio.
class FeriadoRepository(private val api: FeriadosApiService) {

    suspend fun proximosFeriados(): Result<List<Feriado>> =
        llamarApi { api.proximosFeriados("CL") }
}
