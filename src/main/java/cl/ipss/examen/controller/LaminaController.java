package cl.ipss.examen.controller;

import cl.ipss.examen.dto.CargaLaminasRequestDTO;
import cl.ipss.examen.dto.FaltantesResponseDTO;
import cl.ipss.examen.dto.LaminaRequestDTO;
import cl.ipss.examen.dto.LaminaResponseDTO;
import cl.ipss.examen.dto.ResumenAlbumDTO;
import cl.ipss.examen.service.LaminaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import java.net.URI;
import java.util.List;

/**
 * Controlador REST para CRUD y consultas especiales sobre laminas de un album
 * ({@code /api/albumes/{albumId}/laminas}).
 */
@RestController
@RequestMapping("/api/albumes/{albumId}/laminas")
@RequiredArgsConstructor
public class LaminaController {

    private final LaminaService laminaService;

    @GetMapping
    public ResponseEntity<List<LaminaResponseDTO>> listar(@PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.listar(albumId));
    }

    @GetMapping("/faltantes")
    public ResponseEntity<FaltantesResponseDTO> faltantes(@PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.faltantes(albumId));
    }

    @GetMapping("/repetidos")
    public ResponseEntity<List<LaminaResponseDTO>> repetidos(@PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.repetidos(albumId));
    }

    @GetMapping("/resumen")
    public ResponseEntity<ResumenAlbumDTO> resumen(@PathVariable Long albumId) {
        return ResponseEntity.ok(laminaService.resumen(albumId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LaminaResponseDTO> buscar(
            @PathVariable Long albumId,
            @PathVariable Long id) {
        return ResponseEntity.ok(laminaService.buscar(albumId, id));
    }

    @PostMapping(consumes = "application/json")
    public ResponseEntity<LaminaResponseDTO> crear(
            @PathVariable Long albumId,
            @Valid @RequestBody LaminaRequestDTO datos) {
        LaminaResponseDTO creada = laminaService.crear(albumId, datos);
        return ResponseEntity
                .created(URI.create("/api/albumes/" + albumId + "/laminas/" + creada.id()))
                .body(creada);
    }

    @PostMapping("/lote")
    public ResponseEntity<List<LaminaResponseDTO>> crearLote(
            @PathVariable Long albumId,
            @Valid @RequestBody CargaLaminasRequestDTO datos) {
        List<LaminaResponseDTO> creadas = laminaService.crearLote(albumId, datos.getLaminas());
        return ResponseEntity.status(HttpStatus.CREATED).body(creadas);
    }

    @PutMapping(value = "/{id}", consumes = "application/json")
    public ResponseEntity<LaminaResponseDTO> actualizar(
            @PathVariable Long albumId,
            @PathVariable Long id,
            @Valid @RequestBody LaminaRequestDTO datos) {
        return ResponseEntity.ok(laminaService.actualizar(albumId, id, datos));
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<LaminaResponseDTO> crearConFoto(
            @PathVariable Long albumId, @Valid @RequestPart("datos") LaminaRequestDTO datos,
            @RequestPart(value = "foto", required = false) MultipartFile foto) {
        var creada = laminaService.crear(albumId, datos, foto);
        return ResponseEntity.created(URI.create("/api/albumes/" + albumId + "/laminas/" + creada.id()))
                .body(creada);
    }

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    public LaminaResponseDTO actualizarConFoto(
            @PathVariable Long albumId, @PathVariable Long id,
            @Valid @RequestPart("datos") LaminaRequestDTO datos,
            @RequestPart(value = "foto", required = false) MultipartFile foto) {
        return laminaService.actualizar(albumId, id, datos, foto);
    }

    @PutMapping(value = "/{id}/foto", consumes = "multipart/form-data")
    public LaminaResponseDTO subirFoto(@PathVariable Long albumId, @PathVariable Long id,
                                      @RequestPart("foto") MultipartFile foto) {
        return laminaService.subirFoto(albumId, id, foto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long albumId,
            @PathVariable Long id) {
        laminaService.eliminar(albumId, id);
        return ResponseEntity.noContent().build();
    }
}
