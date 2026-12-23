package cl.ipss.examen.exception;

/**
 * Excepcion para datos o reglas de negocio invalidas (HTTP 400 Bad Request).
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String mensaje) {
        super(mensaje);
    }
}
