package cl.ipss.examen.service;

import cl.ipss.examen.dto.AlbumRequestDTO;
import cl.ipss.examen.dto.AlbumResponseDTO;
import cl.ipss.examen.exception.ConflictoDatosException;
import cl.ipss.examen.exception.RecursoNoEncontradoException;
import cl.ipss.examen.model.Album;
import cl.ipss.examen.repository.AlbumRepository;
import cl.ipss.examen.repository.LaminaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio transaccional para la gestion CRUD de albumes.
 * LaminaService reutiliza {@link #buscarEntidad(Long)} desde LaminaService.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlbumService {

    private final AuditoriaService auditoria;
    private final FotoService fotos;
    private final AlbumRepository albumRepository;
    private final LaminaRepository laminaRepository;

    public List<AlbumResponseDTO> listar() {
        return albumRepository.findAllByOrderByIdAsc()
                .stream()
                .map(this::aRespuesta)
                .toList();
    }

    public AlbumResponseDTO buscar(Long id) {
        return aRespuesta(buscarEntidad(id));
    }

    /**
     * Obtiene la entidad JPA del album o lanza 404 si no existe.
     * Comprueba la existencia del álbum antes de operar con sus láminas.
     */
    public Album buscarEntidad(Long id) {
        return albumRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el álbum con ID " + id + "."));
    }

    @Transactional(rollbackFor = Exception.class)
    public AlbumResponseDTO crear(AlbumRequestDTO datos) {
        String nombreLimpio = datos.getNombre().strip();
        if (albumRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new ConflictoDatosException("Ya existe un álbum con el nombre '" + nombreLimpio + "'.");
        }

        Album album = new Album();
        aplicarDatos(album, datos, nombreLimpio);
        Album guardado = albumRepository.saveAndFlush(album);
        var respuesta = aRespuesta(guardado);
        auditoria.album(null, respuesta);
        return respuesta;
    }

    @Transactional(rollbackFor = Exception.class)
    public AlbumResponseDTO actualizar(Long id, AlbumRequestDTO datos) {
        Album existente = buscarEntidad(id);
        String nombreLimpio = datos.getNombre().strip();
        if (albumRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id)) {
            throw new ConflictoDatosException("Ya existe otro álbum con el nombre '" + nombreLimpio + "'.");
        }

        laminaRepository.findFirstByAlbum_IdOrderByNumeroDesc(id)
                .filter(ultima -> datos.getTotalLaminas() < ultima.getNumero())
                .ifPresent(ultima -> {
                    throw new ConflictoDatosException(
                            "No es posible reducir totalLaminas a " + datos.getTotalLaminas()
                                    + " porque ya existe la lámina número " + ultima.getNumero() + ".");
                });

        var antes = aRespuesta(existente);
        aplicarDatos(existente, datos, nombreLimpio);
        Album actualizado = albumRepository.saveAndFlush(existente);
        var respuesta = aRespuesta(actualizado);
        auditoria.album(antes, respuesta);
        return respuesta;
    }

    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long id) {
        Album existente = buscarEntidad(id);
        var laminas = laminaRepository.findByAlbum_IdOrderByNumeroAsc(id);
        var antes = aRespuesta(existente);
        laminas.forEach(lamina -> {
            auditoria.lamina(LaminaService.aRespuesta(lamina), null);
            fotos.retirar(lamina.getFotoUrl());
        });
        auditoria.album(antes, null);
        laminaRepository.deleteAll(laminas);
        albumRepository.delete(existente);
    }

    private void aplicarDatos(Album destino, AlbumRequestDTO origen, String nombreLimpio) {
        destino.setNombre(nombreLimpio);
        destino.setDescripcion(normalizarOpcional(origen.getDescripcion()));
        destino.setEditorial(normalizarOpcional(origen.getEditorial()));
        destino.setImagenUrl(normalizarOpcional(origen.getImagenUrl()));
        destino.setFechaLanzamiento(origen.getFechaLanzamiento());
        destino.setTotalLaminas(origen.getTotalLaminas());
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.strip();
    }

    private AlbumResponseDTO aRespuesta(Album album) {
        long laminasRegistradas = laminaRepository.countByAlbum_Id(album.getId());
        return new AlbumResponseDTO(
                album.getId(),
                album.getNombre(),
                album.getDescripcion(),
                album.getEditorial(),
                album.getImagenUrl(),
                album.getFechaLanzamiento(),
                album.getTotalLaminas(),
                laminasRegistradas,
                album.getCreadoEn(),
                album.getActualizadoEn()
        );
    }
}
