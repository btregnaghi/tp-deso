package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaCompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompetenciaServiceTest {

    @Mock
    private CompetenciaRepository competenciaRepository;

    @InjectMocks
    private CompetenciaService competenciaService;

    @Test
    void debeObtenerCompetenciasActivas() {

        Competencia competencia = new Competencia();
        competencia.setId(1L);
        competencia.setNombre("Desarrollo");

        when(competenciaRepository.findByFechaBajaIsNull())
                .thenReturn(List.of(competencia));

        List<CompetenciaDTO> resultado =
                competenciaService.obtenerCompetenciasActivas();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("Desarrollo", resultado.get(0).getNombre());

        verify(competenciaRepository).findByFechaBajaIsNull();
    }

    @Test
    void debeRetornarListaVaciaSiNoHayCompetencias() {

        when(competenciaRepository.findByFechaBajaIsNull())
                .thenReturn(List.of());

        List<CompetenciaDTO> resultado =
                competenciaService.obtenerCompetenciasActivas();

        assertTrue(resultado.isEmpty());

        verify(competenciaRepository).findByFechaBajaIsNull();
    }

    @Test
    void debeObtenerCompetenciasParaSelectOrdenadas() {
        Competencia comp1 = new Competencia("COMP02", "BASES DE DATOS", "SQL", TipoCompetencia.TECNICA);
        comp1.setId(2L);
        Competencia comp2 = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        comp2.setId(1L);

        when(competenciaRepository.findByFechaBajaIsNullOrderByNombreAsc())
                .thenReturn(List.of(comp1, comp2));

        List<CompetenciaDTO> resultado = competenciaService.obtenerCompetenciasParaSelect();

        assertEquals(2, resultado.size());
        assertEquals("BASES DE DATOS", resultado.get(0).getNombre());
        assertEquals("PROGRAMACION JAVA", resultado.get(1).getNombre());
        verify(competenciaRepository).findByFechaBajaIsNullOrderByNombreAsc();
    }

    @Test
    void debeListarCompetenciasNormalizandoFiltros() {
        Competencia comp = new Competencia("COMP01", "PROGRAMACION JAVA", "POO Y SPRING", TipoCompetencia.TECNICA);
        comp.setId(1L);

        when(competenciaRepository.buscarActivasPorCriterios(null, "JAVA"))
                .thenReturn(List.of(comp));

        List<CompetenciaResumenDTO> resultado = competenciaService.listarCompetencias("   ", "  JAVA  ");

        assertEquals(1, resultado.size());
        assertEquals("COMP01", resultado.get(0).getCodigo());
        assertEquals("PROGRAMACION JAVA", resultado.get(0).getNombre());
        assertEquals(TipoCompetencia.TECNICA, resultado.get(0).getTipo());
        verify(competenciaRepository).buscarActivasPorCriterios(null, "JAVA");
    }

    @Test
    void debeListarCompetenciasFiltrandoPorCodigo() {
        Competencia comp = new Competencia("COMP01", "PROGRAMACION JAVA", "POO Y SPRING", TipoCompetencia.TECNICA);
        comp.setId(1L);

        when(competenciaRepository.buscarActivasPorCriterios("COMP01", null))
                .thenReturn(List.of(comp));

        List<CompetenciaResumenDTO> resultado = competenciaService.listarCompetencias(" COMP01 ", null);

        assertEquals(1, resultado.size());
        assertEquals("COMP01", resultado.get(0).getCodigo());
        verify(competenciaRepository).buscarActivasPorCriterios("COMP01", null);
    }

    @Test
    void darDeAltaCompetencia_conDatosValidos_normalizaAMayusculasYGuarda() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO(
                "  comp09  ",
                "  Arquitectura de Software  ",
                "  Diseño en capas y patrones  ",
                TipoCompetencia.TECNICA
        );

        when(competenciaRepository.existsByCodigoIgnoreCase("COMP09")).thenReturn(false);
        when(competenciaRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("ARQUITECTURA DE SOFTWARE"))
                .thenReturn(false);
        when(competenciaRepository.save(any(Competencia.class))).thenAnswer(invocacion -> {
            Competencia entidad = invocacion.getArgument(0);
            entidad.setId(9L);
            return entidad;
        });

        Competencia guardada = competenciaService.darDeAltaCompetencia(dto);

        ArgumentCaptor<Competencia> captor = ArgumentCaptor.forClass(Competencia.class);
        verify(competenciaRepository).save(captor.capture());

        Competencia enviada = captor.getValue();
        assertEquals("COMP09", enviada.getCodigo());
        assertEquals("ARQUITECTURA DE SOFTWARE", enviada.getNombre());
        assertEquals("DISEÑO EN CAPAS Y PATRONES", enviada.getDescripcion());
        assertEquals(TipoCompetencia.TECNICA, enviada.getTipo());
        assertNull(enviada.getFechaBaja());
        assertTrue(enviada.estaActiva());

        assertEquals(9L, guardada.getId());
    }

    @Test
    void darDeAltaCompetencia_siDatosSonNull_debeDetallarTodasLasOmisiones() {
        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> competenciaService.darDeAltaCompetencia(null)
        );

        assertTrue(excepcion.getMessage().contains("Código"));
        assertTrue(excepcion.getMessage().contains("Nombre"));
        assertTrue(excepcion.getMessage().contains("Descripción"));
        assertTrue(excepcion.getMessage().contains("Tipo"));
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void darDeAltaCompetencia_siFaltanCampos_debeDetallarTodasLasOmisiones() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO("  ", "COMPETENCIA", null, null);

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("Código"));
        assertTrue(excepcion.getMessage().contains("Descripción"));
        assertTrue(excepcion.getMessage().contains("Tipo"));
        assertFalse(excepcion.getMessage().contains("Nombre"));
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void darDeAltaCompetencia_siNombreEstaVacio_debeDetallarNombre() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO("COMP10", "   ", "DESCRIPCION", TipoCompetencia.ACTITUDINAL);

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("Nombre"));
        assertFalse(excepcion.getMessage().contains("Código"));
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void darDeAltaCompetencia_siSuperaLongitudesMaximas_debeLanzarExcepcion() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO(
                "C".repeat(51),
                "N".repeat(101),
                "D".repeat(256),
                TipoCompetencia.ACTITUDINAL
        );

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("50"));
        assertTrue(excepcion.getMessage().contains("100"));
        assertTrue(excepcion.getMessage().contains("255"));
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void darDeAltaCompetencia_siCodigoYaExiste_debeLanzarIllegalStateException() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO(
                "comp01",
                "NUEVA COMPETENCIA",
                "DESCRIPCION VALIDA",
                TipoCompetencia.TECNICA
        );

        when(competenciaRepository.existsByCodigoIgnoreCase("COMP01")).thenReturn(true);
        when(competenciaRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("NUEVA COMPETENCIA"))
                .thenReturn(false);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("código"));
        verify(competenciaRepository, never()).save(any());
    }

    @Test
    void darDeAltaCompetencia_siNombreActivoYaExiste_debeLanzarIllegalStateException() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO(
                "COMP99",
                "Programación Java",
                "DESCRIPCION VALIDA",
                TipoCompetencia.TECNICA
        );

        when(competenciaRepository.existsByCodigoIgnoreCase("COMP99")).thenReturn(false);
        when(competenciaRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("PROGRAMACIÓN JAVA"))
                .thenReturn(true);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("nombre"));
        verify(competenciaRepository, never()).save(any());
    }

    @Test
    void darDeAltaCompetencia_siCodigoYNombreYaExisten_debeInformarAmbos() {
        AltaCompetenciaDTO dto = new AltaCompetenciaDTO(
                "COMP01",
                "PROGRAMACIÓN JAVA",
                "DESCRIPCION VALIDA",
                TipoCompetencia.TECNICA
        );

        when(competenciaRepository.existsByCodigoIgnoreCase("COMP01")).thenReturn(true);
        when(competenciaRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("PROGRAMACIÓN JAVA"))
                .thenReturn(true);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> competenciaService.darDeAltaCompetencia(dto)
        );

        assertTrue(excepcion.getMessage().contains("código"));
        assertTrue(excepcion.getMessage().contains("nombre"));
        verify(competenciaRepository, never()).save(any());
    }
}
