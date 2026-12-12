package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoOrdenMeritoDTO {

    private Integer nroCandidato;

    private String apellido;

    private String nombre;

    private String tipoDocumento;

    private Integer numeroDocumento;

    private String estado;

    private Double puntaje;

    private LocalDateTime fechaInicio;

    private LocalDateTime fechaFin;

    private Integer cantidadAccesos;

    public static CandidatoOrdenMeritoDTO from(Cuestionario cuestionario) {
        Candidato candidato = cuestionario.getCandidato();
        return new CandidatoOrdenMeritoDTO(
                candidato.getNroCandidato(),
                candidato.getApellido(),
                candidato.getNombre(),
                candidato.getTipoDoc() != null ? candidato.getTipoDoc().name() : "",
                candidato.getNroDoc(),
                cuestionario.getEstado() != null ? cuestionario.getEstado().name() : "",
                cuestionario.getPuntajeTotal(),
                cuestionario.getFechaHoraInicio(),
                cuestionario.getFechaHoraFin(),
                cuestionario.getCantidadAccesos()
        );
    }
}
