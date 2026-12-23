package cl.ipss.examen.exception;

/**
 * Excepcion para recursos inexistentes (HTTP 404 Not Found).
 */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
