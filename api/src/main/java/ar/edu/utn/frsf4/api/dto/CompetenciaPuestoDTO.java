package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de entrada que vincula una competencia y su ponderación mínima requerida para un puesto (CU009).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CompetenciaPuestoDTO {

    @NotNull(message = "Cada característica debe seleccionar una competencia.")
    @Positive(message = "Cada característica debe indicar una competencia válida.")
    private Long idCompetencia;

    @NotNull(message = "Cada característica debe indicar una ponderación.")
    @Min(value = 0, message = "La ponderación debe estar entre 0 y 10.")
    @Max(value = 10, message = "La ponderación debe estar entre 0 y 10.")
    private Integer ponderacionRequerida;
}
