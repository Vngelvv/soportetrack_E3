package cl.duoc.soportetrack.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// DAO: reúne las instrucciones para guardar y consultar datos
@Dao
interface SolicitudDao {

    // ----- Solicitudes -----
    @Insert
    suspend fun insertarSolicitud(solicitud: SolicitudEntity): Long

    @Update
    suspend fun actualizarSolicitud(solicitud: SolicitudEntity)

    @Query("SELECT * FROM solicitudes ORDER BY fechaActualizacion DESC")
    fun obtenerSolicitudes(): Flow<List<SolicitudEntity>>

    @Query("SELECT MAX(id) FROM solicitudes")
    suspend fun obtenerUltimoId(): Int?

    @Query("SELECT COUNT(*) FROM solicitudes")
    suspend fun contarSolicitudes(): Int

    // ----- Historial -----
    @Insert
    suspend fun insertarHistorial(evento: HistorialEntity)

    @Query("SELECT * FROM historial ORDER BY fecha ASC, id ASC")
    fun obtenerHistorial(): Flow<List<HistorialEntity>>

    // ----- Evidencias -----
    @Insert
    suspend fun insertarEvidencia(evidencia: EvidenciaEntity)

    @Query("SELECT * FROM evidencias ORDER BY fecha ASC")
    fun obtenerEvidencias(): Flow<List<EvidenciaEntity>>

    // ----- Avisos simulados -----
    @Insert
    suspend fun insertarAviso(aviso: AvisoEntity)

    @Query("SELECT * FROM avisos ORDER BY fecha DESC, id DESC")
    fun obtenerAvisos(): Flow<List<AvisoEntity>>
}
