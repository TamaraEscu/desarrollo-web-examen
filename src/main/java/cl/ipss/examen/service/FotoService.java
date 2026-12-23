package cl.ipss.examen.service;

import cl.ipss.examen.exception.BadRequestException;
import cl.ipss.examen.exception.RecursoNoEncontradoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/** Almacena únicamente imágenes decodificables y coordina su ciclo de vida con la transacción. */
@Service
public class FotoService {
    private final Path directorio;
    private static final String PREFIJO = "/api/fotos/";

    public FotoService(@Value("${app.fotos.directorio}") String ruta) {
        directorio = Path.of(ruta).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile foto) {
        if (foto.isEmpty() || foto.getSize() > 5L * 1024 * 1024) {
            throw new BadRequestException("La foto debe tener contenido y pesar como máximo 5 MB.");
        }
        String formato = validar(foto);
        String nombre = UUID.randomUUID() + "." + formato;
        Path destino = directorio.resolve(nombre);
        try {
            Files.createDirectories(directorio);
            try (var entrada = foto.getInputStream()) {
                Files.copy(entrada, destino);
            }
        } catch (IOException e) {
            borrar(destino);
            throw new IllegalStateException("No se pudo almacenar la foto.", e);
        }
        programarBorrado(destino, false);
        return PREFIJO + nombre;
    }

    private String validar(MultipartFile foto) {
        String nombre = String.valueOf(foto.getOriginalFilename()).toLowerCase(Locale.ROOT);
        try (var entrada = foto.getInputStream(); var imagen = ImageIO.createImageInputStream(entrada)) {
            var lectores = ImageIO.getImageReaders(imagen);
            if (!lectores.hasNext()) throw invalida();
            var lector = lectores.next();
            try {
                String tipo = lector.getFormatName().toLowerCase(Locale.ROOT);
                boolean jpg = tipo.equals("jpeg") && nombre.matches(".*[.]jpe?g");
                boolean png = tipo.equals("png") && nombre.endsWith(".png");
                if (!jpg && !png) throw invalida();
                lector.setInput(imagen);
                // Limita memoria al descomprimir imágenes muy grandes.
                if ((long) lector.getWidth(0) * lector.getHeight(0) > 25_000_000L) {
                    throw new BadRequestException("La foto supera los 25 megapíxeles.");
                }
                lector.read(0);
                return jpg ? "jpg" : "png";
            } finally {
                lector.dispose();
            }
        } catch (IOException e) {
            throw invalida();
        }
    }

    private BadRequestException invalida() {
        return new BadRequestException("Se requiere un archivo JPG, JPEG o PNG válido.");
    }

    private boolean propia(String url) {
        return url != null && url.matches(PREFIJO + "[a-f0-9-]{36}[.](jpg|png)");
    }

    public void validarUrl(String url, String actual) {
        if (url != null && url.startsWith(PREFIJO) && !url.equals(actual)) {
            throw new BadRequestException("Para asignar una foto local, adjunte el archivo.");
        }
    }

    public FileSystemResource leer(String nombre) {
        if (!propia(PREFIJO + nombre) || !Files.isRegularFile(directorio.resolve(nombre))) {
            throw new RecursoNoEncontradoException("Foto no encontrada.");
        }
        return new FileSystemResource(directorio.resolve(nombre));
    }

    public void retirar(String url) {
        if (propia(url)) programarBorrado(directorio.resolve(url.substring(PREFIJO.length())), true);
    }

    private void programarBorrado(Path archivo, boolean alConfirmar) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado == (alConfirmar ? STATUS_COMMITTED : STATUS_ROLLED_BACK)) borrar(archivo);
            }
        });
    }

    private void borrar(Path archivo) {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            System.getLogger(FotoService.class.getName()).log(System.Logger.Level.WARNING,
                    "No se pudo eliminar " + archivo, e);
        }
    }
}
