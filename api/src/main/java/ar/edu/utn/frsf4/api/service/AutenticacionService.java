package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.service.auth.EstrategiaAutenticacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio de autenticación y gestión de sesiones activas (CU001).
 * Actúa como contexto del patrón Strategy seleccionando la estrategia según el perfil de acceso.
 */
@Service
public class AutenticacionService {

    private final Map<TipoAcceso, EstrategiaAutenticacion> estrategias;
    private final Map<String, SesionAutenticadaDTO> sesionesActivas = new ConcurrentHashMap<>();

    public AutenticacionService(List<EstrategiaAutenticacion> listaEstrategias) {
        this.estrategias = new EnumMap<>(TipoAcceso.class);
        for (EstrategiaAutenticacion estrategia : listaEstrategias) {
            this.estrategias.put(estrategia.tipoSoportado(), estrategia);
        }
    }

    @Transactional(readOnly = true)
    public SesionAutenticadaDTO iniciarSesion(LoginRequestDTO solicitud) {
        if (solicitud == null || solicitud.getTipoAcceso() == null) {
            throw new IllegalArgumentException("Debe seleccionar el tipo de acceso.");
        }

        EstrategiaAutenticacion estrategia = estrategias.get(solicitud.getTipoAcceso());
        if (estrategia == null) {
            throw new IllegalArgumentException("Tipo de acceso no soportado.");
        }

        SesionAutenticadaDTO sesion = estrategia.autenticar(solicitud);
        String token = UUID.randomUUID().toString();
        sesion.setToken(token);
        sesionesActivas.put(token, sesion);

        return sesion;
    }

    public void cerrarSesion(String token) {
        if (token != null && !token.isBlank()) {
            sesionesActivas.remove(token.trim());
        }
    }

    public SesionAutenticadaDTO obtenerSesion(String token) {
        if (token == null || token.isBlank()) {
            throw new AutenticacionException("No existe una sesión activa.");
        }
        return Optional.ofNullable(sesionesActivas.get(token.trim()))
                .orElseThrow(() -> new AutenticacionException("La sesión ha expirado o no es válida."));
    }

    /**
     * Resuelve el usuario consultor asociado al token, o devuelve un valor por defecto
     * si se invoca un endpoint sin cabecera de autenticación.
     */
    public String resolverUsuarioConsultor(String token, String usuarioPorDefecto) {
        if (token == null || token.isBlank()) {
            return usuarioPorDefecto;
        }
        SesionAutenticadaDTO sesion = sesionesActivas.get(token.trim());
        if (sesion != null && sesion.getTipoAcceso() == TipoAcceso.CONSULTOR && sesion.getUsuario() != null) {
            return sesion.getUsuario();
        }
        return usuarioPorDefecto;
    }
}
