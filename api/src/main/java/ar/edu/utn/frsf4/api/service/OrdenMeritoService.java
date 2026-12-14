package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.CandidatoOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.EvaluacionOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.OrdenMeritoDTO;
import ar.edu.utn.frsf4.api.dto.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Evaluacion;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.PuntajeCompetencia;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import ar.edu.utn.frsf4.api.repository.EvaluacionRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Lógica de negocio del CU028 - Emitir orden de mérito.
 */
@Service
public class OrdenMeritoService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Comparator<CandidatoOrdenMeritoDTO> ORDEN_MERITO =
            Comparator.comparing(
                            CandidatoOrdenMeritoDTO::getPuntaje,
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(
                            CandidatoOrdenMeritoDTO::getApellido,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                    .thenComparing(
                            CandidatoOrdenMeritoDTO::getNombre,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    private final PuestoRepository puestoRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final CuestionarioRepository cuestionarioRepository;

    public OrdenMeritoService(
            PuestoRepository puestoRepository,
            EvaluacionRepository evaluacionRepository,
            CuestionarioRepository cuestionarioRepository) {

        this.puestoRepository = puestoRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.cuestionarioRepository = cuestionarioRepository;
    }

    @Transactional(readOnly = true)
    public List<PuestoOrdenMeritoDTO> buscarPuestosParaOrdenMerito(
            Long idEmpresa,
            String nombrePuesto,
            String codigo) {

        if (idEmpresa != null && idEmpresa <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de la empresa es inválido."
            );
        }

        String nombreLimpio = normalizarCriterio(nombrePuesto);
        String codigoLimpio = normalizarCriterio(codigo);

        List<Puesto> puestos = puestoRepository.buscarParaOrdenMerito(
                idEmpresa,
                nombreLimpio,
                codigoLimpio
        );

        if (puestos.isEmpty()) {
            return List.of();
        }

        List<Long> idsPuestos = puestos.stream()
                .map(Puesto::getId)
                .toList();

        List<Cuestionario> cuestionarios =
                cuestionarioRepository.buscarPorPuestos(idsPuestos);

        Map<Long, Long> totalPorPuesto = new HashMap<>();
        Map<Long, Long> completadosPorPuesto = new HashMap<>();

        if (cuestionarios != null) {
            for (Cuestionario cuestionario : cuestionarios) {
                Long idPuesto = cuestionario.getEvaluacion().getPuesto().getId();
                totalPorPuesto.merge(idPuesto, 1L, Long::sum);
                if (cuestionario.getEstado() == EstadoCuestionario.COMPLETADO) {
                    completadosPorPuesto.merge(idPuesto, 1L, Long::sum);
                }
            }
        }

        return puestos.stream()
                .map(puesto -> new PuestoOrdenMeritoDTO(
                        puesto.getId(),
                        puesto.getCodigo(),
                        puesto.getNombre(),
                        puesto.getEmpresa() != null
                                ? puesto.getEmpresa().getNombre()
                                : "",
                        totalPorPuesto.getOrDefault(puesto.getId(), 0L),
                        completadosPorPuesto.getOrDefault(puesto.getId(), 0L)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluacionOrdenMeritoDTO> obtenerEvaluacionesPorPuesto(Long idPuesto) {

        if (idPuesto == null || idPuesto <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un puesto válido."
            );
        }

        if (puestoRepository.findById(idPuesto).isEmpty()) {
            throw new NoSuchElementException(
                    "No existe un puesto con el id indicado."
            );
        }

        List<Evaluacion> evaluaciones =
                evaluacionRepository.findByPuestoIdOrderByFechaCreacionDesc(idPuesto);

        if (evaluaciones.isEmpty()) {
            return List.of();
        }

        List<Cuestionario> cuestionarios =
                cuestionarioRepository.buscarPorPuestoConDetalle(idPuesto);

        Map<Long, Long> totalPorEvaluacion = new HashMap<>();
        Map<Long, Long> completadosPorEvaluacion = new HashMap<>();

        if (cuestionarios != null) {
            for (Cuestionario cuestionario : cuestionarios) {
                Long idEval = cuestionario.getEvaluacion().getId();
                totalPorEvaluacion.merge(idEval, 1L, Long::sum);
                if (cuestionario.getEstado() == EstadoCuestionario.COMPLETADO) {
                    completadosPorEvaluacion.merge(idEval, 1L, Long::sum);
                }
            }
        }

        return evaluaciones.stream()
                .map(ev -> {
                    long total = totalPorEvaluacion.getOrDefault(ev.getId(), 0L);
                    long completados = completadosPorEvaluacion.getOrDefault(ev.getId(), 0L);
                    String fecha = ev.getFechaCreacion() != null
                            ? ev.getFechaCreacion().format(FORMATO_FECHA)
                            : "";
                    String descripcion = String.format(
                            "%s — %s (%d/%d completados)",
                            ev.getCodigo(),
                            fecha,
                            completados,
                            total
                    );
                    return new EvaluacionOrdenMeritoDTO(
                            ev.getId(),
                            ev.getCodigo(),
                            ev.getFechaCreacion(),
                            ev.getFechaCierre(),
                            total,
                            completados,
                            descripcion
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public OrdenMeritoDTO generarOrdenMerito(
            Long idPuesto,
            Long idEvaluacion,
            String consultor) {

        if (idPuesto == null || idPuesto <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un puesto válido."
            );
        }

        if (idEvaluacion != null && idEvaluacion <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de la evaluación es inválido."
            );
        }

        Puesto puesto = puestoRepository.buscarPorIdConCompetencias(idPuesto)
                .orElseThrow(() -> new NoSuchElementException(
                        "No existe un puesto con el id indicado."
                ));

        List<Cuestionario> cuestionarios;
        String codigoEvaluacion = null;

        if (idEvaluacion != null) {
            Evaluacion evaluacion = evaluacionRepository.findById(idEvaluacion)
                    .orElseThrow(() -> new NoSuchElementException(
                            "No existe una evaluación con el id indicado."
                    ));

            if (!evaluacion.getPuesto().getId().equals(idPuesto)) {
                throw new IllegalArgumentException(
                        "La evaluación seleccionada no pertenece al puesto indicado."
                );
            }

            codigoEvaluacion = evaluacion.getCodigo();
            cuestionarios = cuestionarioRepository.buscarPorEvaluacionConDetalle(idEvaluacion);
        } else {
            cuestionarios = cuestionarioRepository.buscarPorPuestoConDetalle(idPuesto);
        }

        boolean hayCompletados = cuestionarios.stream()
                .anyMatch(c -> c.getEstado() == EstadoCuestionario.COMPLETADO);

        // Flujo 6.A del CU028: sin cuestionarios completados no se puede emitir el orden de mérito.
        if (cuestionarios.isEmpty() || !hayCompletados) {
            throw new IllegalStateException(
                    "El puesto no posee evaluaciones con cuestionarios completados para emitir el orden de mérito."
            );
        }

        List<CandidatoOrdenMeritoDTO> aprobados = new ArrayList<>();
        List<CandidatoOrdenMeritoDTO> noAprobados = new ArrayList<>();

        for (Cuestionario cuestionario : cuestionarios) {
            CandidatoOrdenMeritoDTO candidatoDTO = CandidatoOrdenMeritoDTO.from(cuestionario);
            if (esCandidatoAprobado(cuestionario, puesto)) {
                aprobados.add(candidatoDTO);
            } else {
                noAprobados.add(candidatoDTO);
            }
        }

        aprobados.sort(ORDEN_MERITO);
        noAprobados.sort(ORDEN_MERITO);

        // TODO CU001: obtener el nombre del consultor desde el usuario autenticado.
        String emitidoPor = (consultor != null && !consultor.isBlank())
                ? consultor.trim()
                : "Consultor";

        return OrdenMeritoDTO.from(
                puesto,
                codigoEvaluacion,
                emitidoPor,
                LocalDateTime.now(),
                aprobados,
                noAprobados
        );
    }

    private boolean esCandidatoAprobado(Cuestionario cuestionario, Puesto puesto) {
        if (cuestionario.getEstado() != EstadoCuestionario.COMPLETADO) {
            return false;
        }

        List<CaracteristicaPuesto> requeridas = puesto.getCaracteristicas();
        if (requeridas == null || requeridas.isEmpty()) {
            return true;
        }

        List<PuntajeCompetencia> puntajesCompetencia = cuestionario.getPuntajesCompetencia();
        if (puntajesCompetencia != null && !puntajesCompetencia.isEmpty()) {
            Map<Long, Double> puntajePorCompetencia = new HashMap<>();
            for (PuntajeCompetencia pc : puntajesCompetencia) {
                puntajePorCompetencia.put(pc.getCompetencia().getId(), pc.getPuntaje());
            }

            for (CaracteristicaPuesto req : requeridas) {
                Double puntajeObtenido = puntajePorCompetencia.get(req.getCompetencia().getId());
                if (puntajeObtenido == null || puntajeObtenido < req.getPonderacion()) {
                    return false;
                }
            }
            return true;
        }

        // Respaldo para cuestionarios completados que solo almacenan puntajeTotal (p. ej. datos iniciales).
        if (cuestionario.getPuntajeTotal() == null) {
            return false;
        }

        double promedioRequerido = requeridas.stream()
                .mapToInt(CaracteristicaPuesto::getPonderacion)
                .average()
                .orElse(0.0);

        return cuestionario.getPuntajeTotal() >= promedioRequerido;
    }

    private String normalizarCriterio(String criterio) {
        if (criterio == null || criterio.isBlank()) {
            return null;
        }
        return criterio.trim();
    }
}
