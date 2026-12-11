package ar.edu.utn.frsf4.api.repository;

import ar.edu.utn.frsf4.api.model.Competencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/**
 * DAO de acceso a datos para la entidad {@link Competencia}.
 */
public interface CompetenciaRepository extends JpaRepository<Competencia, Long> {

    List<Competencia> findByFechaBajaIsNull();

    List<Competencia> findByFechaBajaIsNullOrderByNombreAsc();

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByNombreIgnoreCaseAndFechaBajaIsNull(String nombre);

    @Query("""
            SELECT c
            FROM Competencia c
            WHERE c.fechaBaja IS NULL
              AND (CAST(:codigo AS String) IS NULL OR
                   LOWER(FUNCTION('unaccent', c.codigo)) LIKE LOWER(FUNCTION('unaccent', CONCAT('%', CAST(:codigo AS String), '%'))))
              AND (CAST(:nombre AS String) IS NULL OR
                   LOWER(FUNCTION('unaccent', c.nombre)) LIKE LOWER(FUNCTION('unaccent', CONCAT('%', CAST(:nombre AS String), '%'))))
            ORDER BY c.nombre ASC
            """)
    List<Competencia> buscarActivasPorCriterios(
            @Param("codigo") String codigo,
            @Param("nombre") String nombre
    );

    // Una competencia es evaluable si tiene al menos un factor activo
    // con 2 o mas preguntas activas (CU025, paso 9).
    @Query("""
            SELECT DISTINCT c.id
            FROM Pregunta p
            JOIN p.factor f
            JOIN f.competencia c
            WHERE p.fechaBaja IS NULL
              AND f.fechaBaja IS NULL
              AND c.fechaBaja IS NULL
            GROUP BY f.id, c.id
            HAVING COUNT(p) >= 2
            """)
    List<Long> buscarIdsCompetenciasValidas();

}
