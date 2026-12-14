package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaPuestoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaPuestoDTO;
import ar.edu.utn.frsf4.api.dto.DetallePuestoDTO;
import ar.edu.utn.frsf4.api.dto.EmpresaDTO;
import ar.edu.utn.frsf4.api.dto.PuestoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoResumenDTO;
import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.EmpresaRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;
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
class PuestoServiceTest {

    @Mock
    private PuestoRepository puestoRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private CompetenciaRepository competenciaRepository;

    @InjectMocks
    private PuestoService puestoService;

    @Test
    void obtenerPuestosDisponibles_retornaListaMapeada() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);
        Puesto puesto = new Puesto("DEV01", "DESARROLLADOR JAVA", "BACKEND", empresa);
        puesto.setId(1L);

        when(puestoRepository.buscarPuestosDisponibles()).thenReturn(List.of(puesto));

        List<PuestoDTO> resultado = puestoService.obtenerPuestosDisponibles();

        assertEquals(1, resultado.size());
        assertEquals("DEV01", resultado.get(0).getCodigo());
        assertEquals("Sistemas del Litoral S.A.", resultado.get(0).getEmpresa());
    }

    @Test
    void obtenerDetallePuesto_yBuscarPuesto_retornanCompetenciasOrdenadas() {
        Empresa empresa = new Empresa("Banco Santafesino");
        empresa.setId(2L);
        Competencia compSql = new Competencia("COMP02", "BASES DE DATOS", "SQL", TipoCompetencia.TECNICA);
        compSql.setId(2L);
        Competencia compCom = new Competencia("COMP04", "COMUNICACION", "ORAL", TipoCompetencia.ACTITUDINAL);
        compCom.setId(4L);

        Puesto puesto = Puesto.builder()
                .codigo("DBA01")
                .nombre("ADMINISTRADOR BD")
                .descripcion("POSTGRESQL")
                .empresa(empresa)
                .agregarCaracteristica(compCom, 6)
                .agregarCaracteristica(compSql, 9)
                .build();
        puesto.setId(6L);

        when(puestoRepository.buscarPorCodigoConCompetencias("DBA01")).thenReturn(Optional.of(puesto));
        when(puestoRepository.buscarPorIdConCompetencias(6L)).thenReturn(Optional.of(puesto));

        DetallePuestoDTO porCodigo = puestoService.obtenerDetallePuesto(" DBA01 ");
        DetallePuestoDTO porId = puestoService.buscarPuesto(6L);

        assertEquals("DBA01", porCodigo.getCodigo());
        assertEquals(2, porCodigo.getCompetencias().size());
        assertEquals("BASES DE DATOS", porId.getCompetencias().get(0).getNombre());
    }

    @Test
    void obtenerDetallePuesto_yBuscarPuesto_conErrores_lanzanExcepcionesEsperadas() {
        assertThrows(IllegalArgumentException.class, () -> puestoService.obtenerDetallePuesto("  "));
        assertThrows(IllegalArgumentException.class, () -> puestoService.buscarPuesto(0L));

        when(puestoRepository.buscarPorCodigoConCompetencias("NOEXISTE")).thenReturn(Optional.empty());
        when(puestoRepository.buscarPorIdConCompetencias(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> puestoService.obtenerDetallePuesto("NOEXISTE"));
        assertThrows(NoSuchElementException.class, () -> puestoService.buscarPuesto(99L));
    }

    @Test
    void obtenerEmpresasParaSelect_yListarPuestos_retornanResumenes() {
        Empresa empresa = new Empresa("Banco Santafesino");
        empresa.setId(2L);
        Competencia comp = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        Puesto puesto = new Puesto("DEV01", "DESARROLLADOR JAVA", "SPRING", empresa);
        puesto.setId(1L);
        puesto.agregarCaracteristica(new CaracteristicaPuesto(8, puesto, comp));

        when(empresaRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(empresa));
        when(puestoRepository.buscarTodosConEmpresaYCompetencias()).thenReturn(List.of(puesto));

        List<EmpresaDTO> empresas = puestoService.obtenerEmpresasParaSelect();
        List<PuestoResumenDTO> puestos = puestoService.listarPuestos();

        assertEquals(1, empresas.size());
        assertEquals("Banco Santafesino", empresas.get(0).getNombre());
        assertEquals(1, puestos.size());
        assertEquals("DEV01", puestos.get(0).getCodigo());
        assertEquals(1, puestos.get(0).getCompetencias().size());
    }

    @Test
    void darDeAltaPuesto_conDatosValidos_normalizaAMayusculasYGuarda() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);

        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);
        Competencia equipo = new Competencia("COMP03", "TRABAJO EN EQUIPO", "COLABORACION", TipoCompetencia.ACTITUDINAL);
        equipo.setId(3L);

        when(puestoRepository.existsByCodigoIgnoreCase("ARQ01")).thenReturn(false);
        when(puestoRepository.existsByNombreIgnoreCase("ARQUITECTO CLOUD")).thenReturn(false);
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa));
        when(competenciaRepository.findAllById(List.of(1L, 3L))).thenReturn(List.of(java, equipo));
        when(puestoRepository.save(any(Puesto.class))).thenAnswer(inv -> {
            Puesto p = inv.getArgument(0);
            p.setId(7L);
            return p;
        });

        AltaPuestoDTO dto = new AltaPuestoDTO(
                "  arq01 ",
                " arquitecto cloud ",
                " diseño de microservicios ",
                1L,
                List.of(
                        new CompetenciaPuestoDTO(1L, 10),
                        new CompetenciaPuestoDTO(3L, 0)
                )
        );

        Puesto resultado = puestoService.darDeAltaPuesto(dto);

        ArgumentCaptor<Puesto> captor = ArgumentCaptor.forClass(Puesto.class);
        verify(puestoRepository).save(captor.capture());
        Puesto persistido = captor.getValue();

        assertEquals(7L, resultado.getId());
        assertEquals("ARQ01", persistido.getCodigo());
        assertEquals("ARQUITECTO CLOUD", persistido.getNombre());
        assertEquals("DISEÑO DE MICROSERVICIOS", persistido.getDescripcion());
        assertEquals(2, persistido.getCaracteristicas().size());
        assertEquals(10, persistido.getCaracteristicas().get(0).getPonderacion());
        assertEquals(0, persistido.getCaracteristicas().get(1).getPonderacion());
    }

    @Test
    void darDeAltaPuesto_conCamposFaltantes_detallaTodasLasOmisiones() {
        AltaPuestoDTO dtoVacio = new AltaPuestoDTO("  ", null, "", null, List.of());

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> puestoService.darDeAltaPuesto(dtoVacio)
        );

        assertTrue(ex.getMessage().contains("Código"));
        assertTrue(ex.getMessage().contains("Nombre del Puesto"));
        assertTrue(ex.getMessage().contains("Descripción"));
        assertTrue(ex.getMessage().contains("Empresa"));
        assertTrue(ex.getMessage().contains("Características del Puesto"));
        assertThrows(IllegalArgumentException.class, () -> puestoService.darDeAltaPuesto(null));
        verifyNoInteractions(puestoRepository);
    }

    @Test
    void darDeAltaPuesto_conCaracteristicasIncompletasORepetidasOPonderacionInvalida_lanzaExcepcion() {
        AltaPuestoDTO itemIncompleto = new AltaPuestoDTO(
                "ARQ01",
                "ARQUITECTO",
                "DESC",
                1L,
                List.of(new CompetenciaPuestoDTO(null, null))
        );
        IllegalArgumentException exIncompleto = assertThrows(
                IllegalArgumentException.class,
                () -> puestoService.darDeAltaPuesto(itemIncompleto)
        );
        assertTrue(exIncompleto.getMessage().contains("Competencia"));
        assertTrue(exIncompleto.getMessage().contains("Ponderación requerida"));

        AltaPuestoDTO repetidaYFueraRango = new AltaPuestoDTO(
                "C".repeat(51),
                "N".repeat(101),
                "D".repeat(256),
                0L,
                List.of(
                        new CompetenciaPuestoDTO(1L, 11),
                        new CompetenciaPuestoDTO(1L, -1),
                        new CompetenciaPuestoDTO(0L, 5)
                )
        );
        IllegalArgumentException exValidacion = assertThrows(
                IllegalArgumentException.class,
                () -> puestoService.darDeAltaPuesto(repetidaYFueraRango)
        );
        assertTrue(exValidacion.getMessage().contains("una sola vez"));
        assertTrue(exValidacion.getMessage().contains("entre 0 y 10"));
        assertTrue(exValidacion.getMessage().contains("empresa válida"));
    }

    @Test
    void darDeAltaPuesto_codigoONombreDuplicados_lanzaIllegalStateException() {
        AltaPuestoDTO dto = new AltaPuestoDTO(
                "DEV01",
                "DESARROLLADOR JAVA",
                "DESC",
                1L,
                List.of(new CompetenciaPuestoDTO(1L, 8))
        );

        when(puestoRepository.existsByCodigoIgnoreCase("DEV01")).thenReturn(true);
        when(puestoRepository.existsByNombreIgnoreCase("DESARROLLADOR JAVA")).thenReturn(true);
        IllegalStateException ambos = assertThrows(IllegalStateException.class, () -> puestoService.darDeAltaPuesto(dto));
        assertTrue(ambos.getMessage().contains("código"));
        assertTrue(ambos.getMessage().contains("nombre"));

        when(puestoRepository.existsByCodigoIgnoreCase("DEV01")).thenReturn(true);
        when(puestoRepository.existsByNombreIgnoreCase("DESARROLLADOR JAVA")).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> puestoService.darDeAltaPuesto(dto));

        when(puestoRepository.existsByCodigoIgnoreCase("DEV01")).thenReturn(false);
        when(puestoRepository.existsByNombreIgnoreCase("DESARROLLADOR JAVA")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> puestoService.darDeAltaPuesto(dto));
    }

    @Test
    void darDeAltaPuesto_empresaOCompetenciaInexistenteOInactiva_lanzaExcepcion() {
        AltaPuestoDTO dto = new AltaPuestoDTO(
                "NEW01",
                "ARQUITECTO",
                "DESC",
                99L,
                List.of(new CompetenciaPuestoDTO(8L, 7))
        );

        when(puestoRepository.existsByCodigoIgnoreCase("NEW01")).thenReturn(false);
        when(puestoRepository.existsByNombreIgnoreCase("ARQUITECTO")).thenReturn(false);
        when(empresaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> puestoService.darDeAltaPuesto(dto));

        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(99L);
        when(empresaRepository.findById(99L)).thenReturn(Optional.of(empresa));
        when(competenciaRepository.findAllById(List.of(8L))).thenReturn(List.of());

        assertThrows(NoSuchElementException.class, () -> puestoService.darDeAltaPuesto(dto));

        Competencia inactiva = new Competencia("COMP08", "COBOL", "LEGACY", TipoCompetencia.TECNICA);
        inactiva.setId(8L);
        inactiva.setFechaBaja(LocalDate.of(2026, 9, 15));
        when(competenciaRepository.findAllById(List.of(8L))).thenReturn(List.of(inactiva));

        IllegalStateException exInactiva = assertThrows(
                IllegalStateException.class,
                () -> puestoService.darDeAltaPuesto(dto)
        );
        assertTrue(exInactiva.getMessage().contains("dada de baja"));
    }
}
