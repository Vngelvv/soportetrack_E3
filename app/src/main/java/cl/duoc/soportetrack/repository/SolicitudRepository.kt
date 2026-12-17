package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.AvisoEntity
import cl.duoc.soportetrack.model.CambioSolicitud
import cl.duoc.soportetrack.model.EvidenciaEntity
import cl.duoc.soportetrack.model.HistorialEntity
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.SolicitudDao
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.aDto
import cl.duoc.soportetrack.model.aEntidad
import cl.duoc.soportetrack.model.crearSolicitud
import cl.duoc.soportetrack.model.registroCreacion
import cl.duoc.soportetrack.remote.SolicitudApiService
import cl.duoc.soportetrack.remote.llamarApi
import cl.duoc.soportetrack.remote.verificar
import kotlinx.coroutines.flow.Flow

// Único punto de acceso a los datos de solicitudes. Combina dos fuentes:
//  - api (Retrofit -> ms-solicitudes): datos OFICIALES, compartidos entre todos los usuarios
//  - dao (Room): copia LOCAL para mostrar sin conexión + historial, evidencias y avisos
// Los ViewModel reciben este repositorio, lo que permite reemplazarlo por un mock en las pruebas.
class SolicitudRepository(
    private val dao: SolicitudDao,
    private val api: SolicitudApiService
) {

    // La pantalla siempre lee desde Room (se actualiza sola gracias a Flow)
    fun obtenerSolicitudes(): Flow<List<SolicitudEntity>> = dao.obtenerSolicitudes()

    fun obtenerHistorial(): Flow<List<HistorialEntity>> = dao.obtenerHistorial()

    fun obtenerEvidencias(): Flow<List<EvidenciaEntity>> = dao.obtenerEvidencias()

    fun obtenerAvisos(): Flow<List<AvisoEntity>> = dao.obtenerAvisos()

    // GET al microservicio y copia el resultado en Room.
    // Si falla, Room conserva la última copia y se devuelve el error para avisar en pantalla.
    suspend fun sincronizar(): Result<Int> {
        val resultado = llamarApi { api.listar() }
        resultado.onSuccess { lista ->
            val entidades = lista.map { it.aEntidad() }
            dao.insertarSolicitudes(entidades)
            dao.eliminarExcepto(entidades.map { it.id })
        }
        return resultado.map { it.size }
    }

    // POST al microservicio (asigna id y código) y luego se guarda en Room con su historial
    suspend fun registrarSolicitud(
        formulario: NuevaSolicitudUiState,
        cliente: Usuario,
        ahora: Long
    ): Result<SolicitudEntity> {
        val nueva = crearSolicitud(formulario, cliente, ahora)
        val resultado = llamarApi { api.crear(nueva.aDto()) }

        return resultado.map { dto ->
            val creada = dto.aEntidad()
            dao.insertarSolicitud(creada)
            guardarRegistros(registroCreacion(creada, cliente, formulario.evidencia, ahora))
            creada
        }
    }

    // PUT al microservicio con el cambio (estado, prioridad, responsable...). Si responde bien,
    // se actualiza Room y se guarda el evento en el historial local.
    suspend fun guardarCambio(cambio: CambioSolicitud): Result<Unit> {
        val resultado = llamarApi { api.actualizar(cambio.solicitud.id, cambio.solicitud.aDto()) }

        return resultado.map { dto ->
            dao.insertarSolicitud(dto.aEntidad())
            guardarRegistros(cambio)
        }
    }

    // DELETE al microservicio y luego se borra la copia local
    suspend fun eliminarSolicitud(id: Int): Result<Unit> {
        val resultado = llamarApi { verificar(api.eliminar(id)) }

        return resultado.map {
            dao.eliminarSolicitud(id)
        }
    }

    private suspend fun guardarRegistros(cambio: CambioSolicitud) {
        dao.insertarHistorial(cambio.evento)
        cambio.evidencia?.let { dao.insertarEvidencia(it) }
        cambio.avisos.forEach { dao.insertarAviso(it) }
    }
}
