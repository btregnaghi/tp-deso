package ar.edu.utn.frsf4.api.controller;

import ar.edu.utn.frsf4.api.dto.AltaPuestoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaPonderadaDTO;
import ar.edu.utn.frsf4.api.dto.DetallePuestoDTO;
import ar.edu.utn.frsf4.api.dto.EmpresaDTO;
import ar.edu.utn.frsf4.api.dto.PuestoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import ar.edu.utn.frsf4.api.service.PuestoService;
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
@WebMvcTest(controllers = PuestoController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = {ConfiguracionWeb.class, InterceptorSesion.class}))
class PuestoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PuestoService puestoService;

    @Test
    void endpointsExistentesDeConsulta_siguenFuncionandoSinColision() throws Exception {
        when(puestoService.obtenerPuestosDisponibles())
                .thenReturn(List.of(new PuestoDTO(1L, "DEV01", "DESARROLLADOR JAVA", "Sistemas del Litoral S.A.")));
        when(puestoService.obtenerDetallePuesto("DEV01"))
                .thenReturn(new DetallePuestoDTO("DEV01", "DESARROLLADOR JAVA", "Sistemas del Litoral S.A.", List.of()));
        when(puestoService.buscarPuesto(1L))
                .thenReturn(new DetallePuestoDTO("DEV01", "DESARROLLADOR JAVA", "Sistemas del Litoral S.A.", List.of()));

        mockMvc.perform(get("/api/puestos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("DEV01"));

        mockMvc.perform(get("/api/puestos/DEV01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("DESARROLLADOR JAVA"));

        mockMvc.perform(get("/api/puestos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("DEV01"));
    }

    @Test
    void obtenerEmpresasParaSelect_yListarPuestos_enrutanExactamente() throws Exception {
        when(puestoService.obtenerEmpresasParaSelect())
                .thenReturn(List.of(new EmpresaDTO(1L, "Sistemas del Litoral S.A.")));
        when(puestoService.listarPuestos())
                .thenReturn(List.of(new PuestoResumenDTO(
                        1L, "DEV01", "DESARROLLADOR JAVA", "BACKEND", 1L, "Sistemas del Litoral S.A.",
                        List.of(new CompetenciaPonderadaDTO(1L, "COMP01", "PROGRAMACION JAVA", 8))
                )));

        mockMvc.perform(get("/api/puestos/empresas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Sistemas del Litoral S.A."));

        mockMvc.perform(get("/api/puestos/detalle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("DEV01"))
                .andExpect(jsonPath("$[0].competencias[0].ponderacion").value(8));
    }

    @Test
    void darDeAltaPuesto_conDatosValidos_retorna201() throws Exception {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);
        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);

        Puesto creado = Puesto.builder()
                .codigo("ARQ01")
                .nombre("ARQUITECTO JAVA")
                .descripcion("DISEÑO Y ARQUITECTURA")
                .empresa(empresa)
                .agregarCaracteristica(java, 9)
                .build();
        creado.setId(10L);

        when(puestoService.darDeAltaPuesto(any(AltaPuestoDTO.class))).thenReturn(creado);

        String json = """
                {
                  "codigo": "arq01",
                  "nombre": "Arquitecto Java",
                  "descripcion": "Diseño y arquitectura",
                  "idEmpresa": 1,
                  "caracteristicas": [
                    { "idCompetencia": 1, "ponderacionRequerida": 9 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/puestos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.codigo").value("ARQ01"))
                .andExpect(jsonPath("$.nombre").value("ARQUITECTO JAVA"))
                .andExpect(jsonPath("$.empresa").value("Sistemas del Litoral S.A."))
                .andExpect(jsonPath("$.competencias[0].ponderacion").value(9));
    }

    @Test
    void darDeAltaPuesto_conCamposFaltantes_retorna400Detallado() throws Exception {
        String json = """
                {
                  "codigo": "",
                  "nombre": "",
                  "descripcion": "",
                  "idEmpresa": null,
                  "caracteristicas": []
                }
                """;

        mockMvc.perform(post("/api/puestos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.errores").isArray())
                .andExpect(jsonPath("$.erroresPorCampo.codigo").exists())
                .andExpect(jsonPath("$.erroresPorCampo.nombre").exists())
                .andExpect(jsonPath("$.erroresPorCampo.descripcion").exists())
                .andExpect(jsonPath("$.erroresPorCampo.idEmpresa").exists())
                .andExpect(jsonPath("$.erroresPorCampo.caracteristicas").exists());

        verifyNoInteractions(puestoService);
    }

    @Test
    void darDeAltaPuesto_conCodigoONombreExistente_retorna409() throws Exception {
        when(puestoService.darDeAltaPuesto(any(AltaPuestoDTO.class)))
                .thenThrow(new IllegalStateException("Ya existe un puesto con el código \"DEV01\"."));

        String json = """
                {
                  "codigo": "DEV01",
                  "nombre": "OTRO NOMBRE",
                  "descripcion": "DESCRIPCION",
                  "idEmpresa": 1,
                  "caracteristicas": [
                    { "idCompetencia": 1, "ponderacionRequerida": 8 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/puestos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
    }
}
