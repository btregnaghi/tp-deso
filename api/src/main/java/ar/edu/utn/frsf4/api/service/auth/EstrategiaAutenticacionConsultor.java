package ar.edu.utn.frsf4.api.service.auth;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.UsuarioConsultor;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Estrategia de autenticación para el perfil Consultor (CU001 - Flujo principal).
 */
@Component
public class EstrategiaAutenticacionConsultor implements EstrategiaAutenticacion {

    private static final int MAX_LONGITUD_USUARIO = 15;
    private static final int MAX_LONGITUD_CONTRASENA = 20;
    private static final String MENSAJE_CREDENCIALES_INVALIDAS = "El usuario o la contraseña no son válidos";

    private final ProveedorIdentidadLdap proveedorIdentidadLdap;

    public EstrategiaAutenticacionConsultor(ProveedorIdentidadLdap proveedorIdentidadLdap) {
        this.proveedorIdentidadLdap = proveedorIdentidadLdap;
    }

    @Override
    public TipoAcceso tipoSoportado() {
        return TipoAcceso.CONSULTOR;
    }

    @Override
    public SesionAutenticadaDTO autenticar(LoginRequestDTO solicitud) {
        if (solicitud.getUsuario() == null || solicitud.getUsuario().isBlank()
                || solicitud.getContrasena() == null || solicitud.getContrasena().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar el nombre de usuario y la contraseña.");
        }

        // Requerimiento especial CU001: el identificador de usuario es SIEMPRE en mayúsculas.
        String usuarioNormalizado = solicitud.getUsuario().trim().toUpperCase(Locale.ROOT);
        String contrasena = solicitud.getContrasena();

        if (usuarioNormalizado.length() > MAX_LONGITUD_USUARIO
                || contrasena.length() > MAX_LONGITUD_CONTRASENA) {
            throw new AutenticacionException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        UsuarioConsultor consultor = proveedorIdentidadLdap
                .autenticar(usuarioNormalizado, contrasena)
                .orElseThrow(() -> new AutenticacionException(MENSAJE_CREDENCIALES_INVALIDAS));

        SesionAutenticadaDTO sesion = new SesionAutenticadaDTO();
        sesion.setTipoAcceso(TipoAcceso.CONSULTOR);
        sesion.setUsuario(consultor.getUsuario());
        sesion.setNombreCompleto(consultor.getNombreCompleto());
        return sesion;
    }
}
