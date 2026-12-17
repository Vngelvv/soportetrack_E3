package cl.duoc.soportetrack.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// ===== Tablas de Room (guía "Persistencia local con Room") =====
// Las fechas se guardan como milisegundos (Long). 0 significa "sin fecha".
//
// Almacenamiento LOCAL vs EXTERNO:
//  - solicitudes: la fuente oficial es ms-solicitudes; Room guarda una COPIA (caché)
//    para mostrar la lista sin conexión. El id es el mismo que asigna el microservicio.
//  - historial, evidencias (fotos) y avisos: solo viven en el teléfono (Room + archivos).

@Entity(tableName = "solicitudes")
data class SolicitudEntity(
    @PrimaryKey val id: Int = 0,
    val codigo: String,
    val clienteCorreo: String,
    val clienteNombre: String,
    val empresa: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val prioridad: String = "",          // "" = sin definir
    val servicio: String,
    val sitioWeb: String = "",
    val estado: String = Estados.RECIBIDA,
    val responsableCorreo: String = "",  // "" = sin asignar
    val responsableNombre: String = "",
    val fechaCreacion: Long,
    val fechaActualizacion: Long,
    val fechaResolucion: Long = 0L,
    val solucion: String = "",
    val confirmacionCierre: Boolean = false,
    val motivoCancelacion: String = ""
)

@Entity(tableName = "historial")
data class HistorialEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val solicitudId: Int,
    val estadoAnterior: String,
    val estadoNuevo: String,
    val accion: String,
    val comentario: String = "",
    val perfil: String,
    val usuarioNombre: String,
    val fecha: Long,
    val evidencia: String = "",
    val visibleCliente: Boolean = true   // false = comentario interno
)

@Entity(tableName = "evidencias")
data class EvidenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val solicitudId: Int,
    val nombreArchivo: String,
    val tipo: String,
    val tamanoKb: Int,
    val fecha: Long,
    val usuarioNombre: String,
    val descripcion: String = "",
    val estadoRevision: String = "Pendiente de revisión",
    val uri: String = ""   // foto real guardada en el teléfono ("" = archivo ficticio)
)

// Aviso simulado. destinatario = correo de un usuario o "Gestión" (coordinadores y administradores)
@Entity(tableName = "avisos")
data class AvisoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val destinatario: String,
    val codigoSolicitud: String,
    val mensaje: String,
    val fecha: Long
)
