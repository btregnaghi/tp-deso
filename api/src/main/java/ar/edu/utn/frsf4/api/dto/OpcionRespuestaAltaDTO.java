package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OpcionRespuestaAltaDTO {

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(
        max = 255,
        message = "El nombre no puede superar los 255 caracteres."
    )
    private String nombre;

    @NotBlank(message = "La descripcion es obligatoria.")
    @Size(
        max = 500,
        message = "La descripcion no puede superar los 500 caracteres."
    )
    private String descripcion;

    @NotNull(message = "La lista de alternativas es obligatoria.")
    @Size(
        min = 2,
        message = "Debe ingresar al menos dos alternativas."
    )
    @Valid
    private List<
        @NotNull(message = "La alternativa no puede ser nula.")
        AlternativaRespuestaAltaDTO
    > alternativas;
}