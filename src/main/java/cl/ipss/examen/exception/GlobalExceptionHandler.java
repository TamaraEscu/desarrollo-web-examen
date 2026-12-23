package cl.ipss.examen.exception;

import cl.ipss.examen.dto.ErrorResponseDTO;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejador global de excepciones REST que garantiza respuestas JSON consistentes
 * con mensajes claros en espanol para validaciones, tipos invalidos, conflictos y 404.
 * Gestiona errores de álbumes, láminas y fotografías.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> manejarValidaciones(MethodArgumentNotValidException ex) {
        Map<String, String> erroresCampos = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            erroresCampos.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación",
                "Revise los campos informados en 'detalles'.",
                erroresCampos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDTO> manejarViolacionRestricciones(ConstraintViolationException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            errores.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage());
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación de restricciones",
                "Los datos ingresados incumplen las restricciones del dominio.",
                errores);
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ResponseEntity<ErrorResponseDTO> manejarErrorTransaccion(TransactionSystemException ex) {
        Throwable causa = ex;
        while (causa != null) {
            if (causa instanceof ConstraintViolationException cve) {
                return manejarViolacionRestricciones(cve);
            }
            causa = causa.getCause();
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación en transacción",
                "Los datos enviados incumplen las reglas de integridad.",
                null);
    }

    @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class})
    public ResponseEntity<ErrorResponseDTO> manejarBadRequest(RuntimeException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Solicitud inválida",
                ex.getMessage(),
                null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Formato JSON o tipo de dato inválido",
                "Verifique la sintaxis JSON, que los campos numéricos reciban números enteros, "
                        + "las fechas usen formato YYYY-MM-DD y los tipos coincidan con los valores permitidos.",
                null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> manejarParametroInvalido(MethodArgumentTypeMismatchException ex) {
        String mensaje = "El parámetro '" + ex.getName() + "' no tiene un formato válido.";
        if (ex.getRequiredType() != null && Number.class.isAssignableFrom(ex.getRequiredType())) {
            mensaje = "El parámetro '" + ex.getName() + "' debe ser un número entero válido.";
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Parámetro inválido",
                mensaje,
                null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDTO> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Parámetro obligatorio faltante",
                "Debe proporcionar el parámetro '" + ex.getParameterName() + "'.",
                null);
    }

    @ExceptionHandler({RecursoNoEncontradoException.class, EntityNotFoundException.class})
    public ResponseEntity<ErrorResponseDTO> manejarNoEncontrado(RuntimeException ex) {
        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Recurso no encontrado",
                ex.getMessage(),
                null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> manejarRutaInexistente(NoResourceFoundException ex) {
        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Ruta no encontrada",
                "La ruta solicitada no existe en la API.",
                null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> manejarMetodoNoSoportado(HttpRequestMethodNotSupportedException ex) {
        return construirRespuesta(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Método HTTP no permitido",
                "El método '" + ex.getMethod() + "' no está soportado para este endpoint.",
                null);
    }

    @ExceptionHandler({ConflictoDatosException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErrorResponseDTO> manejarConflicto(Exception ex) {
        String mensaje = ex instanceof ConflictoDatosException
                ? ex.getMessage()
                : "Los datos entran en conflicto con un registro o restricción existente.";
        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Conflicto de integridad de datos",
                mensaje,
                null);
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponseDTO> fotoGrande() {
        return construirRespuesta(HttpStatus.valueOf(413), "Archivo demasiado grande",
                "El máximo por foto es 5 MB.", null);
    }

    @ExceptionHandler(org.springframework.web.multipart.support.MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponseDTO> parteAusente() {
        return construirRespuesta(HttpStatus.BAD_REQUEST, "Formulario incompleto",
                "Revise los campos datos y foto.", null);
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> formato() {
        return construirRespuesta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formato incorrecto",
                "Envíe datos como application/json.", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> manejarErrorInesperado(Exception ex) {
        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                "No fue posible procesar la solicitud. Intente nuevamente.",
                null);
    }

    private ResponseEntity<ErrorResponseDTO> construirRespuesta(
            HttpStatus status,
            String error,
            String mensaje,
            Map<String, String> detalles) {

        Map<String, String> detallesLimpios = (detalles == null || detalles.isEmpty()) ? null : detalles;
        ErrorResponseDTO cuerpo = new ErrorResponseDTO(
                LocalDateTime.now(),
                status.value(),
                error,
                mensaje,
                detallesLimpios);
        return ResponseEntity.status(status).body(cuerpo);
    }
}
