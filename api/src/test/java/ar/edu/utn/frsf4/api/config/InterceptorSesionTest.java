package ar.edu.utn.frsf4.api.config;

import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.service.AutenticacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InterceptorSesionTest {

    private final AutenticacionService autenticacionService = mock(AutenticacionService.class);
    private final InterceptorSesion interceptor = new InterceptorSesion(autenticacionService);

    private boolean pedir(String metodo, String ruta, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, ruta);
        if (token != null) {
            request.addHeader("X-Auth-Token", token);
        }
        return interceptor.preHandle(request, new MockHttpServletResponse(), new Object());
    }

    private String sesion(TipoAcceso tipo, Long cuestionarioId) {
        SesionAutenticadaDTO sesion = new SesionAutenticadaDTO();
        sesion.setTipoAcceso(tipo);
        sesion.setCuestionarioId(cuestionarioId);
        doReturn(sesion).when(autenticacionService).obtenerSesion("token-valido");
        return "token-valido";
    }

    @BeforeEach
    void sinSesionesPorDefecto() {
        // Como el service real: token ausente o desconocido lanza excepción.
        when(autenticacionService.obtenerSesion(any()))
                .thenThrow(new AutenticacionException("La sesión ha expirado o no es válida."));
    }

    @Test
    void sinToken_rechaza() {
        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/evaluaciones", null));
    }

    @Test
    void tokenInexistente_rechaza() {
        assertThrows(AutenticacionException.class, () -> pedir("GET", "/api/preguntas", "inventado"));
    }

    @Test
    void consultor_accedeASusRutasPeroNoAResponderCuestionarios() {
        String token = sesion(TipoAcceso.CONSULTOR, null);
        assertTrue(pedir("POST", "/api/evaluaciones", token));
        assertTrue(pedir("DELETE", "/api/preguntas/4", token));
        assertTrue(pedir("POST", "/api/cuestionarios/validar-candidatos", token));

        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/cuestionarios/15/iniciar", token));
        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/cuestionarios/15/bloques/1/responder", token));
    }

    @Test
    void candidato_accedeSoloASuCuestionario() {
        String token = sesion(TipoAcceso.CANDIDATO, 15L);
        assertTrue(pedir("POST", "/api/cuestionarios/15/iniciar", token));
        assertTrue(pedir("GET", "/api/cuestionarios/15/bloques/2", token));
        assertTrue(pedir("POST", "/api/cuestionarios/15/bloques/2/responder", token));
        assertTrue(pedir("POST", "/api/cuestionarios/15/expirar", token));

        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/cuestionarios/16/iniciar", token));
        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/evaluaciones", token));
        assertThrows(AutenticacionException.class, () -> pedir("POST", "/api/cuestionarios/validar-candidatos", token));
    }
}
