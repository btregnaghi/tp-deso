package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.ValidarCandidatosResponseDTO;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.Genero;
import ar.edu.utn.frsf4.api.model.enums.NivelEscolaridad;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuestionarioServiceTest {

    @Mock
    private CuestionarioRepository cuestionarioRepository;

    @Mock
    private CandidatoRepository candidatoRepository;

    @InjectMocks
    private CuestionarioService cuestionarioService;

    @Test
    void validarCandidatos_todosHabilitadosYSinVigentes_puedeAvanzarTrue() {
        Candidato c = crearCandidato(13L, 1013, "Benítez", "Sofía", false);
        when(candidatoRepository.findAllById(List.of(13L))).thenReturn(List.of(c));
        when(cuestionarioRepository.buscarCandidatosConCuestionariosVigentes(
                eq(List.of(13L)),
                eq(List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO))))
                .thenReturn(List.of());

        ValidarCandidatosResponseDTO resp = cuestionarioService.validarCandidatos(List.of(13L, 13L));

        assertTrue(resp.isPuedeAvanzar());
        assertTrue(resp.getCandidatosBloqueados().isEmpty());
    }

    @Test
    void validarCandidatos_conBloqueados_puedeAvanzarFalseYListaBloqueados() {
        Candidato c = crearCandidato(9L, 1009, "Silva", "Ana", false);
        when(candidatoRepository.findAllById(List.of(9L))).thenReturn(List.of(c));
        when(cuestionarioRepository.buscarCandidatosConCuestionariosVigentes(eq(List.of(9L)), anyList()))
                .thenReturn(List.of(c));

        ValidarCandidatosResponseDTO resp = cuestionarioService.validarCandidatos(List.of(9L));

        assertFalse(resp.isPuedeAvanzar());
        assertEquals(1, resp.getCandidatosBloqueados().size());
        assertEquals("Silva", resp.getCandidatosBloqueados().get(0).getApellido());
    }

    @Test
    void validarCandidatos_conErroresDeEntradaOEstado_lanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(null));
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(Arrays.asList(13L, null)));
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(List.of(0L)));

        when(candidatoRepository.findAllById(List.of(13L, 99L)))
                .thenReturn(List.of(crearCandidato(13L, 1013, "Benítez", "Sofía", false)));
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(List.of(13L, 99L)));

        Candidato eliminado = crearCandidato(15L, 1015, "Herrera", "Paula", true);
        when(candidatoRepository.findAllById(List.of(15L))).thenReturn(List.of(eliminado));
        assertThrows(IllegalArgumentException.class, () -> cuestionarioService.validarCandidatos(List.of(15L)));

        verifyNoInteractions(cuestionarioRepository);
    }

    private Candidato crearCandidato(Long id, Integer nro, String apellido, String nombre, boolean eliminado) {
        Candidato c = new Candidato(
                nro, apellido, nombre, TipoDocumento.DNI, 38000000,
                LocalDate.of(1995, 1, 1), Genero.M, "Argentina", "a@mail.com",
                NivelEscolaridad.UNIVERSITARIO_COMPLETO
        );
        c.setId(id);
        c.setEliminado(eliminado);
        return c;
    }
}
