package cl.ipss.examen.repository;

import cl.ipss.examen.model.Lamina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la entidad {@link Lamina}.
 * Incluye las consultas derivadas necesarias para que Parte B implemente CRUD,
 * carga por lote, faltantes, repetidas y resumen sin modificar el modelo.
 */
@Repository
public interface LaminaRepository extends JpaRepository<Lamina, Long> {

    List<Lamina> findByAlbum_IdOrderByNumeroAsc(Long albumId);

    Optional<Lamina> findByIdAndAlbum_Id(Long id, Long albumId);

    Optional<Lamina> findByAlbum_IdAndNumero(Long albumId, Integer numero);

    Optional<Lamina> findFirstByAlbum_IdOrderByNumeroDesc(Long albumId);

    boolean existsByAlbum_IdAndNumero(Long albumId, Integer numero);

    boolean existsByAlbum_IdAndNumeroAndIdNot(Long albumId, Integer numero, Long id);

    /**
     * Laminas registradas con cantidad exacta (ej. {@code cantidad = 0} para faltantes registradas).
     */
    List<Lamina> findByAlbum_IdAndCantidadOrderByNumeroAsc(Long albumId, Integer cantidad);

    /**
     * Laminas con cantidad mayor al umbral (ej. {@code cantidad > 1} para repetidas).
     */
    List<Lamina> findByAlbum_IdAndCantidadGreaterThanOrderByNumeroAsc(Long albumId, Integer cantidad);

    long countByAlbum_Id(Long albumId);

    long countByAlbum_IdAndCantidadGreaterThan(Long albumId, Integer cantidad);

    void deleteByAlbum_Id(Long albumId);
}
