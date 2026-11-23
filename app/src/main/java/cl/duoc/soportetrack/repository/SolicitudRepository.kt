package cl.duoc.soportetrack.repository

import cl.duoc.soportetrack.model.AvisoEntity
import cl.duoc.soportetrack.model.CambioSolicitud
import cl.duoc.soportetrack.model.EvidenciaEntity
import cl.duoc.soportetrack.model.HistorialEntity
import cl.duoc.soportetrack.model.NuevaSolicitudUiState
import cl.duoc.soportetrack.model.SolicitudDao
import cl.duoc.soportetrack.model.SolicitudEntity
import cl.duoc.soportetrack.model.Usuario
import cl.duoc.soportetrack.model.crearSolicitud
import cl.duoc.soportetrack.model.eventoDatoPrueba
import cl.duoc.soportetrack.model.generarCodigo
import cl.duoc.soportetrack.model.registroCreacion
import cl.duoc.soportetrack.model.solicitudesDePrueba
import kotlinx.coroutines.flow.Flow

// Único punto de acceso a los datos (patrón Repository de la guía de pruebas unitarias).
// Los ViewModel reciben este repositorio, lo que permite reemplazarlo por un mock en las pruebas.
class SolicitudRepository(private val dao: SolicitudDao) {

    fun obtenerSolicitudes(): Flow<List<SolicitudEntity>> = dao.obtenerSolicitudes()

    fun obtenerHistorial(): Flow<List<HistorialEntity>> = dao.obtenerHistorial()

    fun obtenerEvidencias(): Flow<List<EvidenciaEntity>> = dao.obtenerEvidencias()

    fun obtenerAvisos(): Flow<List<AvisoEntity>> = dao.obtenerAvisos()

    // Guarda una solicitud nueva con su historial, evidencia y aviso. Devuelve la solicitud con su id.
    suspend fun registrarSolicitud(
        formulario: NuevaSolicitudUiState,
        cliente: Usuario,
        ahora: Long
    ): SolicitudEntity {
        val codigo = generarCodigo(dao.obtenerUltimoId())
        val nueva = crearSolicitud(formulario, cliente, codigo, ahora)
        val id = dao.insertarSolicitud(nueva).toInt()
        val registro = registroCreacion(nueva.copy(id = id), cliente, formulario.evidencia, ahora)
        guardarRegistros(registro)
        return registro.solicitud
    }

    // Guarda el resultado de una acción (cambio de estado, prioridad, responsable, comentario...)
    suspend fun guardarCambio(cambio: CambioSolicitud) {
        dao.actualizarSolicitud(cambio.solicitud)
        guardarRegistros(cambio)
    }

    // Datos simulados de respaldo: solo si la base está vacía
    suspend fun cargarDatosDePrueba(ahora: Long) {
        if (dao.contarSolicitudes() == 0) {
            solicitudesDePrueba(ahora).forEach { s ->
                val id = dao.insertarSolicitud(s).toInt()
                dao.insertarHistorial(eventoDatoPrueba(s.copy(id = id)))
            }
        }
    }

    private suspend fun guardarRegistros(cambio: CambioSolicitud) {
        dao.insertarHistorial(cambio.evento)
        cambio.evidencia?.let { dao.insertarEvidencia(it) }
        cambio.avisos.forEach { dao.insertarAviso(it) }
    }
}
