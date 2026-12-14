package ar.edu.utn.frsf4.api.repository;

import ar.edu.utn.frsf4.api.model.Puesto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PuestoRepository
        extends JpaRepository<Puesto, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByNombreIgnoreCase(String nombre);

    @Query("""
            SELECT DISTINCT p
            FROM Puesto p
            JOIN FETCH p.empresa
            LEFT JOIN FETCH p.caracteristicas cp
            LEFT JOIN FETCH cp.competencia
            ORDER BY p.nombre ASC
            """)
    List<Puesto> buscarTodosConEmpresaYCompetencias();

    // Recuperar los puestos junto con sus empresas,
    // ordenados alfabéticamente por nombre.

    @Query("""
            SELECT p
            FROM Puesto p
            JOIN FETCH p.empresa
            ORDER BY p.nombre ASC
            """)
    List<Puesto> buscarPuestosDisponibles();


    // Recuperar un puesto junto con su empresa,
    // sus características y las competencias asociadas.

    @Query("""
            SELECT DISTINCT p
            FROM Puesto p
            JOIN FETCH p.empresa
            LEFT JOIN FETCH p.caracteristicas cp
            LEFT JOIN FETCH cp.competencia
            WHERE p.codigo = :codigo
            """)
    Optional<Puesto> buscarPorCodigoConCompetencias(
            @Param("codigo") String codigo
    );


    // Recuperar un puesto junto con su empresa,
    // sus características y las competencias asociadas.

    @Query("""
            SELECT DISTINCT p
            FROM Puesto p
            JOIN FETCH p.empresa
            LEFT JOIN FETCH p.caracteristicas cp
            LEFT JOIN FETCH cp.competencia
            WHERE p.id = :id
            """)
    Optional<Puesto> buscarPorIdConCompetencias(
            @Param("id") Long id
    );


    // Buscar puestos para orden de mérito (CU028) filtrando opcionalmente
    // por empresa, nombre y código sin distinguir tildes ni mayúsculas.

    @Query("""
            SELECT p
            FROM Puesto p
            JOIN FETCH p.empresa e
            WHERE (CAST(:idEmpresa AS Long) IS NULL OR e.id = :idEmpresa)
            AND (CAST(:nombrePuesto AS String) IS NULL OR
                 LOWER(FUNCTION('unaccent', p.nombre))
                 LIKE LOWER(FUNCTION('unaccent',
                 CONCAT('%', CAST(:nombrePuesto AS String), '%'))))
            AND (CAST(:codigo AS String) IS NULL OR
                 LOWER(FUNCTION('unaccent', p.codigo))
                 LIKE LOWER(FUNCTION('unaccent',
                 CONCAT('%', CAST(:codigo AS String), '%'))))
            ORDER BY p.nombre ASC
            """)
    List<Puesto> buscarParaOrdenMerito(
            @Param("idEmpresa") Long idEmpresa,
            @Param("nombrePuesto") String nombrePuesto,
            @Param("codigo") String codigo
    );

}