package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaFactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorDTO;
import ar.edu.utn.frsf4.api.dto.FactorResumenDTO;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.FactorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

/**
 * Servicio de negocio para la gestión de factores de evaluación (CU017 y consultas asociadas).
 */
@Service
public class FactorService {

    private static final int MAX_LONGITUD_CODIGO = 50;
    private static final int MAX_LONGITUD_NOMBRE = 100;
    private static final int MAX_LONGITUD_DESCRIPCION = 255;

    private final FactorRepository factorRepository;
    private final CompetenciaRepository competenciaRepository;

    public FactorService(
            FactorRepository factorRepository,
            CompetenciaRepository competenciaRepository) {
        this.factorRepository = factorRepository;
        this.competenciaRepository = competenciaRepository;
    }

    /**
     * Obtiene todos los factores activos en formato simplificado para filtros de preguntas.
     *
     * @return lista de factores activos
     */
    @Transactional(readOnly = true)
    public List<FactorDTO> obtenerFactoresActivos() {

        return factorRepository.findByFechaBajaIsNull()
                .stream()
                .map(factor -> new FactorDTO(
                        factor.getId(),
                        factor.getNombre(),
                        factor.getCompetencia().getId()
                ))
                .toList();
    }

    /**
     * Obtiene los factores activos ordenados alfabéticamente para combos de selección,
     * opcionalmente filtrados por competencia.
     *
     * @param idCompetencia identificador opcional de la competencia
     * @return lista ordenada de factores activos
     */
    @Transactional(readOnly = true)
    public List<FactorDTO> obtenerFactoresParaSelect(Long idCompetencia) {
        List<Factor> factores = idCompetencia == null
                ? factorRepository.findByFechaBajaIsNullOrderByNombreAsc()
                : factorRepository.findByCompetenciaIdAndFechaBajaIsNullOrderByNombreAsc(idCompetencia);

        return factores.stream()
                .map(factor -> new FactorDTO(
                        factor.getId(),
                        factor.getNombre(),
                        factor.getCompetencia().getId()
                ))
                .toList();
    }

    /**
     * Lista los factores activos con detalle completo ordenados por competencia y número de orden.
     *
     * @param idCompetencia identificador opcional para filtrar por competencia
     * @return lista de factores activos con datos de competencia y orden
     */
    @Transactional(readOnly = true)
    public List<FactorResumenDTO> listarFactores(Long idCompetencia) {
        return factorRepository.buscarActivosConCompetenciaOrdenados(idCompetencia)
                .stream()
                .map(FactorResumenDTO::from)
                .toList();
    }

    /**
     * CU017 - Dar de alta factor.
     * Valida campos obligatorios, longitudes, competencia activa, unicidad de código y nombre activo,
     * unicidad del número de orden dentro de la competencia, normaliza literales a mayúsculas y persiste el factor.
     *
     * @param datos datos ingresados para el nuevo factor
     * @return la entidad {@link Factor} persistida
     */
    @Transactional
    public Factor darDeAltaFactor(AltaFactorDTO datos) {
        if (datos == null) {
            throw new IllegalArgumentException(
                    "Debe completar los siguientes campos obligatorios: Código, Nombre, Descripción, Competencia, Nro de orden."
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

        validarValores(codigoNormalizado, nombreNormalizado, descripcionNormalizada, datos.getCompetenciaId(), datos.getNroOrden());

        Competencia competencia = competenciaRepository.findById(datos.getCompetenciaId())
                .orElseThrow(() -> new NoSuchElementException("No se encontró la competencia seleccionada."));

        if (!competencia.estaActiva()) {
            throw new IllegalStateException("No se puede asociar un factor a una competencia dada de baja.");
        }

        validarUnicidadCodigoYNombre(codigoNormalizado, nombreNormalizado);
        validarOrdenDisponible(competencia, datos.getNroOrden());

        Factor nuevoFactor = new Factor(
                codigoNormalizado,
                nombreNormalizado,
                descripcionNormalizada,
                datos.getNroOrden(),
                competencia
        );

        return factorRepository.save(nuevoFactor);
    }

    private List<String> obtenerOmisiones(AltaFactorDTO datos) {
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
        if (datos.getCompetenciaId() == null) {
            omisiones.add("Competencia");
        }
        if (datos.getNroOrden() == null) {
            omisiones.add("Nro de orden");
        }

        return omisiones;
    }

    private void validarValores(
            String codigo,
            String nombre,
            String descripcion,
            Long competenciaId,
            Integer nroOrden) {
        List<String> errores = new ArrayList<>();

        if (codigo.length() > MAX_LONGITUD_CODIGO) {
            errores.add("El código no puede superar los " + MAX_LONGITUD_CODIGO + " caracteres.");
        }
        if (nombre.length() > MAX_LONGITUD_NOMBRE) {
            errores.add("El nombre no puede superar los " + MAX_LONGITUD_NOMBRE + " caracteres.");
        }
        if (descripcion.length() > MAX_LONGITUD_DESCRIPCION) {
            errores.add("La descripción no puede superar los " + MAX_LONGITUD_DESCRIPCION + " caracteres.");
        }
        if (competenciaId <= 0) {
            errores.add("Debe seleccionar una competencia válida.");
        }
        if (nroOrden <= 0) {
            errores.add("El número de orden debe ser mayor a cero.");
        }

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errores));
        }
    }

    private void validarUnicidadCodigoYNombre(String codigo, String nombre) {
        boolean existeCodigo = factorRepository.existsByCodigoIgnoreCase(codigo);
        boolean existeNombre = factorRepository.existsByNombreIgnoreCaseAndFechaBajaIsNull(nombre);

        if (existeCodigo && existeNombre) {
            throw new IllegalStateException(
                    "Ya existe un factor con el código \"" + codigo
                            + "\" y un factor activo con el nombre \"" + nombre + "\"."
            );
        }
        if (existeCodigo) {
            throw new IllegalStateException(
                    "Ya existe un factor con el código \"" + codigo + "\"."
            );
        }
        if (existeNombre) {
            throw new IllegalStateException(
                    "Ya existe un factor activo con el nombre \"" + nombre + "\"."
            );
        }
    }

    private void validarOrdenDisponible(Competencia competencia, Integer nroOrden) {
        if (factorRepository.existsByCompetenciaIdAndNroOrdenAndFechaBajaIsNull(competencia.getId(), nroOrden)) {
            throw new IllegalStateException(
                    "El número de orden " + nroOrden
                            + " ya existe para la competencia \"" + competencia.getNombre() + "\"."
            );
        }
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private String normalizarLiteral(String valor) {
        return valor.trim().toUpperCase(Locale.ROOT);
    }
}
