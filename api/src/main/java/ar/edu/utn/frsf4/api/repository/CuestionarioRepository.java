package ar.edu.utn.frsf4.api.repository;

import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CuestionarioRepository
        extends JpaRepository<Cuestionario, Long> {

    @Query("""
        SELECT DISTINCT c.candidato
        FROM Cuestionario c
        WHERE c.candidato.id IN :idsCandidatos
        AND c.estado IN :estados
        ORDER BY c.candidato.apellido, c.candidato.nombre
        """)
    List<Candidato> buscarCandidatosConCuestionariosVigentes(
            @Param("idsCandidatos") List<Long> idsCandidatos,
            @Param("estados") List<EstadoCuestionario> estados
    );

    @Query("""
        SELECT DISTINCT c
        FROM Cuestionario c
        JOIN FETCH c.candidato
        JOIN FETCH c.evaluacion
        LEFT JOIN FETCH c.puntajesCompetencia pc
        LEFT JOIN FETCH pc.competencia
        WHERE c.evaluacion.puesto.id = :idPuesto
        """)
    List<Cuestionario> buscarPorPuestoConDetalle(
            @Param("idPuesto") Long idPuesto
    );

    @Query("""
        SELECT DISTINCT c
        FROM Cuestionario c
        JOIN FETCH c.candidato
        JOIN FETCH c.evaluacion
        LEFT JOIN FETCH c.puntajesCompetencia pc
        LEFT JOIN FETCH pc.competencia
        WHERE c.evaluacion.id = :idEvaluacion
        """)
    List<Cuestionario> buscarPorEvaluacionConDetalle(
            @Param("idEvaluacion") Long idEvaluacion
    );

    @Query("""
        SELECT c
        FROM Cuestionario c
        JOIN FETCH c.evaluacion e
        JOIN FETCH e.puesto
        WHERE e.puesto.id IN :idsPuestos
        """)
    List<Cuestionario> buscarPorPuestos(
            @Param("idsPuestos") List<Long> idsPuestos
    );

    @Query("""
        SELECT c
        FROM Cuestionario c
        JOIN FETCH c.candidato cand
        JOIN FETCH c.evaluacion ev
        JOIN FETCH ev.puesto p
        JOIN FETCH p.empresa e
        WHERE cand.eliminado = false
        AND cand.tipoDoc = :tipoDoc
        AND cand.nroDoc = :nroDoc
        AND c.estado IN :estados
        """)
    List<Cuestionario> buscarVigentesPorDocumentoCandidato(
            @Param("tipoDoc") TipoDocumento tipoDoc,
            @Param("nroDoc") Integer nroDoc,
            @Param("estados") List<EstadoCuestionario> estados
    );

}