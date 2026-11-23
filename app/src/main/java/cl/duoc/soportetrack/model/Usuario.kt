package cl.duoc.soportetrack.model

// Usuario ficticio (sección 3.2: identificador, nombre, correo, perfil, empresa, estado de la cuenta)
data class Usuario(
    val id: Int,
    val nombre: String,
    val correo: String,
    val clave: String,
    val perfil: String,
    val empresa: String,
    val activo: Boolean = true
)

// Cuentas de prueba: todos los datos son ficticios
object DatosFicticios {
    val usuarios = listOf(
        Usuario(1, "Camila Cliente", "cliente1@demo.test", "demo123", Perfiles.CLIENTE, "Panadería Ficticia SpA"),
        Usuario(2, "Diego Cliente", "cliente2@demo.test", "demo123", Perfiles.CLIENTE, "Ferretería Demo Ltda."),
        Usuario(3, "Ana Coordinadora", "admin@demo.test", "demo123", Perfiles.ADMINISTRADOR, "SoporteTrack"),
        Usuario(4, "Tomás Técnico", "tecnico1@demo.test", "demo123", Perfiles.TECNICO, "SoporteTrack"),
        Usuario(5, "Sofía Técnica", "tecnico2@demo.test", "demo123", Perfiles.TECNICO, "SoporteTrack")
    )

    fun tecnicos(): List<Usuario> = usuarios.filter { it.perfil == Perfiles.TECNICO }

    fun clientes(): List<Usuario> = usuarios.filter { it.perfil == Perfiles.CLIENTE }
}
