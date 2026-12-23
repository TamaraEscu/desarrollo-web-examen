package cl.ipss.examen.controller;

import cl.ipss.examen.service.FotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class FotoController {
    private final FotoService fotos;

    @GetMapping("/api/fotos/{nombre}")
    public ResponseEntity<FileSystemResource> descargar(@PathVariable String nombre) {
        return ResponseEntity.ok().header("X-Content-Type-Options", "nosniff")
                .contentType(nombre.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .body(fotos.leer(nombre));
    }
}
