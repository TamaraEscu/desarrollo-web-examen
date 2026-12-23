package cl.ipss.examen.repository;

import cl.ipss.examen.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la entidad {@link Album}.
 */
@Repository
public interface AlbumRepository extends JpaRepository<Album, Long> {

    List<Album> findAllByOrderByIdAsc();

    Optional<Album> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
