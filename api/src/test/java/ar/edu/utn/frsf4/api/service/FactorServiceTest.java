package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaFactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.FactorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FactorServiceTest {

    @Mock
    private FactorRepository factorRepository;

    @Mock
    private CompetenciaRepository competenciaRepository;

    @InjectMocks
    private FactorService factorService;

    @Test
    void debeObtenerFactoresActivos() {

        Competencia competencia = new Competencia();
        competencia.setId(1L);
        competencia.setNombre("Desarrollo");

        Factor factor = new Factor();
        factor.setId(2L);
        factor.setNombre("Calidad de código");
        factor.setCompetencia(competencia);

        when(factorRepository.findByFechaBajaIsNull())
                .thenReturn(List.of(factor));

        List<FactorDTO> resultado =
                factorService.obtenerFactoresActivos();

        assertEquals(1, resultado.size());
        assertEquals(2L, resultado.get(0).getId());
        assertEquals("Calidad de código",
                resultado.get(0).getNombre());
        assertEquals(1L, resultado.get(0).getCompetenciaId());

        verify(factorRepository).findByFechaBajaIsNull();
    }

    @Test
    void debeRetornarListaVaciaSiNoHayFactores() {

        when(factorRepository.findByFechaBajaIsNull())
                .thenReturn(List.of());

        List<FactorDTO> resultado =
                factorService.obtenerFactoresActivos();

        assertTrue(resultado.isEmpty());

        verify(factorRepository).findByFechaBajaIsNull();
    }

    @Test
    void debeObtenerFactoresParaSelectSinYConCompetencia() {
        Competencia comp = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        Factor factor = new Factor("COMP01-F01", "EXCEPCIONES", "TRY CATCH", 1, comp);
        factor.setId(2L);

        when(factorRepository.findByFechaBajaIsNullOrderByNombreAsc()).thenReturn(List.of(factor));
        when(factorRepository.findByCompetenciaIdAndFechaBajaIsNullOrderByNombreAsc(1L))
                .thenReturn(List.of(factor));

        List<FactorDTO> todos = factorService.obtenerFactoresParaSelect(null);
        List<FactorDTO> porCompetencia = factorService.obtenerFactoresParaSelect(1L);

        assertEquals(1, todos.size());
        assertEquals(1, porCompetencia.size());
        assertEquals("EXCEPCIONES", porCompetencia.get(0).getNombre());
        verify(factorRepository).findByFechaBajaIsNullOrderByNombreAsc();
        verify(factorRepository).findByCompetenciaIdAndFechaBajaIsNullOrderByNombreAsc(1L);
    }

    @Test
    void debeListarFactoresConDetalle() {
        Competencia comp = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        Factor factor = new Factor("COMP01-F01", "POO", "CLASES Y OBJETOS", 1, comp);
        factor.setId(10L);

        when(factorRepository.buscarActivosConCompetenciaOrdenados(1L)).thenReturn(List.of(factor));

        List<FactorResumenDTO> resultado = factorService.listarFactores(1L);

        assertEquals(1, resultado.size());
        assertEquals("COMP01-F01", resultado.get(0).getCodigo());
        assertEquals(1, resultado.get(0).getNroOrden());
        assertEquals("JAVA", resultado.get(0).getCompetenciaNombre());
        verify(factorRepository).buscarActivosConCompetenciaOrdenados(1L);
    }

    @Test
    void darDeAltaFactor_conDatosValidos_normalizaAMayusculasYGuarda() {
        Competencia competencia = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        competencia.setId(1L);

        AltaFactorDTO dto = new AltaFactorDTO(
                "  comp01-f03  ",
                "  Streams y Lambdas  ",
                "  Uso de API Stream en Java  ",
                1L,
                3
        );

        when(competenciaRepository.findById(1L)).thenReturn(Optional.of(competencia));
        when(factorRepository.existsByCodigoIgnoreCase("COMP01-F03")).thenReturn(false);
        when(factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("STREAMS Y LAMBDAS")).thenReturn(false);
        when(factorRepository.existsByCompetenciaIdAndNroOrdenAndFechaBajaIsNull(1L, 3)).thenReturn(false);
        when(factorRepository.save(any(Factor.class))).thenAnswer(inv -> {
            Factor f = inv.getArgument(0);
            f.setId(14L);
            return f;
        });

        Factor guardado = factorService.darDeAltaFactor(dto);

        ArgumentCaptor<Factor> captor = ArgumentCaptor.forClass(Factor.class);
        verify(factorRepository).save(captor.capture());

        Factor enviado = captor.getValue();
        assertEquals("COMP01-F03", enviado.getCodigo());
        assertEquals("STREAMS Y LAMBDAS", enviado.getNombre());
        assertEquals("USO DE API STREAM EN JAVA", enviado.getDescripcion());
        assertEquals(3, enviado.getNroOrden());
        assertEquals(1L, enviado.getCompetencia().getId());
        assertNull(enviado.getFechaBaja());
        assertTrue(enviado.estaActivo());
        assertEquals(14L, guardado.getId());
    }

    @Test
    void darDeAltaFactor_siDatosSonNull_debeDetallarTodasLasOmisiones() {
        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> factorService.darDeAltaFactor(null)
        );

        assertTrue(excepcion.getMessage().contains("Código"));
        assertTrue(excepcion.getMessage().contains("Nombre"));
        assertTrue(excepcion.getMessage().contains("Descripción"));
        assertTrue(excepcion.getMessage().contains("Competencia"));
        assertTrue(excepcion.getMessage().contains("Nro de orden"));
        verifyNoInteractions(competenciaRepository, factorRepository);
    }

    @Test
    void darDeAltaFactor_siFaltanCampos_debeDetallarTodasLasOmisiones() {
        AltaFactorDTO dto = new AltaFactorDTO(" ", " ", null, null, null);

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("Código"));
        assertTrue(excepcion.getMessage().contains("Nombre"));
        assertTrue(excepcion.getMessage().contains("Descripción"));
        assertTrue(excepcion.getMessage().contains("Competencia"));
        assertTrue(excepcion.getMessage().contains("Nro de orden"));
        verifyNoInteractions(competenciaRepository, factorRepository);
    }

    @Test
    void darDeAltaFactor_siSuperaLongitudesONumerosInvalidos_debeLanzarExcepcion() {
        AltaFactorDTO dto = new AltaFactorDTO(
                "C".repeat(51),
                "N".repeat(101),
                "D".repeat(256),
                0L,
                0
        );

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("50"));
        assertTrue(excepcion.getMessage().contains("100"));
        assertTrue(excepcion.getMessage().contains("255"));
        assertTrue(excepcion.getMessage().contains("competencia"));
        assertTrue(excepcion.getMessage().contains("orden"));
        verifyNoInteractions(competenciaRepository, factorRepository);
    }

    @Test
    void darDeAltaFactor_siCompetenciaNoExiste_debeLanzarNoSuchElementException() {
        AltaFactorDTO dto = new AltaFactorDTO("F01", "FACTOR", "DESC", 99L, 1);
        when(competenciaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> factorService.darDeAltaFactor(dto));
        verify(factorRepository, never()).save(any());
    }

    @Test
    void darDeAltaFactor_siCompetenciaDadaDeBaja_debeLanzarIllegalStateException() {
        Competencia competenciaBaja = new Competencia("COMP08", "COBOL", "LEGACY", TipoCompetencia.TECNICA);
        competenciaBaja.setId(8L);
        competenciaBaja.setFechaBaja(LocalDate.of(2026, 9, 15));

        AltaFactorDTO dto = new AltaFactorDTO("COMP08-F02", "ARCHIVOS", "VSAM", 8L, 2);
        when(competenciaRepository.findById(8L)).thenReturn(Optional.of(competenciaBaja));

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("dada de baja"));
        verify(factorRepository, never()).save(any());
    }

    @Test
    void darDeAltaFactor_siCodigoYaExiste_debeLanzarIllegalStateException() {
        Competencia comp = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        AltaFactorDTO dto = new AltaFactorDTO("COMP01-F01", "NUEVO", "DESC", 1L, 3);

        when(competenciaRepository.findById(1L)).thenReturn(Optional.of(comp));
        when(factorRepository.existsByCodigoIgnoreCase("COMP01-F01")).thenReturn(true);
        when(factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("NUEVO")).thenReturn(false);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("código"));
        verify(factorRepository, never()).save(any());
    }

    @Test
    void darDeAltaFactor_siNombreActivoYaExiste_debeLanzarIllegalStateException() {
        Competencia comp = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        AltaFactorDTO dto = new AltaFactorDTO("COMP01-F99", "Manejo de excepciones", "DESC", 1L, 3);

        when(competenciaRepository.findById(1L)).thenReturn(Optional.of(comp));
        when(factorRepository.existsByCodigoIgnoreCase("COMP01-F99")).thenReturn(false);
        when(factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("MANEJO DE EXCEPCIONES")).thenReturn(true);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("nombre"));
        verify(factorRepository, never()).save(any());
    }

    @Test
    void darDeAltaFactor_siCodigoYNombreYaExisten_debeInformarAmbos() {
        Competencia comp = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        AltaFactorDTO dto = new AltaFactorDTO("COMP01-F01", "Manejo de excepciones", "DESC", 1L, 3);

        when(competenciaRepository.findById(1L)).thenReturn(Optional.of(comp));
        when(factorRepository.existsByCodigoIgnoreCase("COMP01-F01")).thenReturn(true);
        when(factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("MANEJO DE EXCEPCIONES")).thenReturn(true);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("código"));
        assertTrue(excepcion.getMessage().contains("nombre"));
        verify(factorRepository, never()).save(any());
    }

    @Test
    void darDeAltaFactor_siNroOrdenYaExisteEnCompetencia_debeLanzarIllegalStateException() {
        Competencia comp = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        AltaFactorDTO dto = new AltaFactorDTO("COMP01-F03", "STREAMS", "API STREAM", 1L, 2);

        when(competenciaRepository.findById(1L)).thenReturn(Optional.of(comp));
        when(factorRepository.existsByCodigoIgnoreCase("COMP01-F03")).thenReturn(false);
        when(factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull("STREAMS")).thenReturn(false);
        when(factorRepository.existsByCompetenciaIdAndNroOrdenAndFechaBajaIsNull(1L, 2)).thenReturn(true);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> factorService.darDeAltaFactor(dto)
        );

        assertTrue(excepcion.getMessage().contains("orden"));
        assertTrue(excepcion.getMessage().contains("PROGRAMACION JAVA"));
        verify(factorRepository, never()).save(any());
    }
}
