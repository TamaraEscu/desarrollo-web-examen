package cl.ipss.examen.dto;

import cl.ipss.examen.model.enums.TipoLamina;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de entrada para crear o actualizar una lamina dentro de un album
 * ({@code POST/PUT /api/albumes/{albumId}/laminas}).
 */
@Getter
@Setter
@NoArgsConstructor
public class LaminaRequestDTO {

    @NotNull(message = "El número de la lámina es obligatorio")
    @Min(value = 1, message = "El número de la lámina debe ser al menos 1")
    private Integer numero;

    @NotBlank(message = "El nombre de la lámina es obligatorio")
    @Size(max = 120, message = "El nombre de la lámina no puede superar los 120 caracteres")
    private String nombre;

    @NotNull(message = "El tipo de lámina es obligatorio")
    private TipoLamina tipo;

    @Size(max = 500, message = "La URL de la foto no puede superar los 500 caracteres")
    @Pattern(
            regexp = "^\\s*$|^(https?://\\S+|/\\S+)$",
            message = "La URL de la foto debe iniciar con http://, https:// o / y no contener espacios"
    )
    private String fotoUrl;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 0, message = "La cantidad no puede ser negativa")
    private Integer cantidad;
}
