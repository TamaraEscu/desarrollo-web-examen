package cl.ipss.examen;

import cl.ipss.examen.model.Album;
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

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpMethod;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import java.time.LocalDate;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LaminaApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private LaminaRepository laminaRepository;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    private Album album;

    @Test
    void auditaAlbumLoteActualizacionYBorradoEnCascada() throws Exception {
        String base = "/api/albumes";
        String datos = """
                {"nombre":"Historial","fechaLanzamiento":"2020-01-01","totalLaminas":4}
                """;
        var alta = mockMvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content(datos))
                .andExpect(status().isCreated()).andReturn();
        long id = objectMapper.readTree(alta.getResponse().getContentAsByteArray()).get("id").asLong();
        String ruta = base + "/" + id;
        mockMvc.perform(put(ruta).contentType(MediaType.APPLICATION_JSON)
                .content(datos.replace("Historial", "Nueva edición"))).andExpect(status().isOk());
        String lote = """
                {"laminas":[{"numero":1,"nombre":"A","tipo":"NORMAL","cantidad":1},
                            {"numero":2,"nombre":"B","tipo":"DORADA","cantidad":0}]}
                """;
        mockMvc.perform(post(ruta + "/laminas/lote").contentType(MediaType.APPLICATION_JSON).content(lote))
                .andExpect(status().isCreated());
        mockMvc.perform(post(ruta + "/laminas/lote").contentType(MediaType.APPLICATION_JSON).content(lote))
                .andExpect(status().isConflict());
        mockMvc.perform(delete(ruta)).andExpect(status().isNoContent());
        var filas = jdbc.queryForList("SELECT * FROM auditoria WHERE album_id = ? ORDER BY id", id);
        assertEquals(7, filas.size());
        assertEquals("CREAR", filas.get(0).get("operacion"));
        assertEquals("ACTUALIZAR", filas.get(1).get("operacion"));
        assertEquals("Historial", objectMapper.readTree((String) filas.get(1).get("anterior")).get("nombre").asString());
        assertEquals("Nueva edición", objectMapper.readTree((String) filas.get(1).get("nuevo")).get("nombre").asString());
        for (int i = 2; i < 6; i++) {
            assertEquals("LAMINA", filas.get(i).get("entidad"));
            assertEquals(i < 4 ? "CREAR" : "ELIMINAR", filas.get(i).get("operacion"));
        }
        assertEquals("ALBUM", filas.get(6).get("entidad"));
        assertEquals("ELIMINAR", filas.get(6).get("operacion"));
        org.junit.jupiter.api.Assertions.assertNull(filas.get(6).get("nuevo"));
    }

    @Test
    void revierteHistorialAlCancelarLaTransaccion() {
        var transaccion = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        String consulta = "SELECT COUNT(*) FROM auditoria WHERE album_id = ?";
        transaccion.executeWithoutResult(tx -> {
            albumService.eliminar(album.getId());
            assertEquals(1, jdbc.queryForObject(consulta, Integer.class, album.getId()));
            tx.setRollbackOnly();
        });
        assertEquals(0, jdbc.queryForObject(consulta, Integer.class, album.getId()));
        org.junit.jupiter.api.Assertions.assertTrue(albumRepository.existsById(album.getId()));
    }

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transactionManager;
    @Autowired
    private cl.ipss.examen.service.AlbumService albumService;

    @Test
    void cicloDeFotosYDescarga() throws Exception {
        String ruta = "/api/albumes/" + album.getId() + "/laminas";
        var datos = new MockMultipartFile("datos", "", "application/json",
                """
                {"numero":1,"nombre":"Balón","tipo":"NORMAL","cantidad":1}
                """.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", bytes);
        var foto = new MockMultipartFile("foto", "balon.png", "image/png", bytes.toByteArray());
        var creada = mockMvc.perform(multipart(ruta).file(datos).file(foto))
                .andExpect(status().isCreated()).andReturn();
        var json = objectMapper.readTree(creada.getResponse().getContentAsByteArray());
        String url = json.get("fotoUrl").asString();
        String recurso = ruta + "/" + json.get("id").asLong();
        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(bytes.toByteArray()));
        var cambio = mockMvc.perform(multipart(HttpMethod.PUT, recurso).file(datos).file(foto))
                .andExpect(status().isOk()).andReturn();
        mockMvc.perform(get(url)).andExpect(status().isNotFound());
        String anterior = objectMapper.readTree(cambio.getResponse().getContentAsByteArray()).get("fotoUrl").asString();
        bytes.reset();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "jpg", bytes);
        var jpg = new MockMultipartFile("foto", "foto.jpeg", "image/jpeg", bytes.toByteArray());
        var resultado = mockMvc.perform(multipart(HttpMethod.PUT, recurso + "/foto").file(jpg))
                .andExpect(status().isOk()).andReturn();
        mockMvc.perform(get(anterior)).andExpect(status().isNotFound());
        String ultima = objectMapper.readTree(resultado.getResponse().getContentAsByteArray()).get("fotoUrl").asString();
        mockMvc.perform(get(ultima)).andExpect(status().isOk());
        mockMvc.perform(delete(recurso)).andExpect(status().isNoContent());
        mockMvc.perform(get(ultima)).andExpect(status().isNotFound());
        var operaciones = jdbc.queryForList(
                "SELECT operacion FROM auditoria WHERE album_id = ? ORDER BY id", String.class, album.getId());
        assertEquals(java.util.List.of("CREAR", "ACTUALIZAR", "ACTUALIZAR", "ELIMINAR"), operaciones);
    }

    @Test
    void rechazaFotosFalsasYFormulariosIncompletos() throws Exception {
        String ruta = "/api/albumes/" + album.getId() + "/laminas";
        var datos = new MockMultipartFile("datos", "", "application/json",
                """
                {"numero":1,"nombre":"Estadio","tipo":"NORMAL","cantidad":1}
                """.getBytes());
        var falsa = new MockMultipartFile("foto", "foto.png", "image/png", new byte[]{1, 2});
        mockMvc.perform(multipart(ruta).file(datos).file(falsa)).andExpect(status().isBadRequest());
        mockMvc.perform(multipart(ruta).file(falsa)).andExpect(status().isBadRequest());
        assertEquals(0, laminaRepository.count());
    }

    @Test
    void swaggerDocumentaAmbosFormatos() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/albumes/{albumId}/laminas'].post.requestBody.content['multipart/form-data']").exists())
                .andExpect(jsonPath("$.paths['/api/albumes/{albumId}/laminas'].post.requestBody.content['application/json']").exists());
    }
    private Album otroAlbum;

    @BeforeEach
    void prepararBase() {
        laminaRepository.deleteAll();
        albumRepository.deleteAll();

        album = crearAlbum("Mundial Test", 5);
        otroAlbum = crearAlbum("Copa America Test", 5);
    }

    @Test
    void crudCompletoDeLaminaYEstadoCalculado() throws Exception {
        String crearPayload = """
                {
                  "numero": 2,
                  "nombre": "  Escudo Seleccion  ",
                  "tipo": "BRILLANTE",
                  "fotoUrl": "https://ejemplo.cl/laminas/2.png",
                  "cantidad": 3
                }
                """;

        MvcResult creada = mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearPayload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location",
                        containsString("/api/albumes/" + album.getId() + "/laminas/")))
                .andExpect(jsonPath("$.albumId").value(album.getId()))
                .andExpect(jsonPath("$.numero").value(2))
                .andExpect(jsonPath("$.nombre").value("Escudo Seleccion"))
                .andExpect(jsonPath("$.tipo").value("BRILLANTE"))
                .andExpect(jsonPath("$.cantidad").value(3))
                .andExpect(jsonPath("$.repetidas").value(2))
                .andExpect(jsonPath("$.estado").value("REPETIDA"))
                .andExpect(jsonPath("$.creadoEn").isNotEmpty())
                .andExpect(jsonPath("$.actualizadoEn").isNotEmpty())
                .andReturn();

        JsonNode nodo = objectMapper.readTree(creada.getResponse().getContentAsString());
        long laminaId = nodo.get("id").asLong();

        // Listar y buscar por ID en su propio album
        mockMvc.perform(get("/api/albumes/{albumId}/laminas", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(laminaId));

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{id}", album.getId(), laminaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Escudo Seleccion"));

        // Buscar la misma lamina bajo otro album -> 404
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{id}", otroAlbum.getId(), laminaId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));

        // Actualizar a cantidad 0 (FALTANTE) y limpiar fotoUrl opcional
        String actualizarPayload = """
                {
                  "numero": 2,
                  "nombre": "Escudo Seleccion Actualizado",
                  "tipo": "DORADA",
                  "fotoUrl": "   ",
                  "cantidad": 0
                }
                """;
        mockMvc.perform(put("/api/albumes/{albumId}/laminas/{id}", album.getId(), laminaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizarPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Escudo Seleccion Actualizado"))
                .andExpect(jsonPath("$.tipo").value("DORADA"))
                .andExpect(jsonPath("$.fotoUrl").value(nullValue()))
                .andExpect(jsonPath("$.cantidad").value(0))
                .andExpect(jsonPath("$.repetidas").value(0))
                .andExpect(jsonPath("$.estado").value("FALTANTE"));

        // Eliminar lamina -> 204 y luego 404
        mockMvc.perform(delete("/api/albumes/{albumId}/laminas/{id}", album.getId(), laminaId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/albumes/{albumId}/laminas/{id}", album.getId(), laminaId))
                .andExpect(status().isNotFound());
    }

    @Test
    void loteValidoFaltantesRepetidosYResumen() throws Exception {
        String lotePayload = """
                {
                  "laminas": [
                    { "numero": 1, "nombre": "Estadio", "tipo": "ESPECIAL", "cantidad": 0 },
                    { "numero": 2, "nombre": "Capitan", "tipo": "DORADA", "cantidad": 1 },
                    { "numero": 4, "nombre": "Delantero", "tipo": "NORMAL", "cantidad": 3 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lotePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].estado").value("FALTANTE"))
                .andExpect(jsonPath("$[1].estado").value("OBTENIDA"))
                .andExpect(jsonPath("$[2].estado").value("REPETIDA"))
                .andExpect(jsonPath("$[2].repetidas").value(2));

        // Album tiene totalLaminas = 5; registradas 1 (cant=0), 2 (cant=1), 4 (cant=3)
        // Faltantes: registrada #1 + no registradas [3, 5] => totalFaltantes = 3
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/faltantes", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.albumId").value(album.getId()))
                .andExpect(jsonPath("$.totalLaminas").value(5))
                .andExpect(jsonPath("$.faltantesRegistradas", hasSize(1)))
                .andExpect(jsonPath("$.faltantesRegistradas[0].numero").value(1))
                .andExpect(jsonPath("$.numerosNoRegistrados", contains(3, 5)))
                .andExpect(jsonPath("$.totalFaltantes").value(3));

        // Repetidas: solo #4 con repetidas = 2
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/repetidos", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numero").value(4))
                .andExpect(jsonPath("$[0].repetidas").value(2));

        // Resumen: obtenidasDistintas = 2 (#2 y #4) de 5 => 40.0%
        mockMvc.perform(get("/api/albumes/{albumId}/laminas/resumen", album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.albumId").value(album.getId()))
                .andExpect(jsonPath("$.nombreAlbum").value("Mundial Test"))
                .andExpect(jsonPath("$.totalLaminas").value(5))
                .andExpect(jsonPath("$.laminasRegistradas").value(3))
                .andExpect(jsonPath("$.obtenidasDistintas").value(2))
                .andExpect(jsonPath("$.faltantesRegistradas").value(1))
                .andExpect(jsonPath("$.numerosNoRegistrados").value(2))
                .andExpect(jsonPath("$.totalFaltantes").value(3))
                .andExpect(jsonPath("$.cantidadLaminasRepetidas").value(1))
                .andExpect(jsonPath("$.totalCopiasExtra").value(2))
                .andExpect(jsonPath("$.porcentajeCompletitud").value(40.0));
    }

    @Test
    void loteAtomicoHaceRollbackAnteErrorDeValidacionODuplicadoInterno() throws Exception {
        // Error de validacion en segundo item (@Valid) -> 400 y 0 filas guardadas
        String loteConInvalido = """
                {
                  "laminas": [
                    { "numero": 1, "nombre": "Valida", "tipo": "NORMAL", "cantidad": 1 },
                    { "numero": 2, "nombre": "Cantidad Negativa", "tipo": "NORMAL", "cantidad": -1 }
                  ]
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loteConInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.detalles['laminas[1].cantidad']").isNotEmpty());
        assertEquals(0, laminaRepository.countByAlbum_Id(album.getId()));

        // Numero duplicado dentro del mismo lote -> 409 y 0 filas guardadas
        String loteConDuplicadoInterno = """
                {
                  "laminas": [
                    { "numero": 1, "nombre": "Primera", "tipo": "NORMAL", "cantidad": 1 },
                    { "numero": 1, "nombre": "Repetida en lote", "tipo": "ESPECIAL", "cantidad": 2 }
                  ]
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loteConDuplicadoInterno))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409))
                .andExpect(jsonPath("$.mensaje", containsString("mismo lote")));
        assertEquals(0, laminaRepository.countByAlbum_Id(album.getId()));

        // Numero fuera del rango totalLaminas -> 400 y 0 filas guardadas
        String loteFueraDeRango = """
                {
                  "laminas": [
                    { "numero": 1, "nombre": "Valida", "tipo": "NORMAL", "cantidad": 1 },
                    { "numero": 6, "nombre": "Fuera de rango", "tipo": "NORMAL", "cantidad": 1 }
                  ]
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas/lote", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loteFueraDeRango))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje", containsString("supera el total")));
        assertEquals(0, laminaRepository.countByAlbum_Id(album.getId()));
    }

    @Test
    void validacionesDuplicadosTiposYAlbumInexistente() throws Exception {
        // Duplicado en BD -> 409
        String valida = """
                {
                  "numero": 3,
                  "nombre": "Arquero",
                  "tipo": "HOLOGRAFICA",
                  "cantidad": 1
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valida))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valida))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));

        // Numero supera totalLaminas -> 400
        String fueraDeRango = """
                {
                  "numero": 99,
                  "nombre": "Imposible",
                  "tipo": "NORMAL",
                  "cantidad": 1
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fueraDeRango))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Enum tipo invalido y texto en cantidad -> 400
        String tipoInvalido = """
                {
                  "numero": 4,
                  "nombre": "Test",
                  "tipo": "MITICA",
                  "cantidad": 1
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tipoInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        String cantidadTexto = """
                {
                  "numero": 4,
                  "nombre": "Test",
                  "tipo": "NORMAL",
                  "cantidad": "dos"
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cantidadTexto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // URL invalida -> 400
        String urlInvalida = """
                {
                  "numero": 4,
                  "nombre": "Test",
                  "tipo": "NORMAL",
                  "fotoUrl": "ftp://no-permitida/foto.jpg",
                  "cantidad": 1
                }
                """;
        mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(urlInvalida))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.fotoUrl").isNotEmpty());

        // Album inexistente -> 404
        mockMvc.perform(get("/api/albumes/999999/laminas"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));

        // Actualizar lamina intentando cambiar numero al de otra ya existente -> 409
        String segunda = """
                {
                  "numero": 4,
                  "nombre": "Defensa",
                  "tipo": "NORMAL",
                  "cantidad": 1
                }
                """;
        MvcResult r2 = mockMvc.perform(post("/api/albumes/{albumId}/laminas", album.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(segunda))
                .andExpect(status().isCreated())
                .andReturn();
        long id2 = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        String colisionPut = """
                {
                  "numero": 3,
                  "nombre": "Defensa Colision",
                  "tipo": "NORMAL",
                  "cantidad": 2
                }
                """;
        mockMvc.perform(put("/api/albumes/{albumId}/laminas/{id}", album.getId(), id2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(colisionPut))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));
    }

    private Album crearAlbum(String nombre, int totalLaminas) {
        Album nuevo = new Album();
        nuevo.setNombre(nombre);
        nuevo.setFechaLanzamiento(LocalDate.of(2026, 6, 1));
        nuevo.setTotalLaminas(totalLaminas);
        return albumRepository.saveAndFlush(nuevo);
    }
}
