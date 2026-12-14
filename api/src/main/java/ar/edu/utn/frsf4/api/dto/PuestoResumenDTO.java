package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Puesto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Comparator;
import java.util.List;

/**
 * DTO con el resumen completo de un puesto y sus competencias ponderadas para listados y respuesta de alta.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PuestoResumenDTO {

    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private Long idEmpresa;
    private String empresa;
    private List<CompetenciaPonderadaDTO> competencias;

    /**
     * Construye un {@link PuestoResumenDTO} a partir de la entidad {@link Puesto}.
     *
     * @param puesto entidad de dominio origen
     * @return DTO equivalente con competencias ordenadas alfabéticamente
     */
    public static PuestoResumenDTO from(Puesto puesto) {
        List<CompetenciaPonderadaDTO> competenciasOrdenadas = puesto.getCaracteristicas()
                .stream()
                .map(PuestoResumenDTO::mapearCaracteristica)
                .sorted(Comparator.comparing(CompetenciaPonderadaDTO::getNombre))
                .toList();

        return new PuestoResumenDTO(
                puesto.getId(),
                puesto.getCodigo(),
                puesto.getNombre(),
                puesto.getDescripcion(),
                puesto.getEmpresa().getId(),
                puesto.getEmpresa().getNombre(),
                competenciasOrdenadas
        );
    }

    private static CompetenciaPonderadaDTO mapearCaracteristica(CaracteristicaPuesto caracteristica) {
        Competencia competencia = caracteristica.getCompetencia();
        return new CompetenciaPonderadaDTO(
                competencia.getId(),
                competencia.getCodigo(),
                competencia.getNombre(),
                caracteristica.getPonderacion()
        );
    }
}
