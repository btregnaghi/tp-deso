package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * DTO con el resumen completo de una competencia para listados y respuestas de alta.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CompetenciaResumenDTO {

    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private TipoCompetencia tipo;
    private LocalDate fechaBaja;

    /**
     * Construye un {@link CompetenciaResumenDTO} a partir de la entidad {@link Competencia}.
     *
     * @param competencia entidad de dominio origen
     * @return DTO equivalente
     */
    public static CompetenciaResumenDTO from(Competencia competencia) {
        return new CompetenciaResumenDTO(
                competencia.getId(),
                competencia.getCodigo(),
                competencia.getNombre(),
                competencia.getDescripcion(),
                competencia.getTipo(),
                competencia.getFechaBaja()
        );
    }
}
