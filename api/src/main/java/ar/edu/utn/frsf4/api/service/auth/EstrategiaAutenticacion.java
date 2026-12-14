package ar.edu.utn.frsf4.api.service.auth;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;

/**
 * Patrón de comportamiento Strategy: encapsula la lógica de autenticación
 * correspondiente a cada perfil de acceso del sistema (CU001).
 */
public interface EstrategiaAutenticacion {

    TipoAcceso tipoSoportado();

    SesionAutenticadaDTO autenticar(LoginRequestDTO solicitud);
}
