package ar.edu.utn.frsf4.api.model.builder;

import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PuestoBuilderTest {

    @Test
    void build_conDatosYLimitesValidos_construyeAgregadoConsistente() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        empresa.setId(1L);

        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);

        Competencia comunicacion = new Competencia("COMP04", "COMUNICACION", "ORAL Y ESCRITA", TipoCompetencia.ACTITUDINAL);
        comunicacion.setId(4L);

        Puesto puesto = Puesto.builder()
                .codigo("  arq01 ")
                .nombre("  arquitecto software ")
                .descripcion(" diseño de arquitectura ")
                .empresa(empresa)
                .agregarCaracteristica(java, 10)
                .agregarCaracteristica(comunicacion, 0)
                .build();

        assertEquals("ARQ01", puesto.getCodigo());
        assertEquals("ARQUITECTO SOFTWARE", puesto.getNombre());
        assertEquals("DISEÑO DE ARQUITECTURA", puesto.getDescripcion());
        assertSame(empresa, puesto.getEmpresa());
        assertEquals(2, puesto.getCaracteristicas().size());
        assertSame(puesto, puesto.getCaracteristicas().get(0).getPuesto());
        assertEquals(10, puesto.getCaracteristicas().get(0).getPonderacion());
        assertEquals(0, puesto.getCaracteristicas().get(1).getPonderacion());
    }

    @Test
    void agregarCaracteristica_competenciaDuplicada_lanzaExcepcion() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");
        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);

        PuestoBuilder builder = Puesto.builder()
                .codigo("DEV02")
                .nombre("DESARROLLADOR FULLSTACK")
                .descripcion("BACKEND Y FRONTEND")
                .empresa(empresa)
                .agregarCaracteristica(java, 8);

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> builder.agregarCaracteristica(java, 6)
        );
        assertTrue(ex.getMessage().contains("solo puede asociarse una vez"));
    }

    @Test
    void agregarCaracteristica_ponderacionFueraDeRangoONula_lanzaExcepcion() {
        Competencia java = new Competencia("COMP01", "PROGRAMACION JAVA", "POO", TipoCompetencia.TECNICA);
        java.setId(1L);

        PuestoBuilder builder = Puesto.builder();

        assertThrows(IllegalArgumentException.class, () -> builder.agregarCaracteristica(null, 5));
        assertThrows(IllegalArgumentException.class, () -> builder.agregarCaracteristica(java, null));
        assertThrows(IllegalArgumentException.class, () -> builder.agregarCaracteristica(java, -1));
        assertThrows(IllegalArgumentException.class, () -> builder.agregarCaracteristica(java, 11));
    }

    @Test
    void build_sinDatosObligatoriosOSinCaracteristicas_lanzaExcepcion() {
        Empresa empresa = new Empresa("Sistemas del Litoral S.A.");

        assertThrows(IllegalStateException.class, () -> Puesto.builder().build());

        PuestoBuilder sinCaracteristicas = Puesto.builder()
                .codigo("DEV02")
                .nombre("DESARROLLADOR")
                .descripcion("JAVA")
                .empresa(empresa);

        assertThrows(IllegalStateException.class, sinCaracteristicas::build);
    }
}
