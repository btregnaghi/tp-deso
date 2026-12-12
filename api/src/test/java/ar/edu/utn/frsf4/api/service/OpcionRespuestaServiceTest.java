
package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AlternativaRespuestaAltaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaAltaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaDTO;
import ar.edu.utn.frsf4.api.model.AlternativaRespuesta;
import ar.edu.utn.frsf4.api.model.OpcionRespuesta;
import ar.edu.utn.frsf4.api.repository.OpcionRespuestaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OpcionRespuestaServiceTest {

    @Mock
    private OpcionRespuestaRepository opcionRespuestaRepository;

    @InjectMocks
    private OpcionRespuestaService opcionRespuestaService;

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private OpcionRespuesta crearOpcionRespuesta() {

        OpcionRespuesta opcion = new OpcionRespuesta(
                "FRECUENCIA",
                "ESCALA DE FRECUENCIA"
        );

        opcion.setId(1L);

        AlternativaRespuesta alternativa1 =
                new AlternativaRespuesta(1, "NUNCA");

        alternativa1.setId(1L);

        AlternativaRespuesta alternativa2 =
                new AlternativaRespuesta(2, "SIEMPRE");

        alternativa2.setId(2L);

        opcion.agregarAlternativa(alternativa1);
        opcion.agregarAlternativa(alternativa2);

        return opcion;
    }

    private OpcionRespuestaAltaDTO crearDatosValidos() {

        return new OpcionRespuestaAltaDTO(
                "Nivel de conocimiento",
                "Escala de conocimientos",
                new ArrayList<>(List.of(
                        new AlternativaRespuestaAltaDTO(
                                1, "Basico"
                        ),
                        new AlternativaRespuestaAltaDTO(
                                2, "Intermedio"
                        ),
                        new AlternativaRespuestaAltaDTO(
                                3, "Avanzado"
                        )
                ))
        );
    }

    // ==========================================
    // CU024 - GESTIONAR OPCIONES DE RESPUESTA
    // ==========================================

    @Test
    void obtenerOpcionesRespuesta_devuelveTodasLasOpciones() {

        when(opcionRespuestaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.obtenerOpcionesRespuesta();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("FRECUENCIA", resultado.get(0).getNombre());

        assertEquals(
                "ESCALA DE FRECUENCIA",
                resultado.get(0).getDescripcion()
        );

        assertEquals(
                2,
                resultado.get(0).getAlternativas().size()
        );

        assertEquals(
                "NUNCA",
                resultado.get(0).getAlternativas().get(0)
                        .getDescripcion()
        );

        verify(opcionRespuestaRepository)
                .findAllByOrderByNombreAsc();
    }

    @Test
    void obtenerOpcionesRespuesta_sinRegistros_devuelveListaVacia() {

        when(opcionRespuestaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of());

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.obtenerOpcionesRespuesta();

        assertTrue(resultado.isEmpty());

        verify(opcionRespuestaRepository)
                .findAllByOrderByNombreAsc();
    }

    @Test
    void buscarOpcionesRespuesta_nombreParcial_devuelveCoincidencias() {

        when(opcionRespuestaRepository
                .findByNombreContainingIgnoreCaseOrderByNombreAsc("frec"))
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta("frec");

        assertEquals(1, resultado.size());
        assertEquals("FRECUENCIA", resultado.get(0).getNombre());

        verify(opcionRespuestaRepository)
                .findByNombreContainingIgnoreCaseOrderByNombreAsc("frec");
    }

    @Test
    void buscarOpcionesRespuesta_nombreNulo_devuelveTodas() {

        when(opcionRespuestaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta(null);

        assertEquals(1, resultado.size());

        verify(opcionRespuestaRepository)
                .findAllByOrderByNombreAsc();
    }

    @Test
    void buscarOpcionesRespuesta_nombreVacio_devuelveTodas() {

        when(opcionRespuestaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta("");

        assertEquals(1, resultado.size());

        verify(opcionRespuestaRepository)
                .findAllByOrderByNombreAsc();
    }

    @Test
    void buscarOpcionesRespuesta_nombreConEspacios_devuelveTodas() {

        when(opcionRespuestaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta("   ");

        assertEquals(1, resultado.size());

        verify(opcionRespuestaRepository)
                .findAllByOrderByNombreAsc();
    }

    @Test
    void buscarOpcionesRespuesta_eliminaEspaciosDelCriterio() {

        when(opcionRespuestaRepository
                .findByNombreContainingIgnoreCaseOrderByNombreAsc("FREC"))
                .thenReturn(List.of(crearOpcionRespuesta()));

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta(" FREC ");

        assertEquals(1, resultado.size());

        verify(opcionRespuestaRepository)
                .findByNombreContainingIgnoreCaseOrderByNombreAsc("FREC");
    }

    @Test
    void buscarOpcionesRespuesta_sinCoincidencias_devuelveListaVacia() {

        when(opcionRespuestaRepository
                .findByNombreContainingIgnoreCaseOrderByNombreAsc("XYZ"))
                .thenReturn(List.of());

        List<OpcionRespuestaDTO> resultado =
                opcionRespuestaService.buscarOpcionesRespuesta("XYZ");

        assertTrue(resultado.isEmpty());
    }

    @Test
    void obtenerOpcionRespuesta_idExistente_devuelveOpcion() {

        when(opcionRespuestaRepository.findById(1L))
                .thenReturn(Optional.of(crearOpcionRespuesta()));

        OpcionRespuestaDTO resultado =
                opcionRespuestaService.obtenerOpcionRespuesta(1L);

        assertEquals(1L, resultado.getId());
        assertEquals("FRECUENCIA", resultado.getNombre());
        assertEquals(2, resultado.getAlternativas().size());

        verify(opcionRespuestaRepository).findById(1L);
    }

    @Test
    void obtenerOpcionRespuesta_idInexistente_lanzaExcepcion() {

        when(opcionRespuestaRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> opcionRespuestaService
                        .obtenerOpcionRespuesta(999L)
        );

        verify(opcionRespuestaRepository).findById(999L);
    }

    // ==========================================
    // CU029 - DAR DE ALTA OPCIÓN DE RESPUESTA
    // ==========================================

    @Test
    void darDeAltaOpcionRespuesta_datosValidos_guardaOpcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        when(opcionRespuestaRepository.existsByNombreIgnoreCase(
                "NIVEL DE CONOCIMIENTO"
        )).thenReturn(false);

        when(opcionRespuestaRepository.save(any(OpcionRespuesta.class)))
                .thenAnswer(invocacion -> {

                    OpcionRespuesta opcion =
                            invocacion.getArgument(0);

                    opcion.setId(10L);

                    return opcion;
                });

        OpcionRespuestaDTO resultado =
                opcionRespuestaService.darDeAltaOpcionRespuesta(datos);

        assertNotNull(resultado);
        assertEquals(10L, resultado.getId());
        assertEquals("NIVEL DE CONOCIMIENTO", resultado.getNombre());

        assertEquals(
                "ESCALA DE CONOCIMIENTOS",
                resultado.getDescripcion()
        );

        assertEquals(3, resultado.getAlternativas().size());

        assertEquals(
                "BASICO",
                resultado.getAlternativas().get(0).getDescripcion()
        );

        assertEquals(
                "INTERMEDIO",
                resultado.getAlternativas().get(1).getDescripcion()
        );

        assertEquals(
                "AVANZADO",
                resultado.getAlternativas().get(2).getDescripcion()
        );

        verify(opcionRespuestaRepository)
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_normalizaMayusculasYEspacios() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setNombre("  nivel de conocimiento  ");
        datos.setDescripcion("  escala de conocimientos  ");

        datos.getAlternativas().get(0)
                .setDescripcion("  basico  ");

        when(opcionRespuestaRepository.save(any(OpcionRespuesta.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        OpcionRespuestaDTO resultado =
                opcionRespuestaService.darDeAltaOpcionRespuesta(datos);

        assertEquals("NIVEL DE CONOCIMIENTO", resultado.getNombre());

        assertEquals(
                "ESCALA DE CONOCIMIENTOS",
                resultado.getDescripcion()
        );

        assertEquals(
                "BASICO",
                resultado.getAlternativas().get(0).getDescripcion()
        );

        verify(opcionRespuestaRepository)
                .existsByNombreIgnoreCase("NIVEL DE CONOCIMIENTO");
    }

    @Test
    void darDeAltaOpcionRespuesta_alternativasDesordenadas_lasOrdena() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setAlternativas(List.of(
                new AlternativaRespuestaAltaDTO(3, "Avanzado"),
                new AlternativaRespuestaAltaDTO(1, "Basico"),
                new AlternativaRespuestaAltaDTO(2, "Intermedio")
        ));

        when(opcionRespuestaRepository.save(any(OpcionRespuesta.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        OpcionRespuestaDTO resultado =
                opcionRespuestaService.darDeAltaOpcionRespuesta(datos);

        assertEquals(
                1,
                resultado.getAlternativas().get(0)
                        .getOrdenVisualizacion()
        );

        assertEquals(
                2,
                resultado.getAlternativas().get(1)
                        .getOrdenVisualizacion()
        );

        assertEquals(
                3,
                resultado.getAlternativas().get(2)
                        .getOrdenVisualizacion()
        );

        verify(opcionRespuestaRepository)
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_nombreDuplicado_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        when(opcionRespuestaRepository.existsByNombreIgnoreCase(
                "NIVEL DE CONOCIMIENTO"
        )).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

    // ==========================================
    // VALIDACIONES DE CAMPOS OBLIGATORIOS
    // ==========================================

    @Test
    void darDeAltaOpcionRespuesta_datosNulos_lanzaExcepcion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(null)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_nombreNulo_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setNombre(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_nombreVacio_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setNombre("   ");

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionNula_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setDescripcion(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionVacia_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setDescripcion("   ");

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    // ==========================================
    // VALIDACIONES DE LONGITUD
    // ==========================================

    @Test
    void darDeAltaOpcionRespuesta_nombreDemasiadoLargo_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setNombre("A".repeat(256));

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionDemasiadoLarga_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setDescripcion("A".repeat(501));

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_alternativaDemasiadoLarga_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setDescripcion("A".repeat(501));

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    // ==========================================
    // VALIDACIONES DE LISTA DE ALTERNATIVAS
    // ==========================================

    @Test
    void darDeAltaOpcionRespuesta_listaNula_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setAlternativas(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_listaVacia_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setAlternativas(List.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_unaSolaAlternativa_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setAlternativas(List.of(
                new AlternativaRespuestaAltaDTO(1, "UNICA")
        ));

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_alternativaNula_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().set(0, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_ordenNulo_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setOrdenVisualizacion(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_ordenCero_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setOrdenVisualizacion(0);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_ordenNegativo_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setOrdenVisualizacion(-1);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionAlternativaNula_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setDescripcion(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionAlternativaVacia_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(0)
                .setDescripcion("   ");

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verifyNoInteractions(opcionRespuestaRepository);
    }

    // ==========================================
    // VALIDACIONES DE REGLAS DE NEGOCIO
    // ==========================================

    @Test
    void darDeAltaOpcionRespuesta_ordenesRepetidos_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(1)
                .setOrdenVisualizacion(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_ordenesNoConsecutivos_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(2)
                .setOrdenVisualizacion(5);

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_ordenesNoComienzanEnUno_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.setAlternativas(List.of(
                new AlternativaRespuestaAltaDTO(2, "BASICO"),
                new AlternativaRespuestaAltaDTO(3, "INTERMEDIO"),
                new AlternativaRespuestaAltaDTO(4, "AVANZADO")
        ));

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionesRepetidas_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(1)
                .setDescripcion("BASICO");

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

    @Test
    void darDeAltaOpcionRespuesta_descripcionesRepetidasNormalizadas_lanzaExcepcion() {

        OpcionRespuestaAltaDTO datos = crearDatosValidos();

        datos.getAlternativas().get(1)
                .setDescripcion("  basico  ");

        assertThrows(
                IllegalArgumentException.class,
                () -> opcionRespuestaService
                        .darDeAltaOpcionRespuesta(datos)
        );

        verify(opcionRespuestaRepository, never())
                .save(any(OpcionRespuesta.class));
    }

}
