package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.EvaluacionOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.OrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Evaluacion;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.PuntajeCompetencia;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import ar.edu.utn.frsf4.api.repository.EvaluacionRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdenMeritoServiceTest {

    @Mock
    private PuestoRepository puestoRepository;

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @Mock
    private CuestionarioRepository cuestionarioRepository;

    @InjectMocks
    private OrdenMeritoService ordenMeritoService;

    @Test
    void buscarPuestosParaOrdenMerito_debeNormalizarFiltrosYContarCuestionarios() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);

        Puesto puesto = new Puesto("DEV01", "Desarrollador Java", "Backend", empresa);
        puesto.setId(10L);

        Evaluacion eval = new Evaluacion("EV-DEV01-01", puesto, 60, 5);
        eval.setId(100L);

        Cuestionario c1 = crearCuestionario(1L, eval, "Gomez", "Maria", 1001, EstadoCuestionario.COMPLETADO, 8.5);
        Cuestionario c2 = crearCuestionario(2L, eval, "Lopez", "Martin", 1002, EstadoCuestionario.INCOMPLETO, null);

        when(puestoRepository.buscarParaOrdenMerito(1L, "Java", null))
                .thenReturn(List.of(puesto));
        when(cuestionarioRepository.buscarPorPuestos(List.of(10L)))
                .thenReturn(List.of(c1, c2));

        List<PuestoOrdenMeritoDTO> resultado =
                ordenMeritoService.buscarPuestosParaOrdenMerito(1L, "  Java  ", "   ");

        assertEquals(1, resultado.size());
        assertEquals("DEV01", resultado.get(0).getCodigo());
        assertEquals(2L, resultado.get(0).getTotalCandidatos());
        assertEquals(1L, resultado.get(0).getEvaluacionesCompletadas());
    }

    @Test
    void buscarPuestosParaOrdenMerito_idEmpresaInvalido_debeLanzarExcepcion() {
        assertThrows(IllegalArgumentException.class,
                () -> ordenMeritoService.buscarPuestosParaOrdenMerito(0L, null, null));
    }

    @Test
    void obtenerEvaluacionesPorPuesto_debeRetornarResumenConTotales() {
        Empresa empresa = new Empresa("Banco");
        Puesto puesto = new Puesto("ANA01", "Analista", "Desc", empresa);
        puesto.setId(2L);

        Evaluacion ev = new Evaluacion("EV-ANA01-20261110", puesto, 60, 5);
        ev.setId(20L);
        ev.setFechaCreacion(LocalDateTime.of(2026, 11, 10, 11, 0));

        Cuestionario c1 = crearCuestionario(1L, ev, "Perez", "Lucia", 1003, EstadoCuestionario.COMPLETADO, 7.5);
        Cuestionario c2 = crearCuestionario(2L, ev, "Diaz", "Juan", 1004, EstadoCuestionario.ACTIVO, null);

        when(puestoRepository.findById(2L)).thenReturn(Optional.of(puesto));
        when(evaluacionRepository.findByPuestoIdOrderByFechaCreacionDesc(2L)).thenReturn(List.of(ev));
        when(cuestionarioRepository.buscarPorPuestoConDetalle(2L)).thenReturn(List.of(c1, c2));

        List<EvaluacionOrdenMeritoDTO> resultado = ordenMeritoService.obtenerEvaluacionesPorPuesto(2L);

        assertEquals(1, resultado.size());
        assertEquals(2L, resultado.get(0).getTotalCandidatos());
        assertEquals(1L, resultado.get(0).getCompletados());
        assertTrue(resultado.get(0).getDescripcion().contains("1/2 completados"));
    }

    @Test
    void generarOrdenMerito_conPuntajesPorCompetencia_debeSepararAprobadosYOrdenarDescendente() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Puesto puesto = new Puesto("DEV01", "Desarrollador Java", "Backend", empresa);
        puesto.setId(1L);

        Competencia java = new Competencia();
        java.setId(1L);
        java.setNombre("Java");
        Competencia sql = new Competencia();
        sql.setId(2L);
        sql.setNombre("SQL");

        puesto.setCaracteristicas(List.of(
                new CaracteristicaPuesto(8, puesto, java),
                new CaracteristicaPuesto(6, puesto, sql)
        ));

        Evaluacion eval = new Evaluacion("EV-DEV01-01", puesto, 60, 5);
        eval.setId(10L);

        Cuestionario cAprobado1 = crearCuestionario(1L, eval, "Gomez", "Maria", 1001, EstadoCuestionario.COMPLETADO, 7.75);
        agregarPuntaje(cAprobado1, java, 8.5);
        agregarPuntaje(cAprobado1, sql, 7.0);

        Cuestionario cAprobado2 = crearCuestionario(2L, eval, "Martinez", "Santiago", 1002, EstadoCuestionario.COMPLETADO, 8.75);
        agregarPuntaje(cAprobado2, java, 9.0);
        agregarPuntaje(cAprobado2, sql, 8.5);

        Cuestionario cRechazado = crearCuestionario(3L, eval, "Perez", "Lucia", 1003, EstadoCuestionario.COMPLETADO, 8.0);
        agregarPuntaje(cRechazado, java, 7.0);
        agregarPuntaje(cRechazado, sql, 9.0);

        Cuestionario cSinContestar = crearCuestionario(4L, eval, "Lopez", "Martin", 1004, EstadoCuestionario.SIN_CONTESTAR, null);

        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto));
        when(evaluacionRepository.findById(10L)).thenReturn(Optional.of(eval));
        when(cuestionarioRepository.buscarPorEvaluacionConDetalle(10L))
                .thenReturn(List.of(cAprobado1, cAprobado2, cRechazado, cSinContestar));

        OrdenMeritoDTO ordenMerito = ordenMeritoService.generarOrdenMerito(1L, 10L, "consultor.garcia");

        assertEquals("DEV01", ordenMerito.getCodigoPuesto());
        assertEquals("EV-DEV01-01", ordenMerito.getCodigoEvaluacion());
        assertEquals("consultor.garcia", ordenMerito.getEmitidoPor());

        assertEquals(2, ordenMerito.getAprobados().size());
        assertEquals("Martinez", ordenMerito.getAprobados().get(0).getApellido());
        assertEquals("Gomez", ordenMerito.getAprobados().get(1).getApellido());

        assertEquals(2, ordenMerito.getNoAprobados().size());
        assertEquals("Perez", ordenMerito.getNoAprobados().get(0).getApellido());
        assertEquals("Lopez", ordenMerito.getNoAprobados().get(1).getApellido());
        assertNull(ordenMerito.getNoAprobados().get(1).getPuntaje());
    }

    @Test
    void generarOrdenMerito_todasLasEvaluacionesSinDesglose_debeUsarRespaldoPuntajeTotal() {
        Empresa empresa = new Empresa("Banco Santafesino");
        Puesto puesto = new Puesto("ANA01", "Analista funcional", "Desc", empresa);
        puesto.setId(2L);

        Competencia comp1 = new Competencia();
        comp1.setId(3L);
        Competencia comp2 = new Competencia();
        comp2.setId(4L);

        puesto.setCaracteristicas(List.of(
                new CaracteristicaPuesto(6, puesto, comp1),
                new CaracteristicaPuesto(7, puesto, comp2)
        ));

        Evaluacion eval = new Evaluacion("EV-ANA01-01", puesto, 60, 5);
        eval.setId(20L);

        Cuestionario c1 = crearCuestionario(1L, eval, "Rodriguez", "Valentina", 1007, EstadoCuestionario.COMPLETADO, 9.05);
        Cuestionario c2 = crearCuestionario(2L, eval, "Nunez", "Camila", 1005, EstadoCuestionario.COMPLETADO, 5.40);

        when(puestoRepository.buscarPorIdConCompetencias(2L)).thenReturn(Optional.of(puesto));
        when(cuestionarioRepository.buscarPorPuestoConDetalle(2L)).thenReturn(List.of(c1, c2));

        OrdenMeritoDTO ordenMerito = ordenMeritoService.generarOrdenMerito(2L, null, null);

        assertNull(ordenMerito.getCodigoEvaluacion());
        assertEquals("Consultor", ordenMerito.getEmitidoPor());
        assertEquals(1, ordenMerito.getAprobados().size());
        assertEquals("Rodriguez", ordenMerito.getAprobados().get(0).getApellido());
        assertEquals(1, ordenMerito.getNoAprobados().size());
        assertEquals("Nunez", ordenMerito.getNoAprobados().get(0).getApellido());
    }

    @Test
    void generarOrdenMerito_sinCuestionariosCompletados_debeLanzarIllegalStateException() {
        Empresa empresa = new Empresa("Banco");
        Puesto puesto = new Puesto("DBA01", "DBA", "Desc", empresa);
        puesto.setId(6L);

        Evaluacion eval = new Evaluacion("EV-DBA01", puesto, 60, 5);
        Cuestionario activo = crearCuestionario(9L, eval, "Silva", "Ana", 1009, EstadoCuestionario.ACTIVO, null);

        when(puestoRepository.buscarPorIdConCompetencias(6L)).thenReturn(Optional.of(puesto));
        when(cuestionarioRepository.buscarPorPuestoConDetalle(6L)).thenReturn(List.of(activo));

        assertThrows(IllegalStateException.class,
                () -> ordenMeritoService.generarOrdenMerito(6L, null, null));
    }

    @Test
    void generarOrdenMerito_evaluacionDeOtroPuesto_debeLanzarIllegalArgumentException() {
        Empresa empresa = new Empresa("Banco");
        Puesto puesto1 = new Puesto("DEV01", "Dev", "Desc", empresa);
        puesto1.setId(1L);
        Puesto puesto2 = new Puesto("ANA01", "Ana", "Desc", empresa);
        puesto2.setId(2L);

        Evaluacion evalOtroPuesto = new Evaluacion("EV-ANA01", puesto2, 60, 5);
        evalOtroPuesto.setId(99L);

        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto1));
        when(evaluacionRepository.findById(99L)).thenReturn(Optional.of(evalOtroPuesto));

        assertThrows(IllegalArgumentException.class,
                () -> ordenMeritoService.generarOrdenMerito(1L, 99L, null));
    }

    @Test
    void generarOrdenMerito_puestoInexistente_debeLanzarNoSuchElementException() {
        when(puestoRepository.buscarPorIdConCompetencias(999L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> ordenMeritoService.generarOrdenMerito(999L, null, null));
    }

    private Cuestionario crearCuestionario(
            Long id,
            Evaluacion eval,
            String apellido,
            String nombre,
            int nroCandidato,
            EstadoCuestionario estado,
            Double puntajeTotal) {

        Candidato candidato = new Candidato();
        candidato.setNroCandidato(nroCandidato);
        candidato.setApellido(apellido);
        candidato.setNombre(nombre);
        candidato.setTipoDoc(TipoDocumento.DNI);
        candidato.setNroDoc(30000000 + nroCandidato);

        Cuestionario c = new Cuestionario(candidato, "Clave123", estado);
        c.setId(id);
        c.setEvaluacion(eval);
        c.setPuntajeTotal(puntajeTotal);
        c.setCantidadAccesos(estado == EstadoCuestionario.SIN_CONTESTAR ? 0 : 1);
        return c;
    }

    private void agregarPuntaje(Cuestionario c, Competencia competencia, double valor) {
        PuntajeCompetencia pc = new PuntajeCompetencia(competencia);
        pc.setPuntaje(valor);
        c.agregarPuntajeCompetencia(pc);
    }
}
