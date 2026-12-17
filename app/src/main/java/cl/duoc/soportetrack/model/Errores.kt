package cl.duoc.soportetrack.model

// ===== Excepciones propias de la app (herencia) =====
// Todas heredan de SoporteTrackException, así la pantalla puede mostrar e.message
// sin importar cuál ocurrió.

open class SoporteTrackException(mensaje: String) : Exception(mensaje)

// El microservicio no responde (apagado, sin red, IP incorrecta)
class SinConexionException :
    SoporteTrackException("No se pudo conectar con el servidor. Revisa que los microservicios estén encendidos")

// El microservicio respondió con un código de error HTTP
class ErrorServidorException(val codigo: Int, mensaje: String) : SoporteTrackException(mensaje)
