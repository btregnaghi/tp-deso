package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de entrada para dar de alta un factor asociado a una competencia (CU017).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AltaFactorDTO {

    @NotBlank(message = "El código es obligatorio.")
    @Size(max = 50, message = "El código no puede superar los 50 caracteres.")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres.")
    private String descripcion;

    @NotNull(message = "La competencia es obligatoria.")
    @Positive(message = "Debe seleccionar una competencia válida.")
    private Long competenciaId;

    @NotNull(message = "El número de orden es obligatorio.")
    @Positive(message = "El número de orden debe ser mayor a cero.")
    private Integer nroOrden;
}
