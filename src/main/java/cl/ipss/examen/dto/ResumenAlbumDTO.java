package cl.ipss.examen.dto;

/**
 * DTO de salida consolidado con metricas de avance de coleccion para un album
 * ({@code GET /api/albumes/{albumId}/laminas/resumen}).
 */
public record ResumenAlbumDTO(
        Long albumId,
        String nombreAlbum,
        Integer totalLaminas,
        long laminasRegistradas,
        long obtenidasDistintas,
        long faltantesRegistradas,
        int numerosNoRegistrados,
        long totalFaltantes,
        long cantidadLaminasRepetidas,
        long totalCopiasExtra,
        double porcentajeCompletitud
) {
}
