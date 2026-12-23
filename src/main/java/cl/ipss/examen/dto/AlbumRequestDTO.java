package cl.ipss.examen.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * DTO de entrada para crear o actualizar un album ({@code POST/PUT /api/albumes}).
 */
@Getter
@Setter
@NoArgsConstructor
public class AlbumRequestDTO {

    @NotBlank(message = "El nombre del álbum es obligatorio")
    @Size(max = 100, message = "El nombre del álbum no puede superar los 100 caracteres")
    private String nombre;

    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    @Size(max = 80, message = "La editorial no puede superar los 80 caracteres")
    private String editorial;

    @Size(max = 500, message = "La URL de imagen no puede superar los 500 caracteres")
    @Pattern(
            regexp = "^\\s*$|^(https?://\\S+|/\\S+)$",
            message = "La URL de imagen debe iniciar con http://, https:// o / y no contener espacios"
    )
    private String imagenUrl;

    @NotNull(message = "La fecha de lanzamiento es obligatoria")
    @PastOrPresent(message = "La fecha de lanzamiento no puede ser futura")
    private LocalDate fechaLanzamiento;

    @NotNull(message = "El total de láminas es obligatorio")
    @Min(value = 1, message = "El total de láminas debe ser al menos 1")
    @Max(value = 2000, message = "El total de láminas no puede superar 2000")
    private Integer totalLaminas;
}
