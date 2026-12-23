package cl.ipss.examen.service;

import cl.ipss.examen.dto.FaltantesResponseDTO;
import cl.ipss.examen.dto.LaminaRequestDTO;
import cl.ipss.examen.dto.LaminaResponseDTO;
import cl.ipss.examen.dto.ResumenAlbumDTO;
import cl.ipss.examen.exception.BadRequestException;
import cl.ipss.examen.exception.ConflictoDatosException;
import cl.ipss.examen.exception.RecursoNoEncontradoException;
import cl.ipss.examen.model.Album;
import cl.ipss.examen.model.Lamina;
import cl.ipss.examen.repository.LaminaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.multipart.MultipartFile;
import java.util.Objects;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Servicio transaccional para la gestion CRUD y funcionalidades especiales de laminas
 * dentro de un album: carga por lote atomica, faltantes, repetidas y resumen de avance.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LaminaService {

    private static final String ESTADO_FALTANTE = "FALTANTE";
    private static final String ESTADO_OBTENIDA = "OBTENIDA";
    private static final String ESTADO_REPETIDA = "REPETIDA";

    private final LaminaRepository laminaRepository;
    private final AlbumService albumService;
    private final AuditoriaService auditoria;
    private final FotoService fotos;

    public List<LaminaResponseDTO> listar(Long albumId) {
        albumService.buscarEntidad(albumId);
        return laminaRepository.findByAlbum_IdOrderByNumeroAsc(albumId)
                .stream()
                .map(LaminaService::aRespuesta)
                .toList();
    }

    public LaminaResponseDTO buscar(Long albumId, Long id) {
        albumService.buscarEntidad(albumId);
        return aRespuesta(buscarEntidad(albumId, id));
    }

    @Transactional(rollbackFor = Exception.class)
    public LaminaResponseDTO crear(Long albumId, LaminaRequestDTO datos) {
        return crear(albumId, datos, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public LaminaResponseDTO crear(Long albumId, LaminaRequestDTO datos, MultipartFile foto) {
        Album album = albumService.buscarEntidad(albumId);
        validarNumeroEnRango(album, datos.getNumero());

        if (laminaRepository.existsByAlbum_IdAndNumero(albumId, datos.getNumero())) {
            throw new ConflictoDatosException(
                    "Ya existe la lámina número " + datos.getNumero()
                            + " en el álbum '" + album.getNombre() + "'.");
        }

        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        aplicarDatos(lamina, datos, foto);
        return guardarConHistorial(lamina, null);
    }

    private LaminaResponseDTO guardarConHistorial(Lamina lamina, LaminaResponseDTO antes) {
        var respuesta = aRespuesta(laminaRepository.saveAndFlush(lamina));
        auditoria.lamina(antes, respuesta);
        return respuesta;
    }

    @Transactional(rollbackFor = Exception.class)
    public List<LaminaResponseDTO> crearLote(Long albumId, List<LaminaRequestDTO> datos) {
        Album album = albumService.buscarEntidad(albumId);
        Set<Integer> numerosEnLote = new HashSet<>();
        List<Lamina> nuevas = new ArrayList<>(datos.size());

        for (LaminaRequestDTO item : datos) {
            Integer numero = item.getNumero();
            validarNumeroEnRango(album, numero);

            if (!numerosEnLote.add(numero)) {
                throw new ConflictoDatosException(
                        "El número de lámina " + numero + " está repetido dentro del mismo lote.");
            }
            if (laminaRepository.existsByAlbum_IdAndNumero(albumId, numero)) {
                throw new ConflictoDatosException(
                        "Ya existe la lámina número " + numero
                                + " en el álbum '" + album.getNombre() + "'.");
            }

            Lamina lamina = new Lamina();
            lamina.setAlbum(album);
            aplicarDatos(lamina, item, null);
            nuevas.add(lamina);
        }

        var creadas = laminaRepository.saveAllAndFlush(nuevas).stream().map(LaminaService::aRespuesta).toList();
        creadas.forEach(dto -> auditoria.lamina(null, dto));
        return creadas;
    }

    @Transactional(rollbackFor = Exception.class)
    public LaminaResponseDTO actualizar(Long albumId, Long id, LaminaRequestDTO datos) {
        return actualizar(albumId, id, datos, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public LaminaResponseDTO actualizar(Long albumId, Long id, LaminaRequestDTO datos, MultipartFile foto) {
        Album album = albumService.buscarEntidad(albumId);
        Lamina existente = buscarEntidad(albumId, id);
        validarNumeroEnRango(album, datos.getNumero());

        if (laminaRepository.existsByAlbum_IdAndNumeroAndIdNot(albumId, datos.getNumero(), id)) {
            throw new ConflictoDatosException(
                    "Ya existe otra lámina con el número " + datos.getNumero()
                            + " en el álbum '" + album.getNombre() + "'.");
        }

        var antes = aRespuesta(existente);
        aplicarDatos(existente, datos, foto);
        return guardarConHistorial(existente, antes);
    }

    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long albumId, Long id) {
        albumService.buscarEntidad(albumId);
        Lamina existente = buscarEntidad(albumId, id);
        auditoria.lamina(aRespuesta(existente), null);
        fotos.retirar(existente.getFotoUrl());
        laminaRepository.delete(existente);
    }

    public FaltantesResponseDTO faltantes(Long albumId) {
        Album album = albumService.buscarEntidad(albumId);
        List<Lamina> todas = laminaRepository.findByAlbum_IdOrderByNumeroAsc(albumId);

        Set<Integer> numerosRegistrados = new HashSet<>(todas.size());
        List<LaminaResponseDTO> faltantesRegistradas = new ArrayList<>();
        for (Lamina lamina : todas) {
            numerosRegistrados.add(lamina.getNumero());
            if (lamina.getCantidad() == 0) {
                faltantesRegistradas.add(aRespuesta(lamina));
            }
        }

        List<Integer> numerosNoRegistrados = calcularNumerosNoRegistrados(
                album.getTotalLaminas(), numerosRegistrados);
        int totalFaltantes = faltantesRegistradas.size() + numerosNoRegistrados.size();

        return new FaltantesResponseDTO(
                albumId,
                album.getTotalLaminas(),
                faltantesRegistradas,
                numerosNoRegistrados,
                totalFaltantes
        );
    }

    public List<LaminaResponseDTO> repetidos(Long albumId) {
        albumService.buscarEntidad(albumId);
        return laminaRepository.findByAlbum_IdAndCantidadGreaterThanOrderByNumeroAsc(albumId, 1)
                .stream()
                .map(LaminaService::aRespuesta)
                .toList();
    }

    public ResumenAlbumDTO resumen(Long albumId) {
        Album album = albumService.buscarEntidad(albumId);
        List<Lamina> todas = laminaRepository.findByAlbum_IdOrderByNumeroAsc(albumId);

        Set<Integer> numerosRegistrados = new HashSet<>(todas.size());
        long obtenidasDistintas = 0;
        long faltantesRegistradas = 0;
        long cantidadLaminasRepetidas = 0;
        long totalCopiasExtra = 0;

        for (Lamina lamina : todas) {
            numerosRegistrados.add(lamina.getNumero());
            int cantidad = lamina.getCantidad();
            if (cantidad == 0) {
                faltantesRegistradas++;
            } else {
                obtenidasDistintas++;
                if (cantidad > 1) {
                    cantidadLaminasRepetidas++;
                    totalCopiasExtra += (cantidad - 1);
                }
            }
        }

        int numerosNoRegistrados = calcularNumerosNoRegistrados(
                album.getTotalLaminas(), numerosRegistrados).size();
        long totalFaltantes = faltantesRegistradas + numerosNoRegistrados;
        double porcentajeCompletitud = Math.round(
                (obtenidasDistintas * 10000.0) / album.getTotalLaminas()) / 100.0;

        return new ResumenAlbumDTO(
                album.getId(),
                album.getNombre(),
                album.getTotalLaminas(),
                todas.size(),
                obtenidasDistintas,
                faltantesRegistradas,
                numerosNoRegistrados,
                totalFaltantes,
                cantidadLaminasRepetidas,
                totalCopiasExtra,
                porcentajeCompletitud
        );
    }

    private Lamina buscarEntidad(Long albumId, Long id) {
        return laminaRepository.findByIdAndAlbum_Id(id, albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la lámina con ID " + id + " en el álbum " + albumId + "."));
    }

    private void validarNumeroEnRango(Album album, Integer numero) {
        if (numero > album.getTotalLaminas()) {
            throw new BadRequestException(
                    "El número de lámina " + numero + " supera el total del álbum ("
                            + album.getTotalLaminas() + ").");
        }
    }

    private List<Integer> calcularNumerosNoRegistrados(int totalLaminas, Set<Integer> registrados) {
        List<Integer> faltantes = new ArrayList<>();
        for (int numero = 1; numero <= totalLaminas; numero++) {
            if (!registrados.contains(numero)) {
                faltantes.add(numero);
            }
        }
        return faltantes;
    }

    @Transactional
    public LaminaResponseDTO subirFoto(Long albumId, Long id, MultipartFile foto) {
        Lamina lamina = buscarEntidad(albumId, id);
        var antes = aRespuesta(lamina);
        fotos.retirar(lamina.getFotoUrl());
        lamina.setFotoUrl(fotos.guardar(foto));
        return guardarConHistorial(lamina, antes);
    }

    private void aplicarDatos(Lamina destino, LaminaRequestDTO origen, MultipartFile foto) {
        destino.setNumero(origen.getNumero());
        destino.setNombre(origen.getNombre().strip());
        destino.setTipo(origen.getTipo());
        String url = normalizarOpcional(origen.getFotoUrl());
        fotos.validarUrl(url, destino.getFotoUrl());
        if (foto != null) url = fotos.guardar(foto);
        if (!Objects.equals(url, destino.getFotoUrl())) fotos.retirar(destino.getFotoUrl());
        destino.setFotoUrl(url);
        destino.setCantidad(origen.getCantidad());
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.strip();
    }

    static LaminaResponseDTO aRespuesta(Lamina lamina) {
        int cantidad = lamina.getCantidad();
        int repetidas = Math.max(cantidad - 1, 0);
        String estado;
        if (cantidad == 0) {
            estado = ESTADO_FALTANTE;
        } else if (cantidad == 1) {
            estado = ESTADO_OBTENIDA;
        } else {
            estado = ESTADO_REPETIDA;
        }

        return new LaminaResponseDTO(
                lamina.getId(),
                lamina.getAlbum().getId(),
                lamina.getNumero(),
                lamina.getNombre(),
                lamina.getTipo(),
                lamina.getFotoUrl(),
                cantidad,
                repetidas,
                estado,
                lamina.getCreadoEn(),
                lamina.getActualizadoEn()
        );
    }
}
