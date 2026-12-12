package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.TipoPregunta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class PreguntaAltaDTO {

    @NotNull(message = "Debe seleccionar una competencia.")
    @Positive(message = "La competencia seleccionada no es valida.")
    private Long competenciaId;

    @NotNull(message = "Debe seleccionar un factor.")
    @Positive(message = "El factor seleccionado no es valido.")
    private Long factorId;

    @NotBlank(message = "Debe ingresar el nombre de la pregunta.")
    @Size(max = 255, message = "El nombre no puede superar los 255 caracteres.")
    private String nombre;

    @NotBlank(message = "Debe ingresar el texto de la pregunta.")
    @Size(max = 1000, message = "La pregunta no puede superar los 1000 caracteres.")
    private String texto;

    @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres.")
    private String descripcion;

    @NotNull(message = "Debe seleccionar el tipo de pregunta.")
    private TipoPregunta tipo;

    @NotNull(message = "Debe seleccionar un conjunto de respuestas.")
    @Positive(message = "El conjunto de respuestas seleccionado no es valido.")
    private Long opcionRespuestaId;

    @NotNull(message = "Debe ingresar las opciones de respuesta.")
    @Size(min = 2, message = "Debe haber al menos dos opciones de respuesta.")
    @Valid
    private List<@NotNull OpcionDTO> opciones;

}