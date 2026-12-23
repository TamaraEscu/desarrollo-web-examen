package cl.ipss.examen;

import cl.ipss.examen.model.Album;
import cl.ipss.examen.model.Lamina;
import cl.ipss.examen.model.enums.TipoLamina;
import cl.ipss.examen.repository.AlbumRepository;
import cl.ipss.examen.repository.LaminaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de persistencia y consultas derivadas de {@link LaminaRepository}
 * para garantizar la base de datos que consumira Parte B.
 */
@SpringBootTest
@ActiveProfiles("test")
class LaminaRepositoryTest {

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    private Album album;

    @BeforeEach
    void prepararDatos() {
        laminaRepository.deleteAll();
        albumRepository.deleteAll();

        Album nuevo = new Album();
        nuevo.setNombre("Album Test Laminas");
        nuevo.setFechaLanzamiento(LocalDate.of(2026, 5, 1));
        nuevo.setTotalLaminas(10);
        album = albumRepository.saveAndFlush(nuevo);
    }

    @Test
    void consultasDerivadasParaParteBFuncionanCorrectamente() {
        Lamina l3 = guardar(3, "Estadio Nacional", TipoLamina.ESPECIAL, 0, null);
        Lamina l1 = guardar(1, "Escudo", TipoLamina.BRILLANTE, 1, "https://ejemplo.cl/1.png");
        Lamina l7 = guardar(7, "Capitan", TipoLamina.DORADA, 4, null);

        List<Lamina> ordenadas = laminaRepository.findByAlbum_IdOrderByNumeroAsc(album.getId());
        assertEquals(List.of(1, 3, 7), ordenadas.stream().map(Lamina::getNumero).toList());

        assertTrue(laminaRepository.findByIdAndAlbum_Id(l1.getId(), album.getId()).isPresent());
        assertTrue(laminaRepository.findByAlbum_IdAndNumero(album.getId(), 3).isPresent());
        assertTrue(laminaRepository.existsByAlbum_IdAndNumero(album.getId(), 7));
        assertFalse(laminaRepository.existsByAlbum_IdAndNumeroAndIdNot(album.getId(), 7, l7.getId()));
        assertTrue(laminaRepository.existsByAlbum_IdAndNumeroAndIdNot(album.getId(), 7, l1.getId()));

        List<Lamina> faltantes = laminaRepository.findByAlbum_IdAndCantidadOrderByNumeroAsc(album.getId(), 0);
        assertEquals(1, faltantes.size());
        assertEquals(l3.getNumero(), faltantes.get(0).getNumero());

        List<Lamina> repetidas = laminaRepository.findByAlbum_IdAndCantidadGreaterThanOrderByNumeroAsc(album.getId(), 1);
        assertEquals(1, repetidas.size());
        assertEquals(l7.getNumero(), repetidas.get(0).getNumero());
        assertEquals(3, repetidas.get(0).getCantidad() - 1);

        assertEquals(7, laminaRepository.findFirstByAlbum_IdOrderByNumeroDesc(album.getId()).orElseThrow().getNumero());
        assertEquals(3, laminaRepository.countByAlbum_Id(album.getId()));
        assertEquals(1, laminaRepository.countByAlbum_IdAndCantidadGreaterThan(album.getId(), 1));
    }

    @Test
    void restriccionUnicaAlbumNumeroRechazaDuplicados() {
        guardar(5, "Original", TipoLamina.NORMAL, 1, null);

        Lamina duplicada = new Lamina();
        duplicada.setAlbum(album);
        duplicada.setNumero(5);
        duplicada.setNombre("Duplicada");
        duplicada.setTipo(TipoLamina.ESPECIAL);
        duplicada.setCantidad(2);

        assertThrows(DataIntegrityViolationException.class, () -> laminaRepository.saveAndFlush(duplicada));
    }

    private Lamina guardar(int numero, String nombre, TipoLamina tipo, int cantidad, String fotoUrl) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setNumero(numero);
        lamina.setNombre(nombre);
        lamina.setTipo(tipo);
        lamina.setCantidad(cantidad);
        lamina.setFotoUrl(fotoUrl);
        return laminaRepository.saveAndFlush(lamina);
    }
}
