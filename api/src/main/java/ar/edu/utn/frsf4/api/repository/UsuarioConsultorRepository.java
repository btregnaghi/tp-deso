package ar.edu.utn.frsf4.api.repository;

import ar.edu.utn.frsf4.api.model.UsuarioConsultor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioConsultorRepository extends JpaRepository<UsuarioConsultor, Long> {

    Optional<UsuarioConsultor> findByUsuarioIgnoreCaseAndActivoTrue(String usuario);
}
