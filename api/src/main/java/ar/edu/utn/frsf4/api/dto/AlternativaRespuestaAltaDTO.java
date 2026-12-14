package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AlternativaRespuestaAltaDTO {

    @NotNull(message = "El orden de visualizacion es obligatorio.")
    @Positive(message = "El orden de visualizacion debe ser mayor a cero.")
    private Integer ordenVisualizacion;

    @NotBlank(message = "La descripcion de la alternativa es obligatoria.")
    @Size(
        max = 500,
        message = "La descripcion de la alternativa no puede superar los 500 caracteres."
    )
    private String descripcion;
}