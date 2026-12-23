package cl.ipss.examen.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Respuesta JSON estandarizada para errores de la API REST (sin exponer trazas internas).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseDTO(
        LocalDateTime timestamp,
        int estado,
        String error,
        String mensaje,
        Map<String, String> detalles
) {
}
