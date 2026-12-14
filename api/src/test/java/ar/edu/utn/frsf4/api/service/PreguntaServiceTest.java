package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.PreguntaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaAltaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaModificacionDTO;
import ar.edu.utn.frsf4.api.dto.OpcionDTO;

import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.Opcion;
import ar.edu.utn.frsf4.api.model.Pregunta;
import ar.edu.utn.frsf4.api.model.OpcionRespuesta;
import ar.edu.utn.frsf4.api.model.AlternativaRespuesta;
import ar.edu.utn.frsf4.api.model.enums.TipoPregunta;

import ar.edu.utn.frsf4.api.repository.PreguntaRepository;
import ar.edu.utn.frsf4.api.repository.RegistroAuditoriaRepository;
import ar.edu.utn.frsf4.api.repository.FactorRepository;
import ar.edu.utn.frsf4.api.repository.OpcionRespuestaRepository;
import ar.edu.utn.frsf4.api.repository.ItemPreguntaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PreguntaServiceTest {

    // ==========================================
    // DEPENDENCIAS SIMULADAS
    // ==========================================

    @Mock
    private PreguntaRepository preguntaRepository;

    @Mock
    private RegistroAuditoriaRepository registroAuditoriaRepository;

    @Mock
    private FactorRepository factorRepository;

    @Mock
    private OpcionRespuestaRepository opcionRespuestaRepository;

    @Mock
    private ItemPreguntaRepository itemPreguntaRepository;

    @InjectMocks
    private PreguntaService preguntaService;


    // ==========================================
    // CU020 - GESTIONAR PREGUNTAS
    // ==========================================

    @Test
    void obtenerPreguntasActivas_debeRetornarLasPreguntasDelRepositorio() {

        // 1. Preparar los datos de prueba

        Pregunta pregunta1 = new Pregunta();
        Pregunta pregunta2 = new Pregunta();

        List<Pregunta> preguntas = List.of(
                pregunta1,
                pregunta2
        );

        // 2. Simular la respuesta del Repository

        when(preguntaRepository.findByFechaBajaIsNull())
                .thenReturn(preguntas);

        // 3. Ejecutar el metodo del Service

        List<Pregunta> resultado =
                preguntaService.obtenerPreguntasActivas();

        // 4. Verificar el resultado

        assertEquals(2, resultado.size());
    }


    @Test
    void buscarPreguntas_sinCriterios_debeLanzarExcepcion() {

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.buscarPreguntas(
                        null,
                        null,
                        null
                )
        );

        assertEquals(
                "Debe ingresar al menos un criterio de búsqueda.",
                excepcion.getMessage()
        );

        verifyNoInteractions(preguntaRepository);
    }


    @Test
    void buscarPreguntas_conEspacios_debeLanzarExcepcion() {

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.buscarPreguntas(
                        "   ",
                        "",
                        "  "
                )
        );

        assertEquals(
                "Debe ingresar al menos un criterio de búsqueda.",
                excepcion.getMessage()
        );

        verifyNoInteractions(preguntaRepository);
    }


    @Test
    void buscarPreguntas_conCriteriosValidos_debeInvocarRepositorio() {

        when(preguntaRepository.buscarPorCriterios(
                "Tecnica",
                "Programacion",
                "Java"
        )).thenReturn(List.of());

        preguntaService.buscarPreguntas(
                "Tecnica",
                "Programacion",
                "Java"
        );

        verify(preguntaRepository).buscarPorCriterios(
                "Tecnica",
                "Programacion",
                "Java"
        );
    }


    @Test
    void buscarPreguntas_debeNormalizarCriterios() {

        when(preguntaRepository.buscarPorCriterios(
                null,
                "Programacion",
                null
        )).thenReturn(List.of());

        preguntaService.buscarPreguntas(
                "   ",
                "  Programacion  ",
                ""
        );

        verify(preguntaRepository).buscarPorCriterios(
                null,
                "Programacion",
                null
        );
    }


    @Test
    void buscarPreguntas_sinCoincidencias_debeRetornarListaVacia() {

        when(preguntaRepository.buscarPorCriterios(
                null,
                null,
                "Java"
        )).thenReturn(List.of());

        List<PreguntaDTO> resultado =
                preguntaService.buscarPreguntas(
                        null,
                        null,
                        "Java"
                );

        assertTrue(resultado.isEmpty());
    }


    @Test
    void buscarPreguntas_conCoincidencias_debeRetornarDTO() {

        // 1. Crear competencia

        Competencia competencia = new Competencia();

        competencia.setId(1L);
        competencia.setNombre("Tecnica");

        // 2. Crear factor

        Factor factor = new Factor();

        factor.setId(2L);
        factor.setNombre("Programacion");
        factor.setCompetencia(competencia);

        // 3. Crear pregunta

        Pregunta pregunta = new Pregunta(
                "Java",
                "¿Que es la herencia?",
                "Conceptos de POO",
                TipoPregunta.OPCION_SIMPLE,
                factor
        );

        pregunta.setId(3L);

        // 4. Crear opcion

        Opcion opcion = new Opcion();

        opcion.setOrdenVisualizacion(1);
        opcion.setTexto("Reutilizacion de codigo");
        opcion.setPonderacion(10);

        pregunta.agregarOpcion(opcion);

        // 5. Simular el comportamiento del Repository

        when(preguntaRepository.buscarPorCriterios(
                null,
                null,
                "Java"
        )).thenReturn(List.of(pregunta));

        // 6. Ejecutar el metodo que queremos probar

        List<PreguntaDTO> resultado =
                preguntaService.buscarPreguntas(
                        null,
                        null,
                        "Java"
                );

        // 7. Verificar el resultado

        assertEquals(1, resultado.size());

        PreguntaDTO dto = resultado.get(0);

        assertEquals(pregunta.getId(), dto.getId());
        assertEquals(pregunta.getVersion(), dto.getVersion());
        assertEquals(pregunta.getNombre(), dto.getNombre());
        assertEquals(pregunta.getTexto(), dto.getTexto());
        assertEquals(pregunta.getDescripcion(), dto.getDescripcion());
        assertEquals(pregunta.getTipo(), dto.getTipo());
        assertEquals(pregunta.getFechaModificacion(), dto.getFechaModificacion());
        assertEquals(pregunta.getFechaBaja(), dto.getFechaBaja());

        assertEquals(1L, dto.getCompetenciaId());
        assertEquals("Tecnica", dto.getCompetenciaNombre());

        assertEquals(2L, dto.getFactorId());
        assertEquals("Programacion", dto.getFactorNombre());

        assertEquals(1, dto.getOpciones().size());

        assertEquals(
                1,
                dto.getOpciones().get(0).getOrdenVisualizacion()
        );

        assertEquals(
                "Reutilizacion de codigo",
                dto.getOpciones().get(0).getTexto()
        );

        assertEquals(
                10,
                dto.getOpciones().get(0).getPonderacion()
        );
    }


    // ==========================================
    // CU021 - DAR DE ALTA PREGUNTA
    // ==========================================

    @Test
    void darDeAltaPregunta_conDatosValidos_debeGuardarPregunta() {

        // ARRANGE - Preparar

        PreguntaAltaDTO datos = crearSolicitudAltaValida();

        simularFactorYConjuntoValidos();

        when(preguntaRepository.save(any(Pregunta.class)))
                .thenAnswer(invocacion -> {

                    Pregunta pregunta = invocacion.getArgument(0);

                    pregunta.setId(10L);

                    return pregunta;
                });

        // ACT - Ejecutar

        PreguntaDTO resultado =
                preguntaService.darDeAltaPregunta(datos);

        // ASSERT - Verificar

        assertNotNull(resultado);

        assertEquals(10L, resultado.getId());
        assertEquals(1, resultado.getVersion());
        assertEquals("INTERFACES JAVA", resultado.getNombre());

        assertEquals(datos.getTexto(), resultado.getTexto());
        assertEquals(datos.getDescripcion(), resultado.getDescripcion());

        assertEquals(
                TipoPregunta.OPCION_SIMPLE,
                resultado.getTipo()
        );

        assertEquals(1L, resultado.getCompetenciaId());
        assertEquals(2L, resultado.getFactorId());
        assertEquals(1L, resultado.getOpcionRespuestaId());

        assertNull(resultado.getFechaBaja());
        assertNotNull(resultado.getFechaModificacion());

        assertEquals(2, resultado.getOpciones().size());

        assertEquals(
                10,
                resultado.getOpciones().get(0).getPonderacion()
        );

        assertEquals(
                0,
                resultado.getOpciones().get(1).getPonderacion()
        );

        verify(preguntaRepository, times(1))
                .save(any(Pregunta.class));
    }


    @Test
    void darDeAltaPregunta_conSolicitudNula_debeLanzarExcepcion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.darDeAltaPregunta(null)
        );

        verifyNoInteractions(
                preguntaRepository,
                factorRepository,
                opcionRespuestaRepository
        );
    }


    @Test
    void darDeAltaPregunta_conNombreVacio_debeLanzarExcepcion() {

        PreguntaAltaDTO datos = crearSolicitudAltaValida();

        datos.setNombre("   ");

        assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.darDeAltaPregunta(datos)
        );

        verify(preguntaRepository, never())
                .save(any(Pregunta.class));
    }


    @Test
    void darDeAltaPregunta_conTextoVacio_debeLanzarExcepcion() {

        PreguntaAltaDTO datos = crearSolicitudAltaValida();

        datos.setTexto("");

        assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.darDeAltaPregunta(datos)
        );

        verify(preguntaRepository, never())
                .save(any(Pregunta.class));
    }


    @Test
    void darDeAltaPregunta_sinTipo_debeLanzarExcepcion() {

        PreguntaAltaDTO datos = crearSolicitudAltaValida();

        datos.setTipo(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.darDeAltaPregunta(datos)
        );

        verify(preguntaRepository, never())
                .save(any(Pregunta.class));
    }


    @Test
    void darDeAltaPregunta_conNombreDemasiadoLargo_debeLanzarExcepcion() {

        PreguntaAltaDTO datos = crearSolicitudAltaValida();

        datos.setNombre("A".repeat(256));

        assertThrows(
                IllegalArgumentException.class,
                () -> preguntaService.darDeAltaPregunta(datos)
        );

        verify(preguntaRepository, never())
                .save(any(Pregunta.class));
    }


    // ==========================================
    // METODOS AUXILIARES PARA LAS PRUEBAS
    // ==========================================

    private Factor crearFactorValido() {

        Competencia competencia = new Competencia();

        competencia.setId(1L);
        competencia.setNombre("PROGRAMACION JAVA");

        Factor factor = new Factor();

        factor.setId(2L);
        factor.setNombre("PROGRAMACION ORIENTADA A OBJETOS");
        factor.setCompetencia(competencia);

        return factor;
    }


    private OpcionRespuesta crearConjuntoRespuestaValido() {

        OpcionRespuesta conjunto = new OpcionRespuesta(
                "VERDADERO O FALSO",
                "Conjunto de dos alternativas"
        );

        conjunto.setId(1L);

        conjunto.agregarAlternativa(
                new AlternativaRespuesta(1, "Verdadero")
        );

        conjunto.agregarAlternativa(
                new AlternativaRespuesta(2, "Falso")
        );

        return conjunto;
    }


    private PreguntaAltaDTO crearSolicitudAltaValida() {

        PreguntaAltaDTO datos = new PreguntaAltaDTO();

        datos.setCompetenciaId(1L);
        datos.setFactorId(2L);
        datos.setNombre("INTERFACES JAVA");
        datos.setTexto("¿JAVA PERMITE IMPLEMENTAR MULTIPLES INTERFACES?");
        datos.setDescripcion("CONOCIMIENTOS DE POO");
        datos.setTipo(TipoPregunta.OPCION_SIMPLE);
        datos.setOpcionRespuestaId(1L);

        datos.setOpciones(List.of(
                new OpcionDTO(1, "Verdadero", 10),
                new OpcionDTO(2, "Falso", 0)
        ));

        return datos;
    }


    private void simularFactorYConjuntoValidos() {

        when(factorRepository.findById(2L))
                .thenReturn(Optional.of(crearFactorValido()));

        when(opcionRespuestaRepository.findById(1L))
                .thenReturn(Optional.of(crearConjuntoRespuestaValido()));
    }


    // ==========================================
// CU022 - MODIFICAR PREGUNTA CON VERSIONADO
// ==========================================

@Test
void modificarPregunta_yaUtilizada_debeCrearNuevaVersion() {

    // ARRANGE - Preparar

    Factor factor = crearFactorValido();

    OpcionRespuesta conjunto = crearConjuntoRespuestaValido();

    Pregunta preguntaOriginal = new Pregunta(
            "INTERFACES JAVA",
            "¿JAVA PERMITE IMPLEMENTAR INTERFACES?",
            "DESCRIPCION ORIGINAL",
            TipoPregunta.OPCION_SIMPLE,
            factor
    );

    preguntaOriginal.setId(10L);
    preguntaOriginal.setOpcionRespuesta(conjunto);

    preguntaOriginal.agregarOpcion(
            new Opcion(1, "Verdadero", 10)
    );

    preguntaOriginal.agregarOpcion(
            new Opcion(2, "Falso", 0)
    );

    PreguntaModificacionDTO datos =
            new PreguntaModificacionDTO();

    datos.setNombre("INTERFACES JAVA MODIFICADA");
    datos.setTexto("¿JAVA PERMITE IMPLEMENTAR MULTIPLES INTERFACES?");
    datos.setDescripcion("DESCRIPCION MODIFICADA");
    datos.setTipo(TipoPregunta.OPCION_SIMPLE);
    datos.setOpcionRespuestaId(1L);

    datos.setOpciones(List.of(
            new OpcionDTO(1, "Verdadero", 8),
            new OpcionDTO(2, "Falso", 2)
    ));

    when(preguntaRepository.findById(10L))
            .thenReturn(Optional.of(preguntaOriginal));

    when(opcionRespuestaRepository.findById(1L))
            .thenReturn(Optional.of(conjunto));

    // Simular que la pregunta ya fue utilizada
    // en un cuestionario.

    when(itemPreguntaRepository.existsByPregunta_Id(10L))
            .thenReturn(true);

    when(preguntaRepository.save(any(Pregunta.class)))
            .thenAnswer(invocacion -> {

                Pregunta pregunta = invocacion.getArgument(0);

                if (pregunta.getId() == null) {
                    pregunta.setId(11L);
                }

                return pregunta;
            });

    // ACT - Ejecutar

    PreguntaDTO resultado =
            preguntaService.modificarPregunta(10L, datos);

    // ASSERT - Verificar la nueva version

    assertNotNull(resultado);

    assertEquals(11L, resultado.getId());
    assertEquals(2, resultado.getVersion());

    assertEquals(
            "INTERFACES JAVA MODIFICADA",
            resultado.getNombre()
    );

    assertEquals(datos.getTexto(), resultado.getTexto());
    assertEquals(datos.getDescripcion(), resultado.getDescripcion());

    assertNull(resultado.getFechaBaja());
    assertNotNull(resultado.getFechaModificacion());

    assertEquals(2, resultado.getOpciones().size());

    assertEquals(
            8,
            resultado.getOpciones().get(0).getPonderacion()
    );

    assertEquals(
            2,
            resultado.getOpciones().get(1).getPonderacion()
    );

    // Verificar que la pregunta original conserva
    // sus datos y ponderaciones.

    assertEquals(10L, preguntaOriginal.getId());
    assertEquals(1, preguntaOriginal.getVersion());

    assertEquals(
            "INTERFACES JAVA",
            preguntaOriginal.getNombre()
    );

    assertEquals(
            "¿JAVA PERMITE IMPLEMENTAR INTERFACES?",
            preguntaOriginal.getTexto()
    );

    assertEquals(
            "DESCRIPCION ORIGINAL",
            preguntaOriginal.getDescripcion()
    );

    assertNotNull(preguntaOriginal.getFechaBaja());

    assertEquals(
            10,
            preguntaOriginal.getOpciones().get(0).getPonderacion()
    );

    assertEquals(
            0,
            preguntaOriginal.getOpciones().get(1).getPonderacion()
    );

    // Capturar las dos preguntas guardadas.

    ArgumentCaptor<Pregunta> captor =
            ArgumentCaptor.forClass(Pregunta.class);

    verify(preguntaRepository, times(2))
            .save(captor.capture());

    List<Pregunta> preguntasGuardadas =
            captor.getAllValues();

    assertSame(preguntaOriginal, preguntasGuardadas.get(0));

    Pregunta nuevaPregunta = preguntasGuardadas.get(1);

    assertNotSame(preguntaOriginal, nuevaPregunta);

    assertEquals(11L, nuevaPregunta.getId());
    assertEquals(2, nuevaPregunta.getVersion());

    assertNotSame(
            preguntaOriginal.getOpciones().get(0),
            nuevaPregunta.getOpciones().get(0)
    );

    verify(itemPreguntaRepository)
            .existsByPregunta_Id(10L);
}
}