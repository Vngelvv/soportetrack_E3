package cl.duoc.soportetrack.model

// ===================================================================
//  POO: clases, herencia y polimorfismo de los perfiles de usuario
// ===================================================================
//
//              Rol (abstracta)
//         /       |          \
//  RolCliente  RolTecnico  RolCoordinador (open)
//                                |
//                         RolAdministrador
//
// Cada rol sobrescribe (override) lo que puede ver y hacer. El resto de la app
// pregunta usuario.rol().algo() sin usar if por perfil: eso es polimorfismo.

abstract class Rol(val nombre: String) {

    // Qué solicitudes ve este rol
    abstract fun solicitudesVisibles(todas: List<SolicitudEntity>, usuario: Usuario): List<SolicitudEntity>

    // Texto que se muestra en la pantalla de inicio
    abstract fun descripcion(): String

    open fun puedeCrearSolicitudes(): Boolean = false

    // Coordinador y administrador gestionan solicitudes de todos los clientes
    open fun esGestor(): Boolean = false

    open fun puedeVerResumen(): Boolean = false

    open fun puedeGestionarUsuarios(): Boolean = false

    open fun puedeEliminarSolicitudes(): Boolean = false
}

class RolCliente : Rol(Perfiles.CLIENTE) {
    override fun solicitudesVisibles(todas: List<SolicitudEntity>, usuario: Usuario): List<SolicitudEntity> {
        return todas.filter { it.clienteCorreo == usuario.correo }
    }

    override fun descripcion(): String = "Registra solicitudes y revisa su avance"

    override fun puedeCrearSolicitudes(): Boolean = true
}

class RolTecnico : Rol(Perfiles.TECNICO) {
    override fun solicitudesVisibles(todas: List<SolicitudEntity>, usuario: Usuario): List<SolicitudEntity> {
        return todas.filter { it.responsableCorreo == usuario.correo }
    }

    override fun descripcion(): String = "Atiende las solicitudes que tiene asignadas"
}

open class RolCoordinador(nombre: String = Perfiles.COORDINADOR) : Rol(nombre) {
    override fun solicitudesVisibles(todas: List<SolicitudEntity>, usuario: Usuario): List<SolicitudEntity> {
        return todas
    }

    override fun descripcion(): String = "Revisa, clasifica, prioriza y asigna solicitudes"

    override fun esGestor(): Boolean = true

    override fun puedeVerResumen(): Boolean = true
}

// Herencia de segundo nivel: el administrador hace todo lo del coordinador y además
// gestiona usuarios y elimina solicitudes terminadas
class RolAdministrador : RolCoordinador(Perfiles.ADMINISTRADOR) {
    override fun descripcion(): String = "Gestiona usuarios y supervisa toda la operación"

    override fun puedeGestionarUsuarios(): Boolean = true

    override fun puedeEliminarSolicitudes(): Boolean = true
}

// Fábrica: convierte el texto del perfil en el objeto Rol correspondiente.
// Un perfil desconocido recibe el rol con menos privilegios.
fun rolDe(perfil: String): Rol {
    return when (perfil) {
        Perfiles.ADMINISTRADOR -> RolAdministrador()
        Perfiles.COORDINADOR -> RolCoordinador()
        Perfiles.TECNICO -> RolTecnico()
        else -> RolCliente()
    }
}
