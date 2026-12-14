package ar.edu.utn.frsf4.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ar.edu.utn.frsf4.api.model.ItemPregunta;

public interface ItemPreguntaRepository
        extends JpaRepository<ItemPregunta, Long> {

    // CU022: verificar si una pregunta ya fue utilizada
    // en algun cuestionario.
    boolean existsByPregunta_Id(Long idPregunta);
}