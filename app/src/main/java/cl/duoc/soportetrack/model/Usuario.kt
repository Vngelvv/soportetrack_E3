package cl.duoc.soportetrack.model

// Usuario (sección 3.2: identificador, nombre, correo, perfil, empresa, estado de la cuenta).
// Todos los campos tienen valor por defecto para que Gson pueda crear el objeto
// desde el JSON del microservicio de usuarios.
data class Usuario(
    val id: Int = 0,
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val perfil: String = Perfiles.CLIENTE,
    val empresa: String = "",
    val telefono: String = "",
    val activo: Boolean = true
) {
    // Polimorfismo: cada perfil entrega un objeto Rol distinto con sus propios privilegios
    fun rol(): Rol = rolDe(perfil)
}

// Cuentas de respaldo (las mismas que carga ms-usuarios). Se usan si el servidor no responde.
object DatosFicticios {
    val usuarios = listOf(
        Usuario(1, "Camila Cliente", "cliente1@demo.test", "demo123", Perfiles.CLIENTE, "Panadería Ficticia SpA"),
        Usuario(2, "Diego Cliente", "cliente2@demo.test", "demo123", Perfiles.CLIENTE, "Ferretería Demo Ltda."),
        Usuario(3, "Ana Coordinadora", "coordinador@demo.test", "demo123", Perfiles.COORDINADOR, "SoporteTrack"),
        Usuario(4, "Andrés Administrador", "admin@demo.test", "demo123", Perfiles.ADMINISTRADOR, "SoporteTrack"),
        Usuario(5, "Tomás Técnico", "tecnico1@demo.test", "demo123", Perfiles.TECNICO, "SoporteTrack"),
        Usuario(6, "Sofía Técnica", "tecnico2@demo.test", "demo123", Perfiles.TECNICO, "SoporteTrack")
    )

    fun tecnicos(): List<Usuario> = usuarios.filter { it.perfil == Perfiles.TECNICO }

    fun clientes(): List<Usuario> = usuarios.filter { it.perfil == Perfiles.CLIENTE }
}
