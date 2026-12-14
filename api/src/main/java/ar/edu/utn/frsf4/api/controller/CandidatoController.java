
package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.CandidatoDTO;
import ar.edu.utn.frsf4.api.dto.ResultadoImportacionDTO;
import ar.edu.utn.frsf4.api.service.CandidatoService;
import ar.edu.utn.frsf4.api.service.ImportacionCandidatoService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/candidatos")
public class CandidatoController {

    private final CandidatoService candidatoService;
    private final ImportacionCandidatoService importacionCandidatoService;

    public CandidatoController(
            CandidatoService candidatoService,
            ImportacionCandidatoService importacionCandidatoService) {
        this.candidatoService = candidatoService;
        this.importacionCandidatoService = importacionCandidatoService;
    }

    @GetMapping
    public List<CandidatoDTO> buscarCandidatos(
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer nroCandidato) {

        return candidatoService.buscarCandidatos(
                apellido,
                nombre,
                nroCandidato
        );
    }

    // CU006: importar candidatos desde archivo CSV.
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoImportacionDTO> importarCandidatos(
            @RequestParam("archivo") MultipartFile archivo) {

        return ResponseEntity.ok(importacionCandidatoService.importarCandidatos(archivo));
    }
}
