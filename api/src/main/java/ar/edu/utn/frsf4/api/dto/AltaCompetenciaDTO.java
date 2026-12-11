package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de entrada para dar de alta una competencia (CU013).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AltaCompetenciaDTO {

    @NotBlank(message = "El código es obligatorio.")
    @Size(max = 50, message = "El código no puede superar los 50 caracteres.")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres.")
    private String descripcion;

    @NotNull(message = "El tipo de competencia es obligatorio.")
    private TipoCompetencia tipo;
}
