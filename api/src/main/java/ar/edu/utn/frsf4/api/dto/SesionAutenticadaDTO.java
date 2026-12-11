package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SesionAutenticadaDTO {

    private String token;
    private TipoAcceso tipoAcceso;
    private String usuario;
    private String nombreCompleto;

    // Datos de cuestionario vigente (cuando tipoAcceso == CANDIDATO)
    private Long candidatoId;
    private Integer nroCandidato;
    private Long cuestionarioId;
    private EstadoCuestionario estadoCuestionario;
    private String puestoNombre;
    private String empresaNombre;
}
