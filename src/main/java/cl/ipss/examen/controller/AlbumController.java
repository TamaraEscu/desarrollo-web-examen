package cl.ipss.examen.controller;

import cl.ipss.examen.dto.AlbumRequestDTO;
import cl.ipss.examen.dto.AlbumResponseDTO;
import cl.ipss.examen.service.AlbumService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para operaciones CRUD sobre albumes ({@code /api/albumes}).
 * Patron de referencia para la implementacion de {@code LaminaController} en Parte B.
 */
@RestController
@RequestMapping("/api/albumes")
@RequiredArgsConstructor
public class AlbumController {

    private final AlbumService albumService;

    @GetMapping
    public ResponseEntity<List<AlbumResponseDTO>> listar() {
        return ResponseEntity.ok(albumService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlbumResponseDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(albumService.buscar(id));
    }

    @PostMapping
    public ResponseEntity<AlbumResponseDTO> crear(@Valid @RequestBody AlbumRequestDTO datos) {
        AlbumResponseDTO creado = albumService.crear(datos);
        return ResponseEntity
                .created(URI.create("/api/albumes/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AlbumResponseDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody AlbumRequestDTO datos) {
        return ResponseEntity.ok(albumService.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        albumService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
