package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.ClaveEvaluacionCandidatoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Evaluacion;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.Opcion;
import ar.edu.utn.frsf4.api.model.Pregunta;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.Genero;
import ar.edu.utn.frsf4.api.model.enums.NivelEscolaridad;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.model.enums.TipoPregunta;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import ar.edu.utn.frsf4.api.repository.EvaluacionRepository;
import ar.edu.utn.frsf4.api.repository.FactorRepository;
import ar.edu.utn.frsf4.api.repository.PreguntaRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class EvaluacionServiceTest {

    @Mock
    private PuestoRepository puestoRepository;
    @Mock
    private CompetenciaRepository competenciaRepository;
    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private EvaluacionRepository evaluacionRepository;
    @Mock
    private CuestionarioRepository cuestionarioRepository;
    @Mock
    private FactorRepository factorRepository;
    @Mock
    private PreguntaRepository preguntaRepository;

    private EvaluacionService evaluacionService;

    @BeforeEach
    void setUp() {
        evaluacionService = new EvaluacionService(
                puestoRepository,
                competenciaRepository,
                candidatoRepository,
                evaluacionRepository,
                cuestionarioRepository,
                60,
                2,
                factorRepository,
                preguntaRepository
        );
    }

    @Test
    void validarCompetenciasEvaluables_retornaSoloLasNoEvaluables() {
        Puesto puesto = crearPuestoConDosCompetencias();
        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto));
        when(competenciaRepository.buscarIdsCompetenciasValidas()).thenReturn(List.of(1L));

        List<CompetenciaDTO> resultado = evaluacionService.validarCompetenciasEvaluables(1L);

        assertEquals(1, resultado.size());
        assertEquals(2L, resultado.get(0).getId());
        assertEquals("LIDERAZGO", resultado.get(0).getNombre());
    }

    @Test
    void validarCompetenciasEvaluables_idInvalidoOPuestoInexistente_lanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.validarCompetenciasEvaluables(null));
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.validarCompetenciasEvaluables(0L));

        when(puestoRepository.buscarPorIdConCompetencias(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> evaluacionService.validarCompetenciasEvaluables(99L));
    }

    @Test
    void crearEvaluacion_conDatosValidos_generaClavesYBloquesPorCandidato() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);
        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);

        Puesto puesto = Puesto.builder()
                .codigo("DEV01")
                .nombre("DESARROLLADOR JAVA")
                .descripcion("BACKEND")
                .empresa(empresa)
                .agregarCaracteristica(java, 8)
                .build();
        puesto.setId(1L);

        Factor factorConPreguntas = new Factor("COMP01-F01", "POO", "CLASES", 1, java);
        factorConPreguntas.setId(10L);
        Factor factorSinPreguntasSuficientes = new Factor("COMP01-F02", "NUEVO", "EN BORRADOR", 2, java);
        factorSinPreguntasSuficientes.setId(11L);

        Pregunta p1 = crearPreguntaConOpciones(100L, "Encapsulamiento", factorConPreguntas);
        Pregunta p2 = crearPreguntaConOpciones(101L, "Polimorfismo", factorConPreguntas);
        Pregunta p3 = crearPreguntaConOpciones(102L, "Herencia", factorConPreguntas);

        Candidato c1 = crearCandidato(13L, 1013, "Benítez", "Sofía", TipoDocumento.DNI, 40123123);
        Candidato c2 = crearCandidato(14L, 1014, "Castro", "Nicolás", TipoDocumento.DNI, 38456456);

        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto));
        when(competenciaRepository.buscarIdsCompetenciasValidas()).thenReturn(List.of(1L));
        when(candidatoRepository.findAllById(List.of(13L, 14L))).thenReturn(List.of(c1, c2));
        when(cuestionarioRepository.buscarCandidatosConCuestionariosVigentes(
                eq(List.of(13L, 14L)),
                eq(List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO))))
                .thenReturn(List.of());
        when(factorRepository.findByCompetenciaIdAndFechaBajaIsNull(1L))
                .thenReturn(List.of(factorConPreguntas, factorSinPreguntasSuficientes));
        when(preguntaRepository.buscarActivasPorFactor(10L)).thenReturn(List.of(p1, p2, p3));
        when(preguntaRepository.buscarActivasPorFactor(11L)).thenReturn(List.of());

        List<ClaveEvaluacionCandidatoDTO> resultado =
                evaluacionService.crearEvaluacion(1L, List.of(13L, 14L, 13L));

        ArgumentCaptor<Evaluacion> captor = ArgumentCaptor.forClass(Evaluacion.class);
        verify(evaluacionRepository).save(captor.capture());
        Evaluacion guardada = captor.getValue();

        assertEquals(2, resultado.size());
        assertEquals(2, guardada.getCuestionarios().size());
        assertTrue(guardada.getCodigo().startsWith("EV-DEV01-"));
        for (Cuestionario c : guardada.getCuestionarios()) {
            assertEquals(EstadoCuestionario.ACTIVO, c.getEstado());
            assertEquals(8, c.getClaveIngreso().length());
            assertEquals(1, c.getBloques().size());
            assertEquals(2, c.getBloques().get(0).getItemsPregunta().size());
        }

        ClaveEvaluacionCandidatoDTO dto1 = resultado.get(0);
        assertEquals(13L, dto1.getId());
        assertEquals(1013, dto1.getNroCandidato());
        assertEquals("Sofía", dto1.getNombre());
        assertEquals("Benítez", dto1.getApellido());
        assertEquals(TipoDocumento.DNI, dto1.getTipoDoc());
        assertEquals(40123123, dto1.getNroDoc());
        assertEquals(8, dto1.getClaveAcceso().length());
    }

    @Test
    void crearEvaluacion_conParametrosInvalidosOPuestoInexistente_lanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.crearEvaluacion(null, List.of(13L)));
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.crearEvaluacion(0L, List.of(13L)));
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.crearEvaluacion(1L, null));
        assertThrows(IllegalArgumentException.class, () -> evaluacionService.crearEvaluacion(1L, List.of()));

        when(puestoRepository.buscarPorIdConCompetencias(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> evaluacionService.crearEvaluacion(99L, List.of(13L)));
    }

    @Test
    void crearEvaluacion_siPuestoTieneCompetenciasNoEvaluablesOSinCompetencias_lanzaIllegalState() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Puesto puestoSinComp = new Puesto("VAC01", "VACIO", "SIN COMP", empresa);
        puestoSinComp.setId(5L);
        when(puestoRepository.buscarPorIdConCompetencias(5L)).thenReturn(Optional.of(puestoSinComp));

        assertThrows(IllegalStateException.class, () -> evaluacionService.crearEvaluacion(5L, List.of(13L)));

        Puesto puestoInvalido = crearPuestoConDosCompetencias();
        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puestoInvalido));
        when(competenciaRepository.buscarIdsCompetenciasValidas()).thenReturn(List.of(1L));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> evaluacionService.crearEvaluacion(1L, List.of(13L))
        );
        assertTrue(ex.getMessage().contains("LIDERAZGO"));
        verifyNoInteractions(evaluacionRepository);
    }

    @Test
    void crearEvaluacion_siFaltanCandidatosOEstanBloqueados_lanzaExcepcion() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Competencia java = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);
        Puesto puesto = Puesto.builder()
                .codigo("DEV01")
                .nombre("DEV")
                .descripcion("BACKEND")
                .empresa(empresa)
                .agregarCaracteristica(java, 8)
                .build();
        puesto.setId(1L);

        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto));
        when(competenciaRepository.buscarIdsCompetenciasValidas()).thenReturn(List.of(1L));
        when(candidatoRepository.findAllById(List.of(13L, 99L)))
                .thenReturn(List.of(crearCandidato(13L, 1013, "Benítez", "Sofía", TipoDocumento.DNI, 40123123)));

        assertThrows(IllegalArgumentException.class, () -> evaluacionService.crearEvaluacion(1L, List.of(13L, 99L)));

        Candidato bloqueado = crearCandidato(9L, 1009, "Silva", "Ana", TipoDocumento.PP, 7812345);
        when(candidatoRepository.findAllById(List.of(9L))).thenReturn(List.of(bloqueado));
        when(cuestionarioRepository.buscarCandidatosConCuestionariosVigentes(
                eq(List.of(9L)), anyList()))
                .thenReturn(List.of(bloqueado));

        IllegalStateException exBloqueado = assertThrows(
                IllegalStateException.class,
                () -> evaluacionService.crearEvaluacion(1L, List.of(9L))
        );
        assertTrue(exBloqueado.getMessage().contains("Silva"));
        verifyNoInteractions(evaluacionRepository);
    }

    @Test
    void crearEvaluacion_siNingunFactorTieneDosPreguntasActivasAlSortear_lanzaIllegalState() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Competencia java = new Competencia("COMP01", "JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);
        Puesto puesto = Puesto.builder()
                .codigo("DEV01")
                .nombre("DEV")
                .descripcion("BACKEND")
                .empresa(empresa)
                .agregarCaracteristica(java, 8)
                .build();
        puesto.setId(1L);

        Factor factor = new Factor("COMP01-F01", "POO", "CLASES", 1, java);
        factor.setId(10L);
        Candidato c = crearCandidato(13L, 1013, "Benítez", "Sofía", TipoDocumento.DNI, 40123123);

        when(puestoRepository.buscarPorIdConCompetencias(1L)).thenReturn(Optional.of(puesto));
        when(competenciaRepository.buscarIdsCompetenciasValidas()).thenReturn(List.of(1L));
        when(candidatoRepository.findAllById(List.of(13L))).thenReturn(List.of(c));
        when(cuestionarioRepository.buscarCandidatosConCuestionariosVigentes(anyList(), anyList()))
                .thenReturn(List.of());
        when(factorRepository.findByCompetenciaIdAndFechaBajaIsNull(1L)).thenReturn(List.of(factor));
        when(preguntaRepository.buscarActivasPorFactor(10L))
                .thenReturn(List.of(crearPreguntaConOpciones(100L, "Única", factor)));

        assertThrows(IllegalStateException.class, () -> evaluacionService.crearEvaluacion(1L, List.of(13L)));
        verifyNoInteractions(evaluacionRepository);
    }

    private Puesto crearPuestoConDosCompetencias() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);
        Competencia comp1 = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        comp1.setId(1L);
        Competencia comp2 = new Competencia("COMP05", "LIDERAZGO", "EQUIPOS", TipoCompetencia.ACTITUDINAL);
        comp2.setId(2L);

        Puesto puesto = Puesto.builder()
                .codigo("LID01")
                .nombre("LIDER DE PROYECTO")
                .descripcion("GESTION")
                .empresa(empresa)
                .agregarCaracteristica(comp1, 8)
                .agregarCaracteristica(comp2, 7)
                .build();
        puesto.setId(1L);
        return puesto;
    }

    private Pregunta crearPreguntaConOpciones(Long id, String nombre, Factor factor) {
        Pregunta p = new Pregunta(nombre, "¿Texto " + nombre + "?", null, TipoPregunta.OPCION_SIMPLE, factor);
        p.setId(id);
        p.agregarOpcion(new Opcion(1, "Si", 10));
        p.agregarOpcion(new Opcion(2, "No", 0));
        return p;
    }

    private Candidato crearCandidato(
            Long id, Integer nroCandidato, String apellido, String nombre, TipoDocumento tipoDoc, Integer nroDoc) {
        Candidato c = new Candidato(
                nroCandidato, apellido, nombre, tipoDoc, nroDoc,
                LocalDate.of(1995, 5, 10), Genero.H, "Argentina",
                apellido.toLowerCase() + "@mail.com", NivelEscolaridad.UNIVERSITARIO_COMPLETO
        );
        c.setId(id);
        return c;
    }
}
