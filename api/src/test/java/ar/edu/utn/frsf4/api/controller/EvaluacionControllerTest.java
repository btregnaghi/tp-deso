package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.ClaveEvaluacionCandidatoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.service.EvaluacionService;
import ar.edu.utn.frsf4.api.config.ConfiguracionWeb;
import ar.edu.utn.frsf4.api.config.InterceptorSesion;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El control de sesión se prueba aparte en InterceptorSesionTest.
@WebMvcTest(controllers = EvaluacionController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = {ConfiguracionWeb.class, InterceptorSesion.class}))
class EvaluacionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EvaluacionService evaluacionService;

    @Test
    void validarCompetenciasEvaluables_retorna200() throws Exception {
        when(evaluacionService.validarCompetenciasEvaluables(3L))
                .thenReturn(List.of(new CompetenciaDTO(5L, "Liderazgo")));

        mockMvc.perform(get("/api/evaluaciones/competencias-validas").param("idPuesto", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].nombre").value("Liderazgo"));
    }

    @Test
    void crearEvaluacion_conDatosValidos_retorna201ConClavesYDocumentos() throws Exception {
        ClaveEvaluacionCandidatoDTO clave = new ClaveEvaluacionCandidatoDTO(
                13L, 1013, "Sofía", "Benítez", TipoDocumento.DNI, 40123123, "Ab12Cd34"
        );
        when(evaluacionService.crearEvaluacion(1L, List.of(13L))).thenReturn(List.of(clave));

        String json = """
                {
                  "idPuesto": 1,
                  "idsCandidatos": [13]
                }
                """;

        mockMvc.perform(post("/api/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").value(13))
                .andExpect(jsonPath("$[0].apellido").value("Benítez"))
                .andExpect(jsonPath("$[0].tipoDoc").value("DNI"))
                .andExpect(jsonPath("$[0].nroDoc").value(40123123))
                .andExpect(jsonPath("$[0].claveAcceso").value("Ab12Cd34"));
    }

    @Test
    void crearEvaluacion_conCamposFaltantes_retorna400() throws Exception {
        String json = """
                {
                  "idPuesto": null,
                  "idsCandidatos": []
                }
                """;

        mockMvc.perform(post("/api/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.erroresPorCampo.idPuesto").exists())
                .andExpect(jsonPath("$.erroresPorCampo.idsCandidatos").exists());

        verifyNoInteractions(evaluacionService);
    }

    @Test
    void crearEvaluacion_conPuestoInexistenteOConflicto_retorna404Y409() throws Exception {
        when(evaluacionService.crearEvaluacion(99L, List.of(13L)))
                .thenThrow(new NoSuchElementException("No existe un puesto con ese Id"));
        when(evaluacionService.crearEvaluacion(1L, List.of(9L)))
                .thenThrow(new IllegalStateException("Los siguientes candidatos poseen cuestionarios activos o en proceso: Silva"));

        mockMvc.perform(post("/api/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "idPuesto": 99, "idsCandidatos": [13] }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(post("/api/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "idPuesto": 1, "idsCandidatos": [9] }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
    }
}
