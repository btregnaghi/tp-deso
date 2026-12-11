package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaCompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Servicio de negocio para la gestión de competencias (CU013 y consultas asociadas).
 */
@Service
public class CompetenciaService {

    private static final int MAX_LONGITUD_CODIGO = 50;
    private static final int MAX_LONGITUD_NOMBRE = 100;
    private static final int MAX_LONGITUD_DESCRIPCION = 255;

    private final CompetenciaRepository competenciaRepository;

    public CompetenciaService(
            CompetenciaRepository competenciaRepository) {
        this.competenciaRepository = competenciaRepository;
    }

    /**
     * Obtiene todas las competencias activas (sin baja lógica) en formato básico para selectores.
     *
     * @return lista de competencias activas
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetenciasActivas() {

        return competenciaRepository.findByFechaBajaIsNull()
                .stream()
                .map(competencia -> new CompetenciaDTO(
                        competencia.getId(),
                        competencia.getNombre()
                ))
                .toList();
    }

    /**
     * Obtiene las competencias activas ordenadas alfabéticamente por nombre para selectores.
     *
     * @return lista ordenada de competencias activas
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetenciasParaSelect() {
        return competenciaRepository.findByFechaBajaIsNullOrderByNombreAsc()
                .stream()
                .map(competencia -> new CompetenciaDTO(
                        competencia.getId(),
                        competencia.getNombre()
                ))
                .toList();
    }

    /**
     * Lista competencias activas aplicando filtros opcionales de tipo "contiene" por código y/o nombre.
     *
     * @param codigo filtro opcional por código
     * @param nombre filtro opcional por nombre
     * @return lista ordenada alfabéticamente con el detalle resumido de cada competencia
     */
    @Transactional(readOnly = true)
    public List<CompetenciaResumenDTO> listarCompetencias(String codigo, String nombre) {
        String codigoFiltro = normalizarFiltro(codigo);
        String nombreFiltro = normalizarFiltro(nombre);

        return competenciaRepository.buscarActivasPorCriterios(codigoFiltro, nombreFiltro)
                .stream()
                .map(CompetenciaResumenDTO::from)
                .toList();
    }

    /**
     * CU013 - Dar de alta competencia.
     * Valida campos obligatorios, longitudes máximas, unicidad de código y nombre activo,
     * normaliza literales a mayúsculas y persiste la nueva competencia.
     *
     * @param datos datos ingresados para la nueva competencia
     * @return la entidad {@link Competencia} persistida
     */
    @Transactional
    public Competencia darDeAltaCompetencia(AltaCompetenciaDTO datos) {
        if (datos == null) {
            throw new IllegalArgumentException(
                    "Debe completar los siguientes campos obligatorios: Código, Nombre, Descripción, Tipo."
            );
        }

        List<String> omisiones = obtenerOmisiones(datos);
        if (!omisiones.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe completar los siguientes campos obligatorios: " + String.join(", ", omisiones) + "."
            );
        }

        String codigoNormalizado = normalizarLiteral(datos.getCodigo());
        String nombreNormalizado = normalizarLiteral(datos.getNombre());
        String descripcionNormalizada = normalizarLiteral(datos.getDescripcion());

        validarLongitudes(codigoNormalizado, nombreNormalizado, descripcionNormalizada);
        validarUnicidad(codigoNormalizado, nombreNormalizado);

        Competencia nuevaCompetencia = new Competencia(
                codigoNormalizado,
                nombreNormalizado,
                descripcionNormalizada,
                datos.getTipo()
        );

        return competenciaRepository.save(nuevaCompetencia);
    }

    private List<String> obtenerOmisiones(AltaCompetenciaDTO datos) {
        List<String> omisiones = new ArrayList<>();

        if (esBlanco(datos.getCodigo())) {
            omisiones.add("Código");
        }
        if (esBlanco(datos.getNombre())) {
            omisiones.add("Nombre");
        }
        if (esBlanco(datos.getDescripcion())) {
            omisiones.add("Descripción");
        }
        if (datos.getTipo() == null) {
            omisiones.add("Tipo");
        }

        return omisiones;
    }

    private void validarLongitudes(String codigo, String nombre, String descripcion) {
        List<String> erroresLongitud = new ArrayList<>();

        if (codigo.length() > MAX_LONGITUD_CODIGO) {
            erroresLongitud.add("El código no puede superar los " + MAX_LONGITUD_CODIGO + " caracteres.");
        }
        if (nombre.length() > MAX_LONGITUD_NOMBRE) {
            erroresLongitud.add("El nombre no puede superar los " + MAX_LONGITUD_NOMBRE + " caracteres.");
        }
        if (descripcion.length() > MAX_LONGITUD_DESCRIPCION) {
            erroresLongitud.add("La descripción no puede superar los " + MAX_LONGITUD_DESCRIPCION + " caracteres.");
        }

        if (!erroresLongitud.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", erroresLongitud));
        }
    }

    private void validarUnicidad(String codigo, String nombre) {
        boolean existeCodigo = competenciaRepository.existsByCodigoIgnoreCase(codigo);
        boolean existeNombre = competenciaRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull(nombre);

        if (existeCodigo && existeNombre) {
            throw new IllegalStateException(
                    "Ya existe una competencia con el código \"" + codigo
                            + "\" y una competencia activa con el nombre \"" + nombre + "\"."
            );
        }
        if (existeCodigo) {
            throw new IllegalStateException(
                    "Ya existe una competencia con el código \"" + codigo + "\"."
            );
        }
        if (existeNombre) {
            throw new IllegalStateException(
                    "Ya existe una competencia activa con el nombre \"" + nombre + "\"."
            );
        }
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private String normalizarLiteral(String valor) {
        return valor.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarFiltro(String criterio) {
        if (criterio == null || criterio.isBlank()) {
            return null;
        }
        return criterio.trim();
    }
}
