package ar.edu.utn.frsf4.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ar.edu.utn.frsf4.api.model.Factor;

/**
 * DAO de acceso a datos para la entidad {@link Factor}.
 */
public interface FactorRepository extends JpaRepository<Factor, Long> {

    List<Factor> findByFechaBajaIsNull();

    List<Factor> findByCompetenciaIdAndFechaBajaIsNull(Long idCompetencia);

    List<Factor> findByFechaBajaIsNullOrderByNombreAsc();

    List<Factor> findByCompetenciaIdAndFechaBajaIsNullOrderByNombreAsc(Long competenciaId);

    @Query("""
            SELECT f
            FROM Factor f
            JOIN FETCH f.competencia c
            WHERE f.fechaBaja IS NULL
              AND (:competenciaId IS NULL OR c.id = :competenciaId)
            ORDER BY c.nombre ASC, f.nroOrden ASC, f.nombre ASC
            """)
    List<Factor> buscarActivosConCompetenciaOrdenados(@Param("competenciaId") Long competenciaId);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByNombreIgnoreCaseAndFechaBajaIsNull(String nombre);

    boolean existsByCompetenciaIdAndNroOrdenAndFechaBajaIsNull(Long competenciaId, Integer nroOrden);
}
