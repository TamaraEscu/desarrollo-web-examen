package cl.ipss.examen.exception;

/**
 * Excepcion para duplicados o conflictos de integridad de datos (HTTP 409 Conflict).
 */
public class ConflictoDatosException extends RuntimeException {
    public ConflictoDatosException(String mensaje) {
        super(mensaje);
    }
}
