package cl.ipss.examen.dto;

import cl.ipss.examen.model.enums.TipoLamina;

import java.time.LocalDateTime;

/**
 * DTO de salida para representar una lamina sin exponer directamente la entidad JPA.
 * Incluye los campos calculados {@code repetidas} ({@code max(cantidad - 1, 0)})
 * y {@code estado} ({@code FALTANTE}, {@code OBTENIDA} o {@code REPETIDA}).
 */
public record LaminaResponseDTO(
        Long id,
        Long albumId,
        Integer numero,
        String nombre,
        TipoLamina tipo,
        String fotoUrl,
        Integer cantidad,
        int repetidas,
        String estado,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn
) {
}
