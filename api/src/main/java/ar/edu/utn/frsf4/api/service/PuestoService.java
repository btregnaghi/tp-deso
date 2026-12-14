package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AltaPuestoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaPonderadaDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaPuestoDTO;
import ar.edu.utn.frsf4.api.dto.DetallePuestoDTO;
import ar.edu.utn.frsf4.api.dto.EmpresaDTO;
import ar.edu.utn.frsf4.api.dto.PuestoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoResumenDTO;
import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.builder.PuestoBuilder;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.EmpresaRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Servicio de negocio para la gestión y consulta de puestos o funciones laborales (CU009 y consultas de CU025).
 */
@Service
public class PuestoService {

    private static final int MAX_LONGITUD_CODIGO = 50;
    private static final int MAX_LONGITUD_NOMBRE = 100;
    private static final int MAX_LONGITUD_DESCRIPCION = 255;

    private final PuestoRepository puestoRepository;
    private final EmpresaRepository empresaRepository;
    private final CompetenciaRepository competenciaRepository;

    public PuestoService(
            PuestoRepository puestoRepository,
            EmpresaRepository empresaRepository,
            CompetenciaRepository competenciaRepository) {
        this.puestoRepository = puestoRepository;
        this.empresaRepository = empresaRepository;
        this.competenciaRepository = competenciaRepository;
    }

    // ==========================================
    // CONSULTAS PARA EVALUACIONES Y COMBOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PuestoDTO> obtenerPuestosDisponibles() {
        return puestoRepository.buscarPuestosDisponibles()
                .stream()
                .map(this::convertirAPuestoDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public DetallePuestoDTO obtenerDetallePuesto(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Debe seleccionar una función laboral.");
        }

        String codigoLimpio = codigo.trim();
        Puesto puesto = puestoRepository.buscarPorCodigoConCompetencias(codigoLimpio)
                .orElseThrow(() -> new NoSuchElementException("No existe un puesto con el código indicado."));

        return convertirADetallePuestoDTO(puesto);
    }

    @Transactional(readOnly = true)
    public DetallePuestoDTO buscarPuesto(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Debe seleccionar una función laboral.");
        }

        Puesto puesto = puestoRepository.buscarPorIdConCompetencias(id)
                .orElseThrow(() -> new NoSuchElementException("No existe un puesto con el id indicado."));

        return convertirADetallePuestoDTO(puesto);
    }

    @Transactional(readOnly = true)
    public List<EmpresaDTO> obtenerEmpresasParaSelect() {
        return empresaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(empresa -> new EmpresaDTO(empresa.getId(), empresa.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PuestoResumenDTO> listarPuestos() {
        return puestoRepository.buscarTodosConEmpresaYCompetencias()
                .stream()
                .map(PuestoResumenDTO::from)
                .toList();
    }

    // ==========================================
    // CU009 - DAR DE ALTA PUESTO O FUNCIÓN
    // ==========================================

    /**
     * Valida las reglas de negocio de CU009, construye el agregado mediante {@link PuestoBuilder}
     * y persiste el nuevo puesto junto con sus características asociadas.
     *
     * @param datos datos ingresados para el puesto
     * @return el puesto persistido
     */
    @Transactional
    public Puesto darDeAltaPuesto(AltaPuestoDTO datos) {
        if (datos == null) {
            throw new IllegalArgumentException(
                    "Debe completar los siguientes campos obligatorios: Código, Nombre del Puesto, Descripción, Empresa, Características del Puesto."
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

        validarValoresYCaracteristicas(
                codigoNormalizado,
                nombreNormalizado,
                descripcionNormalizada,
                datos.getIdEmpresa(),
                datos.getCaracteristicas()
        );

        validarUnicidadCodigoYNombre(codigoNormalizado, nombreNormalizado);

        Empresa empresa = empresaRepository.findById(datos.getIdEmpresa())
                .orElseThrow(() -> new NoSuchElementException("No se encontró la empresa seleccionada."));

        Map<Long, Competencia> competenciasPorId = resolverCompetenciasActivas(datos.getCaracteristicas());

        PuestoBuilder builder = Puesto.builder()
                .codigo(codigoNormalizado)
                .nombre(nombreNormalizado)
                .descripcion(descripcionNormalizada)
                .empresa(empresa);

        for (CompetenciaPuestoDTO item : datos.getCaracteristicas()) {
            builder.agregarCaracteristica(
                    competenciasPorId.get(item.getIdCompetencia()),
                    item.getPonderacionRequerida()
            );
        }

        return puestoRepository.save(builder.build());
    }

    private List<String> obtenerOmisiones(AltaPuestoDTO datos) {
        List<String> omisiones = new ArrayList<>();

        if (esBlanco(datos.getCodigo())) {
            omisiones.add("Código");
        }
        if (esBlanco(datos.getNombre())) {
            omisiones.add("Nombre del Puesto");
        }
        if (esBlanco(datos.getDescripcion())) {
            omisiones.add("Descripción");
        }
        if (datos.getIdEmpresa() == null) {
            omisiones.add("Empresa");
        }

        List<CompetenciaPuestoDTO> caracteristicas = datos.getCaracteristicas();
        if (caracteristicas == null || caracteristicas.isEmpty()) {
            omisiones.add("Características del Puesto");
        } else {
            boolean faltaCompetencia = caracteristicas.stream()
                    .anyMatch(item -> item == null || item.getIdCompetencia() == null);
            boolean faltaPonderacion = caracteristicas.stream()
                    .anyMatch(item -> item == null || item.getPonderacionRequerida() == null);

            if (faltaCompetencia) {
                omisiones.add("Competencia en características del puesto");
            }
            if (faltaPonderacion) {
                omisiones.add("Ponderación requerida");
            }
        }

        return omisiones;
    }

    private void validarValoresYCaracteristicas(
            String codigo,
            String nombre,
            String descripcion,
            Long idEmpresa,
            List<CompetenciaPuestoDTO> caracteristicas) {

        List<String> errores = new ArrayList<>();

        if (codigo.length() > MAX_LONGITUD_CODIGO) {
            errores.add("El código no puede superar los " + MAX_LONGITUD_CODIGO + " caracteres.");
        }
        if (nombre.length() > MAX_LONGITUD_NOMBRE) {
            errores.add("El nombre del puesto no puede superar los " + MAX_LONGITUD_NOMBRE + " caracteres.");
        }
        if (descripcion.length() > MAX_LONGITUD_DESCRIPCION) {
            errores.add("La descripción no puede superar los " + MAX_LONGITUD_DESCRIPCION + " caracteres.");
        }
        if (idEmpresa <= 0) {
            errores.add("Debe seleccionar una empresa válida.");
        }

        Set<Long> competenciasVistas = new HashSet<>();
        boolean tieneCompetenciaInvalida = false;
        boolean tieneCompetenciaRepetida = false;
        boolean tienePonderacionFueraRango = false;

        for (CompetenciaPuestoDTO item : caracteristicas) {
            if (item.getIdCompetencia() <= 0) {
                tieneCompetenciaInvalida = true;
            } else if (!competenciasVistas.add(item.getIdCompetencia())) {
                tieneCompetenciaRepetida = true;
            }

            int ponderacion = item.getPonderacionRequerida();
            if (ponderacion < PuestoBuilder.PONDERACION_MINIMA
                    || ponderacion > PuestoBuilder.PONDERACION_MAXIMA) {
                tienePonderacionFueraRango = true;
            }
        }

        if (tieneCompetenciaInvalida) {
            errores.add("Cada característica debe indicar una competencia válida.");
        }
        if (tieneCompetenciaRepetida) {
            errores.add("Cada competencia puede existir una sola vez para cada puesto.");
        }
        if (tienePonderacionFueraRango) {
            errores.add("Las ponderaciones deben estar entre 0 y 10.");
        }

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errores));
        }
    }

    private void validarUnicidadCodigoYNombre(String codigo, String nombre) {
        boolean existeCodigo = puestoRepository.existsByCodigoIgnoreCase(codigo);
        boolean existeNombre = puestoRepository.existsByNombreIgnoreCase(nombre);

        if (existeCodigo && existeNombre) {
            throw new IllegalStateException(
                    "Ya existe un puesto con el código \"" + codigo + "\" y el nombre \"" + nombre + "\"."
            );
        }
        if (existeCodigo) {
            throw new IllegalStateException(
                    "Ya existe un puesto con el código \"" + codigo + "\"."
            );
        }
        if (existeNombre) {
            throw new IllegalStateException(
                    "Ya existe un puesto con el nombre \"" + nombre + "\"."
            );
        }
    }

    private Map<Long, Competencia> resolverCompetenciasActivas(
            List<CompetenciaPuestoDTO> caracteristicas) {

        List<Long> idsSolicitados = caracteristicas.stream()
                .map(CompetenciaPuestoDTO::getIdCompetencia)
                .toList();

        Map<Long, Competencia> competenciasPorId = competenciaRepository.findAllById(idsSolicitados)
                .stream()
                .collect(Collectors.toMap(Competencia::getId, Function.identity()));

        for (Long idCompetencia : idsSolicitados) {
            Competencia competencia = competenciasPorId.get(idCompetencia);
            if (competencia == null) {
                throw new NoSuchElementException(
                        "No se encontró la competencia con identificador " + idCompetencia + "."
                );
            }
            if (!competencia.estaActiva()) {
                throw new IllegalStateException(
                        "No se puede asociar la competencia dada de baja \"" + competencia.getNombre() + "\"."
                );
            }
        }

        return competenciasPorId;
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private String normalizarLiteral(String valor) {
        return valor.trim().toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // CONVERSIÓN A DTOs EXISTENTES
    // ==========================================

    private PuestoDTO convertirAPuestoDTO(Puesto puesto) {
        return new PuestoDTO(
                puesto.getId(),
                puesto.getCodigo(),
                puesto.getNombre(),
                puesto.getEmpresa().getNombre()
        );
    }

    private DetallePuestoDTO convertirADetallePuestoDTO(Puesto puesto) {
        List<CompetenciaPonderadaDTO> competencias = puesto.getCaracteristicas()
                .stream()
                .map(this::convertirACompetenciaPonderadaDTO)
                .sorted(Comparator.comparing(CompetenciaPonderadaDTO::getNombre))
                .toList();

        return new DetallePuestoDTO(
                puesto.getCodigo(),
                puesto.getNombre(),
                puesto.getEmpresa().getNombre(),
                competencias
        );
    }

    private CompetenciaPonderadaDTO convertirACompetenciaPonderadaDTO(CaracteristicaPuesto caracteristica) {
        Competencia competencia = caracteristica.getCompetencia();
        return new CompetenciaPonderadaDTO(
                competencia.getId(),
                competencia.getCodigo(),
                competencia.getNombre(),
                caracteristica.getPonderacion()
        );
    }
}
