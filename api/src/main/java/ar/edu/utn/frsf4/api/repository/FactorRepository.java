package ar.edu.utn.frsf4.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.edu.utn.frsf4.api.model.Factor;

public interface FactorRepository extends JpaRepository<Factor, Long> {

    List<Factor> findByFechaBajaIsNull();

    List<Factor> findByCompetenciaIdAndFechaBajaIsNull(Long idCompetencia);

}