package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.ResultadoImportacionDTO;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.enums.Genero;
import ar.edu.utn.frsf4.api.model.enums.NivelEscolaridad;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImportacionCandidatoServiceTest {

    @Mock
    private CandidatoRepository candidatoRepository;

    @InjectMocks
    private ImportacionCandidatoService importacionCandidatoService;

    private static final String ENCABEZADO =
            "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado";

    private MockMultipartFile crearArchivoCsv(String contenido) {
        return new MockMultipartFile(
                "archivo",
                "candidatos.csv",
                "text/csv",
                contenido.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Test
    void importarCandidatos_creaActualizaYEliminaConEstadisticasExactas() {
        Candidato existenteModificable = new Candidato(
                1001, "Gómez", "María", TipoDocumento.DNI, 38111222,
                LocalDate.of(1994, 3, 12), Genero.M, "Argentina",
                "viejo@mail.com", NivelEscolaridad.UNIVERSITARIO_COMPLETO
        );

        Candidato existenteSinCambios = new Candidato(
                1002, "Pérez", "Lucía", TipoDocumento.DNI, 40333444,
                LocalDate.of(1997, 11, 2), Genero.M, "Argentina",
                "lucia@mail.com", NivelEscolaridad.UNIVERSITARIO_INCOMPLETO
        );

        Candidato existenteAEliminar = new Candidato(
                1003, "Sosa", "Diego", TipoDocumento.DNI, 41010101,
                LocalDate.of(1999, 1, 8), Genero.H, "Argentina",
                "diego@mail.com", NivelEscolaridad.SECUNDARIO_COMPLETO
        );

        when(candidatoRepository.findByNroCandidato(1001)).thenReturn(Optional.of(existenteModificable));
        when(candidatoRepository.findByNroCandidato(1002)).thenReturn(Optional.of(existenteSinCambios));
        when(candidatoRepository.findByNroCandidato(1003)).thenReturn(Optional.of(existenteAEliminar));
        when(candidatoRepository.findByNroCandidato(2001)).thenReturn(Optional.empty());
        when(candidatoRepository.save(any(Candidato.class))).thenAnswer(inv -> inv.getArgument(0));

        String csv = "\uFEFF" + String.join("\n",
                ENCABEZADO,
                "1001;Gómez;María;38111222;DNI;1994-03-12;M;Argentina;nuevo@mail.com;Universitario completo;False",
                "1002;Pérez;Lucía;40333444;DNI;1997-11-02;M;Argentina;lucia@mail.com;UNIVERSITARIO_INCOMPLETO;False",
                "1003;Sosa;Diego;41010101;DNI;1999-01-08;H;Argentina;diego@mail.com;SECUNDARIO_COMPLETO;True",
                "2001;Alvarez;Valentina;40888111;PP;;;;;;False"
        );

        ResultadoImportacionDTO resultado = importacionCandidatoService.importarCandidatos(crearArchivoCsv(csv));

        assertEquals(1, resultado.getCreados());
        assertEquals(1, resultado.getActualizados());
        assertEquals(1, resultado.getEliminados());
        assertEquals(4, resultado.getTotalProcesados());
        assertEquals("nuevo@mail.com", existenteModificable.getEmail());
        assertTrue(existenteAEliminar.isEliminado());

        // 1002 no tuvo cambios -> save solo se llama 3 veces (1001, 1003, 2001)
        verify(candidatoRepository, times(3)).save(any(Candidato.class));
    }

    @Test
    void importarCandidatos_reactivaCandidatoPreviamenteEliminadoYCuentaComoActualizado() {
        Candidato eliminado = new Candidato(
                1015, "Herrera", "Paula", TipoDocumento.DNI, 36789789,
                LocalDate.of(1992, 7, 15), Genero.M, "Argentina",
                "paula@mail.com", NivelEscolaridad.UNIVERSITARIO_COMPLETO
        );
        eliminado.setEliminado(true);

        when(candidatoRepository.findByNroCandidato(1015)).thenReturn(Optional.of(eliminado));
        when(candidatoRepository.save(any(Candidato.class))).thenAnswer(inv -> inv.getArgument(0));

        String csv = String.join("\n",
                ENCABEZADO,
                "1015;Herrera;Paula;36789789;DNI;1992-07-15;M;Argentina;paula@mail.com;UNIVERSITARIO_COMPLETO;False"
        );

        ResultadoImportacionDTO resultado = importacionCandidatoService.importarCandidatos(crearArchivoCsv(csv));

        assertEquals(0, resultado.getCreados());
        assertEquals(1, resultado.getActualizados());
        assertEquals(0, resultado.getEliminados());
        assertFalse(eliminado.isEliminado());
    }

    @Test
    void importarCandidatos_archivoInvalidoOVacio_lanzaIllegalArgumentException() {
        MockMultipartFile archivoTxt = new MockMultipartFile(
                "archivo", "candidatos.txt", "text/plain", ENCABEZADO.getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(archivoTxt));

        MockMultipartFile archivoVacio = new MockMultipartFile(
                "archivo", "vacio.csv", "text/csv", new byte[0]);
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(archivoVacio));

        MockMultipartFile soloEncabezado = crearArchivoCsv(ENCABEZADO + "\n");
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(soloEncabezado));
    }

    @Test
    void importarCandidatos_encabezadoIncorrectoONroCandidatoDuplicado_lanzaIllegalArgumentException() {
        String encabezadoMalo = "Nro;Apellido;Nombre;Doc;Tipo;Fecha;Genero;Nac;Email;Esc;Eliminado\n1;A;B;2;DNI;;;;;;False";
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(crearArchivoCsv(encabezadoMalo)));

        String duplicados = String.join("\n",
                ENCABEZADO,
                "1001;Gómez;María;38111222;DNI;1994-03-12;M;Argentina;a@mail.com;UNIVERSITARIO_COMPLETO;False",
                "1001;Gómez;Juan;36222333;DNI;1991-07-25;H;Argentina;b@mail.com;UNIVERSITARIO_COMPLETO;False"
        );
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(crearArchivoCsv(duplicados)));
        verifyNoInteractions(candidatoRepository);
    }

    @Test
    void importarCandidatos_camposInvalidosEnFila_lanzaIllegalArgumentExceptionConNumeroLinea() {
        String fechaInvalida = String.join("\n",
                ENCABEZADO,
                "1001;Gómez;María;38111222;DNI;12/03/1994;M;Argentina;a@mail.com;UNIVERSITARIO_COMPLETO;False"
        );
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(crearArchivoCsv(fechaInvalida))
        );
        assertTrue(ex.getMessage().contains("Línea 2"));

        String emailInvalido = String.join("\n",
                ENCABEZADO,
                "1001;Gómez;María;38111222;DNI;1994-03-12;M;Argentina;correo-sin-arroba;UNIVERSITARIO_COMPLETO;False"
        );
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(crearArchivoCsv(emailInvalido)));

        String eliminadoInvalido = String.join("\n",
                ENCABEZADO,
                "1001;Gómez;María;38111222;DNI;1994-03-12;M;Argentina;a@mail.com;UNIVERSITARIO_COMPLETO;SI"
        );
        assertThrows(IllegalArgumentException.class,
                () -> importacionCandidatoService.importarCandidatos(crearArchivoCsv(eliminadoInvalido)));
    }
}
