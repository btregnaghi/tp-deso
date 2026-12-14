package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.CandidatoCsvDTO;
import ar.edu.utn.frsf4.api.dto.ResultadoImportacionDTO;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.enums.Genero;
import ar.edu.utn.frsf4.api.model.enums.NivelEscolaridad;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import ar.edu.utn.frsf4.api.service.importacion.ImportadorArchivoTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Lógica de negocio del CU006 - Importar candidatos desde archivo CSV separado por punto y coma.
 * Implementa {@link ImportadorArchivoTemplate} (patrón Template Method).
 */
@Service
public class ImportacionCandidatoService
        extends ImportadorArchivoTemplate<CandidatoCsvDTO, ResultadoImportacionDTO> {

    private static final String SEPARADOR = ";";
    private static final Pattern PATRON_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private static final List<String> COLUMNAS_ESPERADAS = List.of(
            "nro candidato",
            "apellido",
            "nombre",
            "nro documento",
            "tipo documento",
            "fecha de nacimiento",
            "genero",
            "nacionalidad",
            "email",
            "escolaridad",
            "eliminado"
    );

    private final CandidatoRepository candidatoRepository;

    public ImportacionCandidatoService(CandidatoRepository candidatoRepository) {
        this.candidatoRepository = candidatoRepository;
    }

    @Transactional
    public ResultadoImportacionDTO importarCandidatos(MultipartFile archivo) {
        return super.ejecutarImportacion(archivo);
    }

    @Override
    protected void validarArchivo(MultipartFile archivo) {
        super.validarArchivo(archivo);
        String nombre = archivo.getOriginalFilename();
        if (nombre != null && !nombre.isBlank()
                && !nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("El archivo debe tener extensión .csv.");
        }
    }

    @Override
    protected List<CandidatoCsvDTO> parsearArchivo(InputStream flujo) throws IOException {
        List<CandidatoCsvDTO> registros = new ArrayList<>();

        try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
            String encabezado = lector.readLine();
            if (encabezado == null) {
                throw new IllegalArgumentException("El archivo CSV está vacío.");
            }

            // Quitar BOM UTF-8 si fue generado por Excel / Windows
            encabezado = quitarBom(encabezado);
            validarEncabezado(encabezado);

            String linea;
            int nroLinea = 1;
            while ((linea = lector.readLine()) != null) {
                nroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                registros.add(parsearFila(linea, nroLinea));
            }
        }

        return registros;
    }

    @Override
    protected void validarRegistros(List<CandidatoCsvDTO> registros) {
        super.validarRegistros(registros);

        Set<Integer> nrosVistos = new HashSet<>();
        for (CandidatoCsvDTO registro : registros) {
            if (!nrosVistos.add(registro.getNroCandidato())) {
                throw new IllegalArgumentException(
                        "El archivo contiene el Nro candidato duplicado: " + registro.getNroCandidato());
            }
        }
    }

    @Override
    protected ResultadoImportacionDTO procesarRegistros(List<CandidatoCsvDTO> registros) {
        int creados = 0;
        int actualizados = 0;
        int eliminados = 0;

        for (CandidatoCsvDTO fila : registros) {
            Optional<Candidato> existenteOpt = candidatoRepository.findByNroCandidato(fila.getNroCandidato());

            if (existenteOpt.isEmpty()) {
                Candidato nuevo = construirNuevoCandidato(fila);
                candidatoRepository.save(nuevo);
                if (fila.isEliminado()) {
                    eliminados++;
                } else {
                    creados++;
                }
            } else {
                Candidato existente = existenteOpt.get();
                boolean estabaEliminado = existente.isEliminado();
                boolean huboCambios = hayCambios(existente, fila);

                aplicarDatos(existente, fila);

                if (fila.isEliminado()) {
                    candidatoRepository.save(existente);
                    if (!estabaEliminado) {
                        eliminados++;
                    } else if (huboCambios) {
                        actualizados++;
                    }
                } else if (estabaEliminado || huboCambios) {
                    candidatoRepository.save(existente);
                    actualizados++;
                }
            }
        }

        return new ResultadoImportacionDTO(creados, actualizados, eliminados, registros.size());
    }

    private void validarEncabezado(String encabezado) {
        String[] columnas = encabezado.split(SEPARADOR, -1);
        if (columnas.length != COLUMNAS_ESPERADAS.size()) {
            throw new IllegalArgumentException(
                    "El encabezado del CSV debe contener exactamente "
                            + COLUMNAS_ESPERADAS.size()
                            + " columnas separadas por punto y coma (;).");
        }

        for (int i = 0; i < COLUMNAS_ESPERADAS.size(); i++) {
            String recibida = normalizarEncabezado(columnas[i]);
            String esperada = COLUMNAS_ESPERADAS.get(i);
            if (!esperada.equals(recibida)) {
                throw new IllegalArgumentException(
                        "Columna inválida en posición " + (i + 1)
                                + ": se esperaba '" + esperada + "' y se encontró '" + columnas[i].trim() + "'.");
            }
        }
    }

    private CandidatoCsvDTO parsearFila(String linea, int nroLinea) {
        String[] campos = linea.split(SEPARADOR, -1);
        if (campos.length != COLUMNAS_ESPERADAS.size()) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": cantidad de columnas incorrecta (se esperaban "
                            + COLUMNAS_ESPERADAS.size() + ").");
        }

        Integer nroCandidato = parsearEnteroPositivo(campos[0], "Nro candidato", nroLinea);
        String apellido = exigirTexto(campos[1], "Apellido", nroLinea);
        String nombre = exigirTexto(campos[2], "Nombre", nroLinea);
        Integer nroDoc = parsearEnteroPositivo(campos[3], "Nro documento", nroLinea);
        TipoDocumento tipoDoc = parsearTipoDocumento(campos[4], nroLinea);
        LocalDate fechaNacimiento = parsearFechaOpcional(campos[5], nroLinea);
        Genero genero = parsearGeneroOpcional(campos[6], nroLinea);
        String nacionalidad = textoOpcional(campos[7]);
        String email = parsearEmailOpcional(campos[8], nroLinea);
        NivelEscolaridad escolaridad = parsearEscolaridadOpcional(campos[9], nroLinea);
        boolean eliminado = parsearBooleanoObligatorio(campos[10], nroLinea);

        return new CandidatoCsvDTO(
                nroCandidato, apellido, nombre, nroDoc, tipoDoc,
                fechaNacimiento, genero, nacionalidad, email, escolaridad, eliminado
        );
    }

    private Integer parsearEnteroPositivo(String valor, String campo, int nroLinea) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Línea " + nroLinea + ": el campo '" + campo + "' es obligatorio.");
        }
        try {
            int numero = Integer.parseInt(limpio);
            if (numero <= 0) {
                throw new IllegalArgumentException(
                        "Línea " + nroLinea + ": '" + campo + "' debe ser mayor que cero.");
            }
            return numero;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": '" + campo + "' debe ser un número entero válido.");
        }
    }

    private String exigirTexto(String valor, String campo, int nroLinea) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Línea " + nroLinea + ": el campo '" + campo + "' es obligatorio.");
        }
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": '" + campo + "' supera los 255 caracteres.");
        }
        return limpio;
    }

    private TipoDocumento parsearTipoDocumento(String valor, int nroLinea) {
        String limpio = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Línea " + nroLinea + ": el campo 'Tipo documento' es obligatorio.");
        }
        try {
            return TipoDocumento.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": 'Tipo documento' inválido ('" + valor.trim()
                            + "'). Valores permitidos: DNI, LE, LC, PP.");
        }
    }

    private LocalDate parsearFechaOpcional(String valor, int nroLinea) {
        String limpio = textoOpcional(valor);
        if (limpio == null) {
            return null;
        }
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": 'Fecha de nacimiento' inválida ('" + limpio
                            + "'). Formato esperado: aaaa-mm-dd.");
        }
    }

    private Genero parsearGeneroOpcional(String valor, int nroLinea) {
        String limpio = textoOpcional(valor);
        if (limpio == null) {
            return null;
        }
        try {
            return Genero.valueOf(limpio.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": 'Género' inválido ('" + limpio + "'). Valores permitidos: H, M.");
        }
    }

    private String parsearEmailOpcional(String valor, int nroLinea) {
        String limpio = textoOpcional(valor);
        if (limpio == null) {
            return null;
        }
        if (!PATRON_EMAIL.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": el formato de 'Email' es inválido ('" + limpio + "').");
        }
        return limpio;
    }

    private NivelEscolaridad parsearEscolaridadOpcional(String valor, int nroLinea) {
        String limpio = textoOpcional(valor);
        if (limpio == null) {
            return null;
        }
        String normalizado = quitarAcentos(limpio)
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", "_");
        try {
            return NivelEscolaridad.valueOf(normalizado);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Línea " + nroLinea + ": 'Escolaridad' inválida ('" + limpio
                            + "'). Valores permitidos: PRIMARIO_COMPLETO, SECUNDARIO_COMPLETO, "
                            + "UNIVERSITARIO_INCOMPLETO, UNIVERSITARIO_COMPLETO.");
        }
    }

    private boolean parsearBooleanoObligatorio(String valor, int nroLinea) {
        String limpio = valor == null ? "" : valor.trim();
        if ("true".equalsIgnoreCase(limpio)) {
            return true;
        }
        if ("false".equalsIgnoreCase(limpio)) {
            return false;
        }
        throw new IllegalArgumentException(
                "Línea " + nroLinea + ": 'Eliminado' debe ser True o False.");
    }

    private Candidato construirNuevoCandidato(CandidatoCsvDTO fila) {
        Candidato candidato = new Candidato(
                fila.getNroCandidato(),
                fila.getApellido(),
                fila.getNombre(),
                fila.getTipoDoc(),
                fila.getNroDoc(),
                fila.getFechaNacimiento(),
                fila.getGenero(),
                fila.getNacionalidad(),
                fila.getEmail(),
                fila.getEscolaridad()
        );
        candidato.setEliminado(fila.isEliminado());
        return candidato;
    }

    private void aplicarDatos(Candidato candidato, CandidatoCsvDTO fila) {
        candidato.setApellido(fila.getApellido());
        candidato.setNombre(fila.getNombre());
        candidato.setTipoDoc(fila.getTipoDoc());
        candidato.setNroDoc(fila.getNroDoc());
        candidato.setFechaNacimiento(fila.getFechaNacimiento());
        candidato.setGenero(fila.getGenero());
        candidato.setNacionalidad(fila.getNacionalidad());
        candidato.setEmail(fila.getEmail());
        candidato.setEscolaridad(fila.getEscolaridad());
        candidato.setEliminado(fila.isEliminado());
    }

    private boolean hayCambios(Candidato actual, CandidatoCsvDTO nuevo) {
        return !Objects.equals(actual.getApellido(), nuevo.getApellido())
                || !Objects.equals(actual.getNombre(), nuevo.getNombre())
                || actual.getTipoDoc() != nuevo.getTipoDoc()
                || !Objects.equals(actual.getNroDoc(), nuevo.getNroDoc())
                || !Objects.equals(actual.getFechaNacimiento(), nuevo.getFechaNacimiento())
                || actual.getGenero() != nuevo.getGenero()
                || !Objects.equals(actual.getNacionalidad(), nuevo.getNacionalidad())
                || !Objects.equals(actual.getEmail(), nuevo.getEmail())
                || actual.getEscolaridad() != nuevo.getEscolaridad()
                || actual.isEliminado() != nuevo.isEliminado();
    }

    private String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private String quitarBom(String linea) {
        return linea.startsWith("\uFEFF") ? linea.substring(1) : linea;
    }

    private String normalizarEncabezado(String columna) {
        return quitarAcentos(columna.trim())
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    private String quitarAcentos(String texto) {
        String descompuesto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return descompuesto.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
