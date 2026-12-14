package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * DTO de entrada para dar de alta un puesto o función laboral (CU009).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AltaPuestoDTO {

    @NotBlank(message = "El código es obligatorio.")
    @Size(max = 50, message = "El código no puede superar los 50 caracteres.")
    private String codigo;

    @NotBlank(message = "El nombre del puesto es obligatorio.")
    @Size(max = 100, message = "El nombre del puesto no puede superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres.")
    private String descripcion;

    @NotNull(message = "La empresa es obligatoria.")
    @Positive(message = "Debe seleccionar una empresa válida.")
    private Long idEmpresa;

    @NotEmpty(message = "Debe asociar al menos una competencia al puesto.")
    private List<@Valid CompetenciaPuestoDTO> caracteristicas;
}
