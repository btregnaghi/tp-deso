package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.Factor;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * DTO con el resumen completo de un factor para listados, gestión de orden y respuestas de alta.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FactorResumenDTO {

    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private Integer nroOrden;
    private LocalDate fechaBaja;
    private Long competenciaId;
    private String competenciaNombre;

    /**
     * Construye un {@link FactorResumenDTO} a partir de la entidad {@link Factor}.
     *
     * @param factor entidad de dominio origen
     * @return DTO equivalente
     */
    public static FactorResumenDTO from(Factor factor) {
        return new FactorResumenDTO(
                factor.getId(),
                factor.getCodigo(),
                factor.getNombre(),
                factor.getDescripcion(),
                factor.getNroOrden(),
                factor.getFechaBaja(),
                factor.getCompetencia().getId(),
                factor.getCompetencia().getNombre()
        );
    }
}
