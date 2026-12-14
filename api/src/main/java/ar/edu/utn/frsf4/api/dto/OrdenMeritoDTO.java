package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.Puesto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrdenMeritoDTO {

    private String codigoPuesto;

    private String nombrePuesto;

    private String nombreEmpresa;

    private String codigoEvaluacion;

    private String emitidoPor;

    private LocalDateTime fechaEmision;

    private List<CandidatoOrdenMeritoDTO> aprobados;

    private List<CandidatoOrdenMeritoDTO> noAprobados;

    public static OrdenMeritoDTO from(
            Puesto puesto,
            String codigoEvaluacion,
            String emitidoPor,
            LocalDateTime fechaEmision,
            List<CandidatoOrdenMeritoDTO> aprobados,
            List<CandidatoOrdenMeritoDTO> noAprobados) {

        return new OrdenMeritoDTO(
                puesto.getCodigo(),
                puesto.getNombre(),
                puesto.getEmpresa() != null ? puesto.getEmpresa().getNombre() : "",
                codigoEvaluacion,
                emitidoPor,
                fechaEmision,
                aprobados,
                noAprobados
        );
    }
}
