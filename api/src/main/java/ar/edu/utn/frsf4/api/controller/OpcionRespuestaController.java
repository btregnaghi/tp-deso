package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.OpcionRespuestaDTO;
import ar.edu.utn.frsf4.api.service.OpcionRespuestaService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/opciones-respuesta")
public class OpcionRespuestaController {

    private final OpcionRespuestaService opcionRespuestaService;

    public OpcionRespuestaController(
            OpcionRespuestaService opcionRespuestaService) {

        this.opcionRespuestaService = opcionRespuestaService;
    }

    @GetMapping
    public List<OpcionRespuestaDTO> obtenerOpcionesRespuesta() {

        return opcionRespuestaService.obtenerOpcionesRespuesta();
    }

    @GetMapping("/{id}")
    public OpcionRespuestaDTO obtenerOpcionRespuesta(
            @PathVariable Long id) {

        return opcionRespuestaService.obtenerOpcionRespuesta(id);
    }
}