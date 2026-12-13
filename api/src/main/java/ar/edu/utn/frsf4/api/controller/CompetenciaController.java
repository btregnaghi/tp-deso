package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.AltaCompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.service.CompetenciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para la gestión y consulta de competencias (CU013).
 */
@RestController
@RequestMapping("/api/competencias")
public class CompetenciaController {

    private final CompetenciaService competenciaService;

    public CompetenciaController(
            CompetenciaService competenciaService) {
        this.competenciaService = competenciaService;
    }

    /**
     * Retorna las competencias activas en formato simplificado para compatibilidad con CU020.
     */
    @GetMapping
    public List<CompetenciaDTO> obtenerCompetenciasActivas() {
        return competenciaService.obtenerCompetenciasActivas();
    }

    /**
     * Retorna las competencias activas ordenadas alfabéticamente para combos de selección.
     */
    @GetMapping("/select")
    public ResponseEntity<List<CompetenciaDTO>> obtenerParaSelect() {
        return ResponseEntity.ok(competenciaService.obtenerCompetenciasParaSelect());
    }

    /**
     * Lista competencias activas con su detalle completo y filtros opcionales por código o nombre.
     */
    @GetMapping("/detalle")
    public ResponseEntity<List<CompetenciaResumenDTO>> listarCompetencias(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(competenciaService.listarCompetencias(codigo, nombre));
    }

    /**
     * CU013 - Registra una nueva competencia en el sistema.
     */
    @PostMapping
    public ResponseEntity<CompetenciaResumenDTO> darDeAltaCompetencia(
            @Valid @RequestBody AltaCompetenciaDTO datos) {

        Competencia creada = competenciaService.darDeAltaCompetencia(datos);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CompetenciaResumenDTO.from(creada));
    }
}
