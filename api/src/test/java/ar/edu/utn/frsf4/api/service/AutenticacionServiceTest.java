package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Evaluacion;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.UsuarioConsultor;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import ar.edu.utn.frsf4.api.repository.UsuarioConsultorRepository;
import ar.edu.utn.frsf4.api.service.auth.EstrategiaAutenticacionCandidato;
import ar.edu.utn.frsf4.api.service.auth.EstrategiaAutenticacionConsultor;
import ar.edu.utn.frsf4.api.service.auth.LdapOrganizacionAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutenticacionServiceTest {

    @Mock
    private UsuarioConsultorRepository usuarioConsultorRepository;

    @Mock
    private CuestionarioRepository cuestionarioRepository;

    private AutenticacionService autenticacionService;

    @BeforeEach
    void configurar() {
        LdapOrganizacionAdapter ldapAdapter = new LdapOrganizacionAdapter(usuarioConsultorRepository);
        EstrategiaAutenticacionConsultor estrategiaConsultor = new EstrategiaAutenticacionConsultor(ldapAdapter);
        EstrategiaAutenticacionCandidato estrategiaCandidato = new EstrategiaAutenticacionCandidato(cuestionarioRepository);
        autenticacionService = new AutenticacionService(List.of(estrategiaConsultor, estrategiaCandidato));
    }

    @Test
    void iniciarSesionConsultor_credencialesValidasEnMinusculas_normalizaYCreaSesion() {
        UsuarioConsultor consultor = new UsuarioConsultor(
                "ADMIN",
                LdapOrganizacionAdapter.calcularSha256("Admin2026"),
                "Administrador del Sistema",
                true
        );
        when(usuarioConsultorRepository.findByUsuarioIgnoreCaseAndActivoTrue("ADMIN"))
                .thenReturn(Optional.of(consultor));

        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CONSULTOR);
        solicitud.setUsuario("  admin  ");
        solicitud.setContrasena("Admin2026");

        SesionAutenticadaDTO sesion = autenticacionService.iniciarSesion(solicitud);

        assertNotNull(sesion.getToken());
        assertEquals(TipoAcceso.CONSULTOR, sesion.getTipoAcceso());
        assertEquals("ADMIN", sesion.getUsuario());
        assertEquals("Administrador del Sistema", sesion.getNombreCompleto());
        assertEquals(sesion, autenticacionService.obtenerSesion(sesion.getToken()));
        assertEquals("ADMIN", autenticacionService.resolverUsuarioConsultor(sesion.getToken(), "CONSULTOR_PRUEBA"));
    }

    @Test
    void iniciarSesionConsultor_contrasenaIncorrecta_lanzaAutenticacionException() {
        UsuarioConsultor consultor = new UsuarioConsultor(
                "ADMIN",
                LdapOrganizacionAdapter.calcularSha256("Admin2026"),
                "Administrador",
                true
        );
        when(usuarioConsultorRepository.findByUsuarioIgnoreCaseAndActivoTrue("ADMIN"))
                .thenReturn(Optional.of(consultor));

        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CONSULTOR);
        solicitud.setUsuario("admin");
        solicitud.setContrasena("incorrecta");

        AutenticacionException ex = assertThrows(
                AutenticacionException.class,
                () -> autenticacionService.iniciarSesion(solicitud)
        );
        assertEquals("El usuario o la contraseña no son válidos", ex.getMessage());
    }

    @Test
    void iniciarSesionConsultor_superaLongitudMaximaLdap_lanzaAutenticacionExceptionSinConsultarLdap() {
        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CONSULTOR);
        solicitud.setUsuario("USUARIO_DEMASIADO_LARGO");
        solicitud.setContrasena("clave");

        assertThrows(AutenticacionException.class, () -> autenticacionService.iniciarSesion(solicitud));
        verifyNoInteractions(usuarioConsultorRepository);
    }

    @Test
    void iniciarSesionConsultor_camposVacios_lanzaIllegalArgumentException() {
        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CONSULTOR);
        solicitud.setUsuario(" ");
        solicitud.setContrasena("Admin2026");

        assertThrows(IllegalArgumentException.class, () -> autenticacionService.iniciarSesion(solicitud));
    }

    @Test
    void iniciarSesionCandidato_conCuestionarioActivoYClaveCorrecta_retornaSesion() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Puesto puesto = new Puesto("DBA01", "Administrador de bases de datos", "Desc", empresa);
        Evaluacion evaluacion = new Evaluacion("EV-DBA01-1", puesto, 60, 5);

        Candidato candidato = new Candidato(1009, "Silva", "Ana", TipoDocumento.PP, 7812345,
                null, null, null, null, null);
        candidato.setId(9L);

        Cuestionario cuestionario = new Cuestionario(candidato, "Hx7kPq2m", EstadoCuestionario.ACTIVO);
        cuestionario.setId(99L);
        cuestionario.setEvaluacion(evaluacion);

        when(cuestionarioRepository.buscarVigentesPorDocumentoCandidato(
                eq(TipoDocumento.PP), eq(7812345), anyList()))
                .thenReturn(List.of(cuestionario));

        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CANDIDATO);
        solicitud.setTipoDocumento(TipoDocumento.PP);
        solicitud.setNumeroDocumento("7812345");
        solicitud.setClave("Hx7kPq2m");

        SesionAutenticadaDTO sesion = autenticacionService.iniciarSesion(solicitud);

        assertNotNull(sesion.getToken());
        assertEquals(TipoAcceso.CANDIDATO, sesion.getTipoAcceso());
        assertEquals("Silva, Ana", sesion.getNombreCompleto());
        assertEquals(9L, sesion.getCandidatoId());
        assertEquals(99L, sesion.getCuestionarioId());
        assertEquals(EstadoCuestionario.ACTIVO, sesion.getEstadoCuestionario());
        assertEquals("Administrador de bases de datos", sesion.getPuestoNombre());
        assertEquals("Sistemas del Litoral S.A.", sesion.getEmpresaNombre());
        // Token de candidato no debe figurar como usuario consultor en auditoría
        assertEquals("FALLBACK", autenticacionService.resolverUsuarioConsultor(sesion.getToken(), "FALLBACK"));
    }

    @Test
    void iniciarSesionCandidato_claveIncorrectaODocumentoNoNumerico_lanzaAutenticacionException() {
        LoginRequestDTO docInvalido = new LoginRequestDTO();
        docInvalido.setTipoAcceso(TipoAcceso.CANDIDATO);
        docInvalido.setTipoDocumento(TipoDocumento.DNI);
        docInvalido.setNumeroDocumento("ABC123");
        docInvalido.setClave("Hx7kPq2m");

        AutenticacionException exDoc = assertThrows(
                AutenticacionException.class,
                () -> autenticacionService.iniciarSesion(docInvalido)
        );
        assertEquals("Los datos ingresados no son válidos o no existe un cuestionario para el Candidato",
                exDoc.getMessage());

        when(cuestionarioRepository.buscarVigentesPorDocumentoCandidato(
                eq(TipoDocumento.DNI), eq(42999000), anyList()))
                .thenReturn(List.of());

        LoginRequestDTO sinCuestionario = new LoginRequestDTO();
        sinCuestionario.setTipoAcceso(TipoAcceso.CANDIDATO);
        sinCuestionario.setTipoDocumento(TipoDocumento.DNI);
        sinCuestionario.setNumeroDocumento("42999000");
        sinCuestionario.setClave("Mv3sJd8e");

        assertThrows(AutenticacionException.class, () -> autenticacionService.iniciarSesion(sinCuestionario));
    }

    @Test
    void cerrarSesion_invalidaElTokenActivo() {
        UsuarioConsultor consultor = new UsuarioConsultor(
                "GARCIA",
                LdapOrganizacionAdapter.calcularSha256("Garcia2026"),
                "Consultor García",
                true
        );
        when(usuarioConsultorRepository.findByUsuarioIgnoreCaseAndActivoTrue("GARCIA"))
                .thenReturn(Optional.of(consultor));

        LoginRequestDTO solicitud = new LoginRequestDTO();
        solicitud.setTipoAcceso(TipoAcceso.CONSULTOR);
        solicitud.setUsuario("GARCIA");
        solicitud.setContrasena("Garcia2026");

        SesionAutenticadaDTO sesion = autenticacionService.iniciarSesion(solicitud);
        autenticacionService.cerrarSesion(sesion.getToken());

        assertThrows(AutenticacionException.class, () -> autenticacionService.obtenerSesion(sesion.getToken()));
        assertEquals("CONSULTOR_PRUEBA",
                autenticacionService.resolverUsuarioConsultor(sesion.getToken(), "CONSULTOR_PRUEBA"));
    }

    @Test
    void iniciarSesion_sinTipoAcceso_lanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> autenticacionService.iniciarSesion(null));
        assertThrows(IllegalArgumentException.class, () -> autenticacionService.iniciarSesion(new LoginRequestDTO()));
    }
}
