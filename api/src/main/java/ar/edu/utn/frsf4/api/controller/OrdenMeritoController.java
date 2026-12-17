package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.EvaluacionOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.OrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.service.AutenticacionService;
import ar.edu.utn.frsf4.api.service.OrdenMeritoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orden-merito")
public class OrdenMeritoController {

    private final OrdenMeritoService ordenMeritoService;
    private final AutenticacionService autenticacionService;

    public OrdenMeritoController(OrdenMeritoService ordenMeritoService,
                                 AutenticacionService autenticacionService) {
        this.ordenMeritoService = ordenMeritoService;
        this.autenticacionService = autenticacionService;
    }

    @GetMapping("/puestos")
    public ResponseEntity<List<PuestoOrdenMeritoDTO>> buscarPuestosParaOrdenMerito(
            @RequestParam(required = false) Long idEmpresa,
            @RequestParam(required = false) String nombrePuesto,
            @RequestParam(required = false) String codigo) {

        return ResponseEntity.ok(
                ordenMeritoService.buscarPuestosParaOrdenMerito(
                        idEmpresa,
                        nombrePuesto,
                        codigo
                )
        );
    }

    @GetMapping("/puestos/{idPuesto}/evaluaciones")
    public ResponseEntity<List<EvaluacionOrdenMeritoDTO>> obtenerEvaluacionesPorPuesto(
            @PathVariable Long idPuesto) {

        return ResponseEntity.ok(
                ordenMeritoService.obtenerEvaluacionesPorPuesto(idPuesto)
        );
    }

    @GetMapping("/puestos/{idPuesto}")
    public ResponseEntity<OrdenMeritoDTO> obtenerOrdenMerito(
            @PathVariable Long idPuesto,
            @RequestParam(required = false) Long idEvaluacion,
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {

        // CU028: "emitido por" es el consultor logueado (CU001).
        String consultor = autenticacionService.resolverUsuarioConsultor(token, "Consultor");

        return ResponseEntity.ok(
                ordenMeritoService.generarOrdenMerito(
                        idPuesto,
                        idEvaluacion,
                        consultor
                )
        );
    }
}
