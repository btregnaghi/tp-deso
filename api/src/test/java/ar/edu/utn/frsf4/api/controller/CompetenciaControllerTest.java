package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.AltaCompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.service.CompetenciaService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// El control de sesión se prueba aparte en InterceptorSesionTest.
@WebMvcTest(controllers = CompetenciaController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = {ConfiguracionWeb.class, InterceptorSesion.class}))
class CompetenciaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompetenciaService competenciaService;

    @Test
    void darDeAltaCompetencia_conDatosValidos_retorna201() throws Exception {
        Competencia creada = new Competencia(
                "COMP09",
                "ARQUITECTURA DE SOFTWARE",
                "PATRONES Y DISEÑO EN CAPAS",
                TipoCompetencia.TECNICA
        );
        creada.setId(9L);

        when(competenciaService.darDeAltaCompetencia(any(AltaCompetenciaDTO.class)))
                .thenReturn(creada);

        String json = """
                {
                  "codigo": "comp09",
                  "nombre": "Arquitectura de software",
                  "descripcion": "Patrones y diseño en capas",
                  "tipo": "TECNICA"
                }
                """;

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.codigo").value("COMP09"))
                .andExpect(jsonPath("$.nombre").value("ARQUITECTURA DE SOFTWARE"))
                .andExpect(jsonPath("$.tipo").value("TECNICA"));
    }

    @Test
    void darDeAltaCompetencia_conCamposFaltantes_retorna400Detallado() throws Exception {
        String json = """
                {
                  "codigo": "",
                  "nombre": "ARQUITECTURA",
                  "descripcion": "",
                  "tipo": null
                }
                """;

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.errores").isArray())
                .andExpect(jsonPath("$.erroresPorCampo.codigo").exists())
                .andExpect(jsonPath("$.erroresPorCampo.descripcion").exists())
                .andExpect(jsonPath("$.erroresPorCampo.tipo").exists());

        verifyNoInteractions(competenciaService);
    }

    @Test
    void darDeAltaCompetencia_conTipoInvalido_retorna400() throws Exception {
        String json = """
                {
                  "codigo": "COMP10",
                  "nombre": "SEGURIDAD",
                  "descripcion": "DESCRIPCION",
                  "tipo": "INVALIDO"
                }
                """;

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());

        verifyNoInteractions(competenciaService);
    }

    @Test
    void darDeAltaCompetencia_siCodigoONombreDuplicado_retorna409() throws Exception {
        when(competenciaService.darDeAltaCompetencia(any(AltaCompetenciaDTO.class)))
                .thenThrow(new IllegalStateException("Ya existe una competencia con el código \"COMP01\"."));

        String json = """
                {
                  "codigo": "COMP01",
                  "nombre": "NUEVA",
                  "descripcion": "DESCRIPCION",
                  "tipo": "TECNICA"
                }
                """;

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una competencia con el código \"COMP01\"."));
    }

    @Test
    void listarCompetencias_retorna200ConDetalle() throws Exception {
        CompetenciaResumenDTO resumen = new CompetenciaResumenDTO(
                1L, "COMP01", "PROGRAMACION JAVA", "POO Y SPRING", TipoCompetencia.TECNICA, null
        );
        when(competenciaService.listarCompetencias(null, null)).thenReturn(List.of(resumen));

        mockMvc.perform(get("/api/competencias/detalle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("COMP01"))
                .andExpect(jsonPath("$[0].nombre").value("PROGRAMACION JAVA"))
                .andExpect(jsonPath("$[0].tipo").value("TECNICA"));
    }

    @Test
    void obtenerParaSelect_retorna200Ordenado() throws Exception {
        when(competenciaService.obtenerCompetenciasParaSelect())
                .thenReturn(List.of(new CompetenciaDTO(1L, "BASES DE DATOS")));

        mockMvc.perform(get("/api/competencias/select"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("BASES DE DATOS"));
    }
}
