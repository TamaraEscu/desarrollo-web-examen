package cl.ipss.examen.dto;

import java.util.List;

/**
 * DTO de salida para el endpoint {@code GET /api/albumes/{albumId}/laminas/faltantes}.
 * Combina las laminas registradas con {@code cantidad = 0} y los numeros del rango
 * {@code 1..totalLaminas} que aun no han sido cargados en la base de datos.
 */
public record FaltantesResponseDTO(
        Long albumId,
        Integer totalLaminas,
        List<LaminaResponseDTO> faltantesRegistradas,
        List<Integer> numerosNoRegistrados,
        int totalFaltantes
) {
}
