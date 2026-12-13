package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.PreguntaAltaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaModificacionDTO;

import ar.edu.utn.frsf4.api.service.AutenticacionService;
import ar.edu.utn.frsf4.api.service.PreguntaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/preguntas")
public class PreguntaController {

    private final PreguntaService preguntaService;
    private final AutenticacionService autenticacionService;

    public PreguntaController(
            PreguntaService preguntaService,
            AutenticacionService autenticacionService) {

        this.preguntaService = preguntaService;
        this.autenticacionService = autenticacionService;
    }

    // =========================================================
    // CU020 - GESTIONAR PREGUNTAS
    // =========================================================

    @GetMapping
    public List<PreguntaDTO> buscarPreguntas(
            @RequestParam(required = false) String competencia,
            @RequestParam(required = false) String factor,
            @RequestParam(required = false) String nombre) {

        return preguntaService.buscarPreguntas(
                competencia,
                factor,
                nombre
        );
    }

    // =========================================================
    // CONSULTAR UNA PREGUNTA POR ID
    // =========================================================

    @GetMapping("/{id}")
    public PreguntaDTO obtenerPregunta(
            @PathVariable Long id) {

        return preguntaService.obtenerPregunta(id);
    }

    // =========================================================
    // CU021 - DAR DE ALTA PREGUNTA
    // =========================================================

    @PostMapping
    public ResponseEntity<PreguntaDTO> darDeAltaPregunta(
            @Valid @RequestBody PreguntaAltaDTO datos) {

        PreguntaDTO preguntaCreada =
                preguntaService.darDeAltaPregunta(datos);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(preguntaCreada);
    }

    // =========================================================
    // CU022 - MODIFICAR PREGUNTA
    // =========================================================

    @PutMapping("/{id}")
    public ResponseEntity<PreguntaDTO> modificarPregunta(
            @PathVariable Long id,
            @Valid @RequestBody PreguntaModificacionDTO datos) {

        PreguntaDTO preguntaModificada =
                preguntaService.modificarPregunta(id, datos);

        return ResponseEntity.ok(preguntaModificada);
    }

    // =========================================================
    // CU023 - DAR DE BAJA PREGUNTA
    // =========================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> darDeBajaPregunta(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {

        String usuarioResponsable = autenticacionService.resolverUsuarioConsultor(
                token,
                "CONSULTOR_PRUEBA"
        );

        preguntaService.darDeBajaPregunta(
                id,
                usuarioResponsable
        );

        return ResponseEntity.noContent().build();
    }
}