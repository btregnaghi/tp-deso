package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.AltaFactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.service.FactorService;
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
@WebMvcTest(controllers = FactorController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = {ConfiguracionWeb.class, InterceptorSesion.class}))
class FactorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FactorService factorService;

    @Test
    void darDeAltaFactor_conDatosValidos_retorna201() throws Exception {
        Competencia comp = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        comp.setId(1L);
        Factor creado = new Factor("COMP01-F03", "STREAMS Y LAMBDAS", "API STREAM", 3, comp);
        creado.setId(14L);

        when(factorService.darDeAltaFactor(any(AltaFactorDTO.class))).thenReturn(creado);

        String json = """
                {
                  "codigo": "comp01-f03",
                  "nombre": "Streams y lambdas",
                  "descripcion": "Api stream",
                  "competenciaId": 1,
                  "nroOrden": 3
                }
                """;

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(14))
                .andExpect(jsonPath("$.codigo").value("COMP01-F03"))
                .andExpect(jsonPath("$.nombre").value("STREAMS Y LAMBDAS"))
                .andExpect(jsonPath("$.nroOrden").value(3))
                .andExpect(jsonPath("$.competenciaId").value(1))
                .andExpect(jsonPath("$.competenciaNombre").value("PROGRAMACION JAVA"));
    }

    @Test
    void darDeAltaFactor_conCamposFaltantes_retorna400Detallado() throws Exception {
        String json = """
                {
                  "codigo": "",
                  "nombre": "STREAMS",
                  "descripcion": "",
                  "competenciaId": null,
                  "nroOrden": null
                }
                """;

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.errores").isArray())
                .andExpect(jsonPath("$.erroresPorCampo.codigo").exists())
                .andExpect(jsonPath("$.erroresPorCampo.descripcion").exists())
                .andExpect(jsonPath("$.erroresPorCampo.competenciaId").exists())
                .andExpect(jsonPath("$.erroresPorCampo.nroOrden").exists());

        verifyNoInteractions(factorService);
    }

    @Test
    void darDeAltaFactor_siHayConflictoDeUnicidadUOrden_retorna409() throws Exception {
        when(factorService.darDeAltaFactor(any(AltaFactorDTO.class)))
                .thenThrow(new IllegalStateException("El número de orden 1 ya existe para la competencia \"PROGRAMACION JAVA\"."));

        String json = """
                {
                  "codigo": "COMP01-F03",
                  "nombre": "STREAMS",
                  "descripcion": "API STREAM",
                  "competenciaId": 1,
                  "nroOrden": 1
                }
                """;

        mockMvc.perform(post("/api/factores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void listarFactores_retorna200ConDetalle() throws Exception {
        FactorResumenDTO resumen = new FactorResumenDTO(
                1L, "COMP01-F01", "POO", "CLASES", 1, null, 1L, "PROGRAMACION JAVA"
        );
        when(factorService.listarFactores(1L)).thenReturn(List.of(resumen));

        mockMvc.perform(get("/api/factores/detalle").param("idCompetencia", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("COMP01-F01"))
                .andExpect(jsonPath("$[0].nroOrden").value(1))
                .andExpect(jsonPath("$[0].competenciaNombre").value("PROGRAMACION JAVA"));
    }

    @Test
    void obtenerParaSelect_retorna200() throws Exception {
        when(factorService.obtenerFactoresParaSelect(1L))
                .thenReturn(List.of(new FactorDTO(1L, "POO", 1L)));

        mockMvc.perform(get("/api/factores/select").param("idCompetencia", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("POO"));
    }
}
