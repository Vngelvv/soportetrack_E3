package cl.duoc.soportetrack.solicitudes.exception;

// Se lanza cuando el id o código buscado no existe (responde 404)
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
