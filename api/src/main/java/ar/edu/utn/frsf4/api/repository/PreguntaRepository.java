package ar.edu.utn.frsf4.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ar.edu.utn.frsf4.api.model.Pregunta;

public interface PreguntaRepository
        extends JpaRepository<Pregunta, Long> {

    List<Pregunta> findByFechaBajaIsNull();

    // CU025: preguntas activas del factor, de donde se sortean
    // las 2 que van a la evaluacion.
    // Trae las opciones en la misma consulta porque despues
    // se usan para armar los ItemOpcion.
    @Query("""
        SELECT DISTINCT p FROM Pregunta p
        LEFT JOIN FETCH p.opciones
        WHERE p.factor.id = :idFactor
        AND p.fechaBaja IS NULL
        """)
    List<Pregunta> buscarActivasPorFactor(
        @Param("idFactor") Long idFactor
    );

    // CU020: buscar preguntas activas por criterios.
    @Query("""
        SELECT p FROM Pregunta p
        WHERE p.fechaBaja IS NULL

        AND (CAST(:competencia AS String) IS NULL OR
             LOWER(FUNCTION('unaccent', p.factor.competencia.nombre))
             LIKE LOWER(FUNCTION('unaccent',
             CONCAT('%', CAST(:competencia AS String), '%'))))

        AND (CAST(:factor AS String) IS NULL OR
             LOWER(FUNCTION('unaccent', p.factor.nombre))
             LIKE LOWER(FUNCTION('unaccent',
             CONCAT('%', CAST(:factor AS String), '%'))))

        AND (CAST(:nombre AS String) IS NULL OR
             LOWER(FUNCTION('unaccent', p.nombre))
             LIKE LOWER(FUNCTION('unaccent',
             CONCAT('%', CAST(:nombre AS String), '%'))))
        """)
    List<Pregunta> buscarPorCriterios(
        @Param("competencia") String competencia,
        @Param("factor") String factor,
        @Param("nombre") String nombre
    );

    // CU021: validar que no exista una pregunta activa
    // con el mismo nombre dentro del factor.
    boolean existsByFactor_IdAndNombreIgnoreCaseAndFechaBajaIsNull(
        Long factorId,
        String nombre
    );

    // CU021: validar que no exista una pregunta activa
    // con el mismo texto dentro del factor.
    boolean existsByFactor_IdAndTextoIgnoreCaseAndFechaBajaIsNull(
        Long factorId,
        String texto
    );

    // CU022: validar nombres duplicados excluyendo
    // la pregunta que se esta modificando.
    boolean existsByFactor_IdAndNombreIgnoreCaseAndFechaBajaIsNullAndIdNot(
        Long factorId,
        String nombre,
        Long idPregunta
    );

    // CU022: validar textos duplicados excluyendo
    // la pregunta que se esta modificando.
    boolean existsByFactor_IdAndTextoIgnoreCaseAndFechaBajaIsNullAndIdNot(
        Long factorId,
        String texto,
        Long idPregunta
    );
}