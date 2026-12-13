package ar.edu.utn.frsf4.api.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.edu.utn.frsf4.api.dto.CuestionarioDTO;
import ar.edu.utn.frsf4.api.dto.ValidarCandidatosRequestDTO;
import ar.edu.utn.frsf4.api.dto.ValidarCandidatosResponseDTO;
import ar.edu.utn.frsf4.api.service.CuestionarioService;

@RestController
@RequestMapping("/api/cuestionarios")
public class CuestionarioController {

    private final CuestionarioService cuestionarioService;

    public CuestionarioController(
            CuestionarioService cuestionarioService) {

        this.cuestionarioService = cuestionarioService;
    }

    @PostMapping("/validar-candidatos")
    public ResponseEntity<ValidarCandidatosResponseDTO>
            validarCandidatos(
                @RequestBody ValidarCandidatosRequestDTO solicitud) {

        ValidarCandidatosResponseDTO respuesta =
                cuestionarioService.validarCandidatos(
                    solicitud.getIdsCandidatos()
                );

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping("/{idCuestionario}/iniciar")    
    public ResponseEntity<CuestionarioDTO.Inicio>
            iniciarCuestionario(
                @PathVariable Long idCuestionario) {

                    CuestionarioDTO.Inicio respuesta =
                        cuestionarioService.iniciarCuestionario(idCuestionario);

                        return ResponseEntity.ok(respuesta);
                }


    @GetMapping("/{idCuestionario}/bloques/{numeroBloque}")
    public ResponseEntity<CuestionarioDTO.Bloque>
            obtenerBloque(@PathVariable Long idCuestionario,@PathVariable Integer numeroBloque){
                    
                    CuestionarioDTO.Bloque bloque = cuestionarioService.obtenerBloque(idCuestionario, numeroBloque);
                    
                    return  ResponseEntity.ok(bloque);
                }

    @PostMapping("/{idCuestionario}/bloques/{numeroBloque}/responder")
    public ResponseEntity<Void> 
            guardarBloque(@PathVariable Long idCuestionario, 
                        @PathVariable Integer numeroBloque, 
                        @RequestBody Map<Long, List<Long>> respuestas){
                            cuestionarioService.guardarRespuestasBloque(idCuestionario, numeroBloque, respuestas);
                            
                            return ResponseEntity.ok().build();
                        }

    @PostMapping("/{idCuestionario}/expirar")
    public ResponseEntity<Void>
            expirar(@PathVariable Long idCuestionario){
                cuestionarioService.finalizarPorTiempoAgotado(idCuestionario);

                return ResponseEntity.ok().build();
            }
}