package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.OpcionRespuestaAltaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaDTO;
import ar.edu.utn.frsf4.api.service.OpcionRespuestaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    // CU024: consultar y buscar conjuntos de respuestas.
    @GetMapping
    public List<OpcionRespuestaDTO> obtenerOpcionesRespuesta(
            @RequestParam(required = false) String nombre) {

        return opcionRespuestaService.buscarOpcionesRespuesta(nombre);
    }

    // Recuperar un conjunto de respuestas por su identificador.
    @GetMapping("/{id}")
    public OpcionRespuestaDTO obtenerOpcionRespuesta(
            @PathVariable Long id) {

        return opcionRespuestaService.obtenerOpcionRespuesta(id);
    }

    // CU029: dar de alta un conjunto de respuestas.
    @PostMapping
    public ResponseEntity<OpcionRespuestaDTO> darDeAltaOpcionRespuesta(
            @Valid @RequestBody OpcionRespuestaAltaDTO datos) {

        OpcionRespuestaDTO opcionCreada =
                opcionRespuestaService.darDeAltaOpcionRespuesta(datos);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(opcionCreada);
    }
}