package cl.duoc.soportetrack.model

// ===== Catálogos del caso (sección 3.2) =====
// Se usan objetos con listas de texto (patrón object de las guías) para guardarlos
// directamente como columnas String en Room.

// 4 perfiles con privilegios diferenciados (ver Roles.kt)
object Perfiles {
    val CLIENTE = "Cliente"
    val TECNICO = "Técnico"
    val COORDINADOR = "Coordinador"
    val ADMINISTRADOR = "Administrador"

    // Destinatario de avisos dirigidos a coordinadores y administradores
    val GESTION = "Gestión"

    val todos = listOf(CLIENTE, TECNICO, COORDINADOR, ADMINISTRADOR)
}

object Estados {
    val RECIBIDA = "Recibida"
    val EN_REVISION = "En revisión"
    val PENDIENTE_INFO = "Pendiente de información"
    val ASIGNADA = "Asignada"
    val EN_PROCESO = "En proceso"
    val RESUELTA = "Resuelta"
    val CERRADA = "Cerrada"
    val CANCELADA = "Cancelada"

    val todos = listOf(
        RECIBIDA, EN_REVISION, PENDIENTE_INFO, ASIGNADA,
        EN_PROCESO, RESUELTA, CERRADA, CANCELADA
    )

    // Estados en los que la solicitud todavía se está atendiendo
    val activos = listOf(RECIBIDA, EN_REVISION, PENDIENTE_INFO, ASIGNADA, EN_PROCESO)
}

object Categorias {
    val todas = listOf(
        "Desarrollo web",
        "Mantenimiento web",
        "Incidente técnico",
        "Hosting",
        "Soporte de correo",
        "Marketing digital",
        "Solicitud de cambio",
        "Consulta",
        "Acceso o configuración",
        "Otro requerimiento"
    )
}

object Prioridades {
    val BAJA = "Baja"
    val MEDIA = "Media"
    val ALTA = "Alta"
    val URGENTE = "Urgente"

    val todas = listOf(BAJA, MEDIA, ALTA, URGENTE)

    // Plazo de atención (horas) usado para detectar solicitudes atrasadas.
    // Sin prioridad definida se usa el plazo de "Media".
    fun plazoHoras(prioridad: String): Long {
        return when (prioridad) {
            URGENTE -> 4L
            ALTA -> 24L
            BAJA -> 72L
            else -> 48L
        }
    }
}

// Respaldo local del catálogo: se usa solo si el microservicio de catálogo no responde
object Servicios {
    val todos = listOf(
        "Mantenimiento web",
        "Soporte de correo",
        "Hosting",
        "Desarrollo web",
        "Tienda en línea",
        "Marketing digital"
    )
}

// Valor que representa "sin filtro" en las pantallas de listado
val TODOS = "Todos"

// ===== Evidencias =====
// Puede ser un archivo ficticio de la lista o una foto real (cámara / galería).
// uri = ruta de la foto guardada en el teléfono ("" para los archivos ficticios).
data class EvidenciaFicticia(
    val nombre: String,
    val tipo: String,
    val tamanoKb: Int,
    val uri: String = ""
)

object EvidenciasFicticias {
    val formatosPermitidos = listOf("png", "jpg", "pdf")
    val tamanoMaximoKb = 5120 // 5 MB

    val todas = listOf(
        EvidenciaFicticia("captura_error_sitio.png", "png", 240),
        EvidenciaFicticia("foto_pantalla_correo.jpg", "jpg", 410),
        EvidenciaFicticia("informe_incidente.pdf", "pdf", 850),
        EvidenciaFicticia("video_falla.mp4", "mp4", 12000),      // formato no permitido
        EvidenciaFicticia("manual_completo.pdf", "pdf", 9800)    // supera el tamaño máximo
    )

    fun buscar(nombre: String): EvidenciaFicticia? = todas.find { it.nombre == nombre }
}
