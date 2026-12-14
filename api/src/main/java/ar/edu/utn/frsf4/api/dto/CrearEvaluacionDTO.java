package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * DTO de entrada para generar una nueva evaluación con sus cuestionarios asociados (CU025).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearEvaluacionDTO {

    @NotNull(message = "Debe seleccionar una función laboral.")
    @Positive(message = "Debe seleccionar una función laboral válida.")
    private Long idPuesto;

    @NotEmpty(message = "Debe seleccionar uno o más candidatos.")
    private List<@NotNull(message = "Todos los candidatos deben ser válidos.")
            @Positive(message = "Los identificadores de candidatos deben ser positivos.") Long> idsCandidatos;
}
