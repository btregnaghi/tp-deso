package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.service.AutenticacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticacionService autenticacionService;

    public AuthController(AutenticacionService autenticacionService) {
        this.autenticacionService = autenticacionService;
    }

    // CU001: autenticar usuario (consultor o candidato).
    @PostMapping("/login")
    public ResponseEntity<SesionAutenticadaDTO> iniciarSesion(
            @Valid @RequestBody LoginRequestDTO solicitud) {

        return ResponseEntity.ok(autenticacionService.iniciarSesion(solicitud));
    }

    // CU001: cerrar sesión e invalidar el token en el backend.
    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {

        autenticacionService.cerrarSesion(token);
        return ResponseEntity.noContent().build();
    }

    // Verificar sesión activa.
    @GetMapping("/sesion")
    public ResponseEntity<SesionAutenticadaDTO> obtenerSesion(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {

        return ResponseEntity.ok(autenticacionService.obtenerSesion(token));
    }
}
