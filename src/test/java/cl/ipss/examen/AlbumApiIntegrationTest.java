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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AlbumApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @BeforeEach
    void limpiarBase() {
        laminaRepository.deleteAll();
        albumRepository.deleteAll();
    }

    @Test
    void crearListarYBuscarAlbumExitosamente() throws Exception {
        String payload = """
                {
                  "nombre": "  Mundial 2026  ",
                  "descripcion": "Álbum oficial de selecciones",
                  "editorial": "Panini",
                  "imagenUrl": "https://ejemplo.cl/albumes/mundial-2026.png",
                  "fechaLanzamiento": "2026-06-01",
                  "totalLaminas": 100
                }
                """;

        MvcResult creado = mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/albumes/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Mundial 2026"))
                .andExpect(jsonPath("$.editorial").value("Panini"))
                .andExpect(jsonPath("$.totalLaminas").value(100))
                .andExpect(jsonPath("$.laminasRegistradas").value(0))
                .andExpect(jsonPath("$.creadoEn").isNotEmpty())
                .andExpect(jsonPath("$.actualizadoEn").isNotEmpty())
                .andReturn();

        JsonNode nodo = objectMapper.readTree(creado.getResponse().getContentAsString());
        long id = nodo.get("id").asLong();

        mockMvc.perform(get("/api/albumes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/albumes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mundial 2026"));
    }

    @Test
    void crearAlbumConDatosInvalidosRetorna400ConDetalles() throws Exception {
        String payloadInvalido = """
                {
                  "nombre": "   ",
                  "imagenUrl": "ftp://servidor-invalido/foto.png",
                  "fechaLanzamiento": "2099-01-01",
                  "totalLaminas": 0
                }
                """;

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.error").value("Error de validación"))
                .andExpect(jsonPath("$.detalles.nombre").isNotEmpty())
                .andExpect(jsonPath("$.detalles.imagenUrl").isNotEmpty())
                .andExpect(jsonPath("$.detalles.fechaLanzamiento").isNotEmpty())
                .andExpect(jsonPath("$.detalles.totalLaminas").isNotEmpty());
    }

    @Test
    void crearAlbumConTextoODecimalEnCampoNumericoRetorna400() throws Exception {
        String conTexto = """
                {
                  "nombre": "Album Tipo Texto",
                  "fechaLanzamiento": "2026-01-10",
                  "totalLaminas": "cien"
                }
                """;
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conTexto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.error").value("Formato JSON o tipo de dato inválido"));

        String conDecimal = """
                {
                  "nombre": "Album Tipo Decimal",
                  "fechaLanzamiento": "2026-01-10",
                  "totalLaminas": 12.5
                }
                """;
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conDecimal))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.error").value("Formato JSON o tipo de dato inválido"));
    }

    @Test
    void crearAlbumConJsonMalformadoRetorna400() throws Exception {
        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nombre\": \"Incompleto\" "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void crearAlbumDuplicadoRetorna409() throws Exception {
        String payload = """
                {
                  "nombre": "Liga Chilena 2026",
                  "fechaLanzamiento": "2026-03-01",
                  "totalLaminas": 50
                }
                """;

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        String duplicado = """
                {
                  "nombre": "liga chilena 2026",
                  "fechaLanzamiento": "2026-03-02",
                  "totalLaminas": 60
                }
                """;

        mockMvc.perform(post("/api/albumes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));
    }

    @Test
    void actualizarPermiteDescripcionNulaYRechazaReducirTotalBajoLaminaExistente() throws Exception {
        Album album = crearAlbumEnBd("Dragon Ball Z", 30);
        crearLaminaEnBd(album, 25, "Goku SSJ", TipoLamina.DORADA, 2);

        String actualizacionSinOpcionales = """
                {
                  "nombre": "Dragon Ball Z Edicion Clasica",
                  "descripcion": null,
                  "editorial": "   ",
                  "imagenUrl": "",
                  "fechaLanzamiento": "2025-11-15",
                  "totalLaminas": 30
                }
                """;

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacionSinOpcionales))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Dragon Ball Z Edicion Clasica"))
                .andExpect(jsonPath("$.descripcion").value(nullValue()))
                .andExpect(jsonPath("$.editorial").value(nullValue()))
                .andExpect(jsonPath("$.imagenUrl").value(nullValue()))
                .andExpect(jsonPath("$.laminasRegistradas").value(1));

        String reducirInvalido = """
                {
                  "nombre": "Dragon Ball Z Edicion Clasica",
                  "fechaLanzamiento": "2025-11-15",
                  "totalLaminas": 20
                }
                """;

        mockMvc.perform(put("/api/albumes/{id}", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reducirInvalido))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409))
                .andExpect(jsonPath("$.mensaje", containsString("25")));
    }

    @Test
    void erroresDeRutaParametroYMetodoHttp() throws Exception {
        mockMvc.perform(get("/api/albumes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));

        mockMvc.perform(get("/api/albumes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje", containsString("número entero")));

        mockMvc.perform(patch("/api/albumes/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.estado").value(405));
    }

    @Test
    void eliminarAlbumBorraTambienLaminasAsociadas() throws Exception {
        Album album = crearAlbumEnBd("Pokemon Kanto", 151);
        crearLaminaEnBd(album, 1, "Bulbasaur", TipoLamina.NORMAL, 1);
        crearLaminaEnBd(album, 25, "Pikachu", TipoLamina.HOLOGRAFICA, 3);

        mockMvc.perform(delete("/api/albumes/{id}", album.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/albumes/{id}", album.getId()))
                .andExpect(status().isNotFound());

        assertEquals(0, laminaRepository.countByAlbum_Id(album.getId()));
    }

    private Album crearAlbumEnBd(String nombre, int totalLaminas) {
        Album album = new Album();
        album.setNombre(nombre);
        album.setDescripcion("Descripción inicial");
        album.setEditorial("Editorial Demo");
        album.setFechaLanzamiento(LocalDate.of(2026, 1, 15));
        album.setTotalLaminas(totalLaminas);
        return albumRepository.saveAndFlush(album);
    }

    private Lamina crearLaminaEnBd(Album album, int numero, String nombre, TipoLamina tipo, int cantidad) {
        Lamina lamina = new Lamina();
        lamina.setAlbum(album);
        lamina.setNumero(numero);
        lamina.setNombre(nombre);
        lamina.setTipo(tipo);
        lamina.setCantidad(cantidad);
        return laminaRepository.saveAndFlush(lamina);
    }
}
