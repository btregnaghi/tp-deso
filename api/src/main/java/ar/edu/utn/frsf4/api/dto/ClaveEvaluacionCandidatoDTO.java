package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de respuesta con los datos de identificación y clave de ingreso generada para cada candidato evaluado (CU025).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClaveEvaluacionCandidatoDTO {

    private Long id;

    private Integer nroCandidato;

    private String nombre;

    private String apellido;

    private TipoDocumento tipoDoc;

    private Integer nroDoc;

    private String claveAcceso;

    public ClaveEvaluacionCandidatoDTO(
            Integer nroCandidato,
            String nombre,
            String apellido,
            String claveAcceso) {
        this.nroCandidato = nroCandidato;
        this.nombre = nombre;
        this.apellido = apellido;
        this.claveAcceso = claveAcceso;
    }
}
