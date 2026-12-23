package cl.ipss.examen.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO de salida para representar un album sin exponer directamente la entidad JPA.
 */
public record AlbumResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        String editorial,
        String imagenUrl,
        LocalDate fechaLanzamiento,
        Integer totalLaminas,
        long laminasRegistradas,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {
}
