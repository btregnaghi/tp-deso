package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.Genero;
import ar.edu.utn.frsf4.api.model.enums.NivelEscolaridad;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoCsvDTO {

    private Integer nroCandidato;
    private String apellido;
    private String nombre;
    private Integer nroDoc;
    private TipoDocumento tipoDoc;
    private LocalDate fechaNacimiento;
    private Genero genero;
    private String nacionalidad;
    private String email;
    private NivelEscolaridad escolaridad;
    private boolean eliminado;
}
