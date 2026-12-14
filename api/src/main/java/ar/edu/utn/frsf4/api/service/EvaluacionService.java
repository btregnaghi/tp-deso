package ar.edu.utn.frsf4.api.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Collections;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf4.api.dto.ClaveEvaluacionCandidatoDTO;
import ar.edu.utn.frsf4.api.dto.CompetenciaDTO;
import ar.edu.utn.frsf4.api.model.Bloque;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.Evaluacion;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.ItemOpcion;
import ar.edu.utn.frsf4.api.model.ItemPregunta;
import ar.edu.utn.frsf4.api.model.Opcion;
import ar.edu.utn.frsf4.api.model.Pregunta;
import ar.edu.utn.frsf4.api.model.Puesto;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import ar.edu.utn.frsf4.api.repository.CompetenciaRepository;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import ar.edu.utn.frsf4.api.repository.EvaluacionRepository;
import ar.edu.utn.frsf4.api.repository.FactorRepository;
import ar.edu.utn.frsf4.api.repository.PreguntaRepository;
import ar.edu.utn.frsf4.api.repository.PuestoRepository;

/**
 * Lógica de negocio del CU025 - Evaluar candidatos.
 */
@Service
public class EvaluacionService {

    private final PuestoRepository puestoRepository;

    private final CompetenciaRepository competenciaRepository;

    private final CandidatoRepository candidatoRepository;

    private final EvaluacionRepository evaluacionRepository;

    private final CuestionarioRepository cuestionarioRepository;

    private final FactorRepository factorRepository;

    private final PreguntaRepository preguntaRepository;

    // Parámetros del sistema, definidos en application.properties (CU026)
    private final Integer duracionEnMinutos;

    private final Integer cantPreguntasPorBloque;

    // Sin 0/O ni 1/l/I por si se confunde
    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private static final int LONGITUD_CLAVE = 8;

    // Regla del negocio: se sortean 2 preguntas por cada factor a evaluar
    private static final int PREGUNTAS_POR_FACTOR = 2;

    // SecureRandom para que las claves no sean predecibles
    private static final SecureRandom RANDOM = new SecureRandom();

    public EvaluacionService(PuestoRepository puestoRepository,
            CompetenciaRepository competenciaRepository,
            CandidatoRepository candidatoRepository,
            EvaluacionRepository evaluacionRepository,
            CuestionarioRepository cuestionarioRepository,
            @Value("${evaluacion.duracion-en-minutos}") Integer duracionEnMinutos,
            @Value("${evaluacion.cant-preguntas-por-bloque}") Integer cantPreguntasPorBloque,
            FactorRepository factorRepository,
            PreguntaRepository preguntaRepository) {
        this.puestoRepository = puestoRepository;
        this.competenciaRepository = competenciaRepository;
        this.candidatoRepository = candidatoRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.duracionEnMinutos = duracionEnMinutos;
        this.cantPreguntasPorBloque = cantPreguntasPorBloque;
        this.cuestionarioRepository = cuestionarioRepository;
        this.preguntaRepository = preguntaRepository;
        this.factorRepository = factorRepository;
    }

    /**
     * CU025 paso 9: competencias del puesto que no se pueden evaluar.
     * Una lista vacía significa que todas son evaluables.
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> validarCompetenciasEvaluables(Long idPuesto) {

        if (idPuesto == null || idPuesto <= 0) {
            throw new IllegalArgumentException("Debe seleccionar una función laboral");
        }

        Puesto puesto = puestoRepository.buscarPorIdConCompetencias(idPuesto)
                .orElseThrow(() -> new NoSuchElementException("No existe un puesto con ese Id"));

        return obtenerCompetenciasNoEvaluables(puesto);

    }

    /**
     * Clave de acceso aleatoria de 8 caracteres (requerimiento del CU025).
     */
    private String generarClaveAcceso() {
        StringBuilder clave = new StringBuilder(LONGITUD_CLAVE);

        for (int i = 0; i < LONGITUD_CLAVE; i++) {
            int posicion = RANDOM.nextInt(CARACTERES.length());
            clave.append(CARACTERES.charAt(posicion));
        }

        return clave.toString();
    }

    /**
     * CU025 pasos 12 y 13: crea la evaluación con un cuestionario ACTIVO
     * por candidato y devuelve las claves de acceso.
     */
    @Transactional
    public List<ClaveEvaluacionCandidatoDTO> crearEvaluacion(Long idPuesto, List<Long> idsCandidatos) {

        if (idPuesto == null || idPuesto <= 0) {
            throw new IllegalArgumentException("Debe seleccionar una función laboral");
        }

        if (idsCandidatos == null || idsCandidatos.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar uno o más candidatos");
        }

        Puesto puesto = puestoRepository.buscarPorIdConCompetencias(idPuesto)
                .orElseThrow(() -> new NoSuchElementException("No existe un puesto con ese Id"));

        if (puesto.getCaracteristicas() == null || puesto.getCaracteristicas().isEmpty()) {
            throw new IllegalStateException("La función laboral seleccionada no posee competencias asociadas.");
        }

        List<CompetenciaDTO> noEvaluables = obtenerCompetenciasNoEvaluables(puesto);
        if (!noEvaluables.isEmpty()) {
            String nombres = noEvaluables.stream()
                    .map(CompetenciaDTO::getNombre)
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException(
                    "Las siguientes competencias no cumplen las condiciones para ser evaluadas: " + nombres
            );
        }

        // Sin repetidos, para que la comparación de tamaños sea correcta
        List<Long> idsUnicos = idsCandidatos.stream().distinct().toList();
        List<Candidato> candidatos = candidatoRepository.findAllById(idsUnicos);

        if (candidatos.size() != idsUnicos.size()) {
            throw new IllegalArgumentException("Uno o más candidatos seleccionados no existen");
        }

        // Se repite la validación del paso 6 por si llaman al endpoint sin pasar por el front
        List<Candidato> bloqueados = cuestionarioRepository
            .buscarCandidatosConCuestionariosVigentes(
                idsUnicos, List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO)
            );

        if (!bloqueados.isEmpty()) {
            String apellidos = bloqueados.stream()
                    .map(Candidato::getApellido)
                    .collect(Collectors.joining(", "));

            throw new IllegalStateException("Los siguientes candidatos poseen cuestionarios activos o en proceso: " + apellidos);
        }

        // Ej: EV-DEV01-20261125-1830
        String codigo = "EV-" + puesto.getCodigo() + "-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));

        Evaluacion evaluacion = new Evaluacion(codigo, puesto, this.duracionEnMinutos, this.cantPreguntasPorBloque);

        // Se sortea una sola vez: todos los cuestionarios de la evaluacion usan las mismas preguntas
        List<Pregunta> preguntasModelo = seleccionarPreguntasParaPuesto(puesto);

        for (Candidato candidato : candidatos) {
            Cuestionario cuestionario = new Cuestionario(candidato, generarClaveAcceso(), 
                                        EstadoCuestionario.ACTIVO);
            armarBloquesCuestionario(cuestionario, preguntasModelo, this.cantPreguntasPorBloque);
            evaluacion.agregarCuestionario(cuestionario);
        }

        // El cascade guarda también los cuestionarios
        evaluacionRepository.save(evaluacion);

        return evaluacion.getCuestionarios().stream()
            .map(cuestionario -> {
                Candidato candidato = cuestionario.getCandidato();
                return new ClaveEvaluacionCandidatoDTO(
                        candidato.getId(),
                        candidato.getNroCandidato(),
                        candidato.getNombre(),
                        candidato.getApellido(),
                        candidato.getTipoDoc(),
                        candidato.getNroDoc(),
                        cuestionario.getClaveIngreso()
                );
            })
            .toList();

    }

    private List<CompetenciaDTO> obtenerCompetenciasNoEvaluables(Puesto puesto) {
        Set<Long> idsValidos = new HashSet<>(competenciaRepository.buscarIdsCompetenciasValidas());

        return puesto.getCaracteristicas().stream()
                .map(CaracteristicaPuesto::getCompetencia)
                .filter(competencia -> !idsValidos.contains(competencia.getId()))
                .map(competencia -> new CompetenciaDTO(competencia.getId(), competencia.getNombre()))
                .toList();
    }

    private List<Pregunta> seleccionarPreguntasParaPuesto(Puesto puesto){
        List<Pregunta> listaPreguntas = new ArrayList<>();

        for (CaracteristicaPuesto caracteristica : puesto.getCaracteristicas()) {
            Competencia competencia = caracteristica.getCompetencia();
            boolean competenciaConFactorValido = false;

            for (Factor factor : factorRepository.findByCompetenciaIdAndFechaBajaIsNull(competencia.getId())) {
                List<Pregunta> preguntas = new ArrayList<>(preguntaRepository.buscarActivasPorFactor(factor.getId()));

                if (preguntas.size() < PREGUNTAS_POR_FACTOR) {
                    continue;
                }

                competenciaConFactorValido = true;
                Collections.shuffle(preguntas);
                listaPreguntas.addAll(preguntas.subList(0, PREGUNTAS_POR_FACTOR));
            }

            if (!competenciaConFactorValido) {
                throw new IllegalStateException("La competencia " + competencia.getNombre()
                        + " no posee factores activos con al menos " + PREGUNTAS_POR_FACTOR + " preguntas activas");
            }
        }

        return listaPreguntas;
    }

    // Mismas preguntas para todos, pero cada cuestionario las recibe en otro orden
    private void armarBloquesCuestionario(Cuestionario cuestionario, List<Pregunta> preguntas, int porBloque) {
        List<Pregunta> mezcladas = new ArrayList<>(preguntas);
        Collections.shuffle(mezcladas);

        Bloque bloque = null;
        for (int i = 0; i < mezcladas.size(); i++) {
            
            //Cada 5 preguntas, armo un nuevo bloque y lo agrego al cuestionario
            if (i % porBloque == 0) {
                bloque = new Bloque(i / porBloque + 1);
                cuestionario.agregarBloque(bloque);
            }

            Pregunta pregunta = mezcladas.get(i);
            ItemPregunta item = new ItemPregunta(pregunta, i % porBloque + 1);
           
            for (Opcion opcion : pregunta.getOpciones()) {
                item.agregarItemOpcion(new ItemOpcion(opcion));
            }
            
            bloque.agregarItemPregunta(item);
        }
    }
}
