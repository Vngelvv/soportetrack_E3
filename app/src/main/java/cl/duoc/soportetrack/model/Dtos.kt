package cl.duoc.soportetrack.model

import java.text.SimpleDateFormat
import java.util.Locale

// ===================================================================
//  Objetos que viajan en formato JSON entre la app y las APIs (DTO)
//  Todos los campos tienen valor por defecto para que Gson los pueda crear.
// ===================================================================

// ----- ms-usuarios -----
data class LoginRequest(val correo: String = "", val clave: String = "")

data class RecuperarRequest(val correo: String = "")

data class RestablecerRequest(val correo: String = "", val codigo: String = "", val nuevaClave: String = "")

// Respuesta genérica {"mensaje": "...", "codigo": "..."}
data class MensajeRespuesta(val mensaje: String = "", val codigo: String = "")

// ----- ms-catalogo -----
data class ServicioCatalogo(
    val id: Int = 0,
    val nombre: String = "",
    val categoria: String = "",
    val descripcion: String = "",
    val activo: Boolean = true
)

// ----- API externa Nager.Date -----
// Ejemplo: {"date":"2026-12-25","localName":"Navidad","name":"Christmas Day", ...}
data class Feriado(
    val date: String = "",
    val localName: String = "",
    val name: String = ""
)

// "2026-12-25" -> "25/12/2026". Si el texto no es una fecha válida se devuelve tal cual.
fun formatearFechaFeriado(fecha: String): String {
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        entrada.isLenient = false
        val salida = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        salida.format(entrada.parse(fecha)!!)
    } catch (e: Exception) {
        fecha
    }
}

// ----- ms-solicitudes -----
// Misma información que SolicitudEntity (Room). El id lo asigna el microservicio.
data class SolicitudDto(
    val id: Int = 0,
    val codigo: String = "",
    val clienteCorreo: String = "",
    val clienteNombre: String = "",
    val empresa: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val prioridad: String = "",
    val servicio: String = "",
    val sitioWeb: String = "",
    val estado: String = Estados.RECIBIDA,
    val responsableCorreo: String = "",
    val responsableNombre: String = "",
    val fechaCreacion: Long = 0L,
    val fechaActualizacion: Long = 0L,
    val fechaResolucion: Long = 0L,
    val solucion: String = "",
    val confirmacionCierre: Boolean = false,
    val motivoCancelacion: String = ""
)

// Conversión servidor -> base local (Room)
fun SolicitudDto.aEntidad(): SolicitudEntity {
    return SolicitudEntity(
        id = id,
        codigo = codigo,
        clienteCorreo = clienteCorreo,
        clienteNombre = clienteNombre,
        empresa = empresa,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        servicio = servicio,
        sitioWeb = sitioWeb,
        estado = estado,
        responsableCorreo = responsableCorreo,
        responsableNombre = responsableNombre,
        fechaCreacion = fechaCreacion,
        fechaActualizacion = fechaActualizacion,
        fechaResolucion = fechaResolucion,
        solucion = solucion,
        confirmacionCierre = confirmacionCierre,
        motivoCancelacion = motivoCancelacion
    )
}

// Conversión base local (Room) -> servidor
fun SolicitudEntity.aDto(): SolicitudDto {
    return SolicitudDto(
        id = id,
        codigo = codigo,
        clienteCorreo = clienteCorreo,
        clienteNombre = clienteNombre,
        empresa = empresa,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        servicio = servicio,
        sitioWeb = sitioWeb,
        estado = estado,
        responsableCorreo = responsableCorreo,
        responsableNombre = responsableNombre,
        fechaCreacion = fechaCreacion,
        fechaActualizacion = fechaActualizacion,
        fechaResolucion = fechaResolucion,
        solucion = solucion,
        confirmacionCierre = confirmacionCierre,
        motivoCancelacion = motivoCancelacion
    )
}
