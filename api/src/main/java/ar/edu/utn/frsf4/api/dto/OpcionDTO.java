package ar.edu.utn.frsf4.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OpcionDTO {

    @NotNull(message = "Debe indicar el orden de visualizacion.")
    @Positive(message = "El orden de visualizacion debe ser mayor que cero.")
    private Integer ordenVisualizacion;

    @NotBlank(message = "Debe ingresar el texto de la opcion.")
    @Size(max = 500, message = "El texto de la opcion no puede superar los 500 caracteres.")
    private String texto;

    @NotNull(message = "Debe ingresar la ponderacion de la opcion.")
    @Min(value = 0, message = "La ponderacion no puede ser negativa.")
    @Max(value = 10, message = "La ponderacion no puede superar 10.")
    private Integer ponderacion;

}