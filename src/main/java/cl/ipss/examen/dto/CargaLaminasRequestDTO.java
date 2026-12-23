package cl.ipss.examen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * DTO de entrada para la carga masiva atomica de laminas en un album
 * ({@code POST /api/albumes/{albumId}/laminas/lote}).
 */
@Getter
@Setter
@NoArgsConstructor
public class CargaLaminasRequestDTO {

    @NotEmpty(message = "Debe enviar al menos una lámina en el lote")
    @Size(max = 200, message = "Cada lote admite hasta 200 láminas")
    private List<@NotNull(message = "Ninguna lámina del lote puede ser nula") @Valid LaminaRequestDTO> laminas;
}
