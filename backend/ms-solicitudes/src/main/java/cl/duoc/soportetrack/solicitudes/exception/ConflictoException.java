package cl.duoc.soportetrack.solicitudes.exception;

// Se lanza cuando el dato ya existe o la operación no es válida (responde 409)
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
