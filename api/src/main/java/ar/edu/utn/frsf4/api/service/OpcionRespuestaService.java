package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AlternativaRespuestaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaDTO;
import ar.edu.utn.frsf4.api.model.OpcionRespuesta;
import ar.edu.utn.frsf4.api.repository.OpcionRespuestaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class OpcionRespuestaService {

    private final OpcionRespuestaRepository opcionRespuestaRepository;

    public OpcionRespuestaService(
            OpcionRespuestaRepository opcionRespuestaRepository) {

        this.opcionRespuestaRepository = opcionRespuestaRepository;
    }

    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> obtenerOpcionesRespuesta() {

        return opcionRespuestaRepository
                .findAllByOrderByNombreAsc()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public OpcionRespuestaDTO obtenerOpcionRespuesta(Long id) {

        OpcionRespuesta opcionRespuesta = opcionRespuestaRepository
                .findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "No se encontro el conjunto de respuestas seleccionado."
                ));

        return convertirADTO(opcionRespuesta);
    }

    private OpcionRespuestaDTO convertirADTO(
            OpcionRespuesta opcionRespuesta) {

        List<AlternativaRespuestaDTO> alternativas =
                opcionRespuesta.getAlternativas()
                        .stream()
                        .map(alternativa -> new AlternativaRespuestaDTO(
                                alternativa.getId(),
                                alternativa.getOrdenVisualizacion(),
                                alternativa.getDescripcion()
                        ))
                        .toList();

        return new OpcionRespuestaDTO(
                opcionRespuesta.getId(),
                opcionRespuesta.getNombre(),
                opcionRespuesta.getDescripcion(),
                alternativas
        );
    }
}