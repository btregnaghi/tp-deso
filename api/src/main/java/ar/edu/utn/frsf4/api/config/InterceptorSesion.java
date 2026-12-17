package ar.edu.utn.frsf4.api.config;

import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.service.AutenticacionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// CU001: exige sesión válida y el rol que corresponde a cada ruta.
@Component
public class InterceptorSesion implements HandlerInterceptor {

    private static final Pattern RUTA_CANDIDATO = Pattern.compile(
            "^/api/cuestionarios/(\\d+)/(iniciar|expirar|bloques/\\d+(/responder)?)$");

    private final AutenticacionService autenticacionService;

    public InterceptorSesion(AutenticacionService autenticacionService) {
        this.autenticacionService = autenticacionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        SesionAutenticadaDTO sesion = autenticacionService.obtenerSesion(request.getHeader("X-Auth-Token"));
        Matcher ruta = RUTA_CANDIDATO.matcher(request.getRequestURI());

        boolean permitido = ruta.matches()
                ? sesion.getTipoAcceso() == TipoAcceso.CANDIDATO
                        && ruta.group(1).equals(String.valueOf(sesion.getCuestionarioId()))
                : sesion.getTipoAcceso() == TipoAcceso.CONSULTOR;

        if (!permitido) {
            throw new AutenticacionException("No tiene permiso para acceder a este recurso.");
        }
        return true;
    }
}
