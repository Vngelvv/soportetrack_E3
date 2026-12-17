package cl.duoc.soportetrack.usuarios.exception;

// Credenciales incorrectas o cuenta desactivada (responde 401)
public class NoAutorizadoException extends RuntimeException {
    public NoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}
