package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.AltaFactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorResumenDTO;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.service.FactorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para la gestión y consulta de factores (CU017).
 */
@RestController
@RequestMapping("/api/factores")
public class FactorController {

    private final FactorService factorService;

    public FactorController(FactorService factorService) {
        this.factorService = factorService;
    }

    /**
     * Retorna los factores activos en formato simplificado para compatibilidad con CU020.
     */
    @GetMapping
    public List<FactorDTO> obtenerFactoresActivos() {
        return factorService.obtenerFactoresActivos();
    }

    /**
     * Retorna los factores activos ordenados alfabéticamente para combos de selección.
     */
    @GetMapping("/select")
    public ResponseEntity<List<FactorDTO>> obtenerParaSelect(
            @RequestParam(required = false) Long idCompetencia) {
        return ResponseEntity.ok(factorService.obtenerFactoresParaSelect(idCompetencia));
    }

    /**
     * Lista factores activos con detalle completo ordenados por competencia y número de orden.
     */
    @GetMapping("/detalle")
    public ResponseEntity<List<FactorResumenDTO>> listarFactores(
            @RequestParam(required = false) Long idCompetencia) {
        return ResponseEntity.ok(factorService.listarFactores(idCompetencia));
    }

    /**
     * CU017 - Registra un nuevo factor asociado a una competencia.
     */
    @PostMapping
    public ResponseEntity<FactorResumenDTO> darDeAltaFactor(
            @Valid @RequestBody AltaFactorDTO datos) {

        Factor creado = factorService.darDeAltaFactor(datos);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(FactorResumenDTO.from(creado));
    }
}
