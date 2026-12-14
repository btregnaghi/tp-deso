package ar.edu.utn.frsf4.api.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frsf4.api.dto.CandidatoDTO;
import ar.edu.utn.frsf4.api.dto.CuestionarioDTO;
import ar.edu.utn.frsf4.api.dto.ValidarCandidatosResponseDTO;
import ar.edu.utn.frsf4.api.event.CuestionarioCompletadoEvent;
import ar.edu.utn.frsf4.api.model.Bloque;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.ItemOpcion;
import ar.edu.utn.frsf4.api.model.ItemPregunta;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoPregunta;
import ar.edu.utn.frsf4.api.repository.CandidatoRepository;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;

@Service
public class CuestionarioService {

    private final CuestionarioRepository cuestionarioRepository;
    private final CandidatoRepository candidatoRepository;
    private final ApplicationEventPublisher eventPublisher;

    //Parametro del sistema
    private final Integer maxAccesos;

    public CuestionarioService(
            CuestionarioRepository cuestionarioRepository,
            CandidatoRepository candidatoRepository,
            ApplicationEventPublisher applicationEventPublisher,
            @Value("${evaluacion.max-accesos}") Integer maxAccesos) {

        this.cuestionarioRepository = cuestionarioRepository;
        this.candidatoRepository = candidatoRepository;
        this.eventPublisher = applicationEventPublisher;
        this.maxAccesos = maxAccesos;
    }

    @Transactional(readOnly = true)
    public ValidarCandidatosResponseDTO validarCandidatos(
            List<Long> idsCandidatos) {

        if (idsCandidatos == null || idsCandidatos.isEmpty()) {

            throw new IllegalArgumentException(
                "Debe seleccionar al menos un candidato para evaluar."
            );
        }

        if (idsCandidatos.stream()
                .anyMatch(id -> id == null || id <= 0)) {

            throw new IllegalArgumentException(
                "Se recibieron identificadores de candidatos inválidos."
            );
        }

        List<Long> idsUnicos = idsCandidatos.stream()
                .distinct()
                .toList();

        List<Candidato> candidatos =
                candidatoRepository.findAllById(idsUnicos);

        if (candidatos.size() != idsUnicos.size()) {

            throw new IllegalArgumentException(
                "Uno o más candidatos seleccionados no existen."
            );
        }

        if (candidatos.stream()
                .anyMatch(candidato -> !candidato.estaActivo())) {

            throw new IllegalArgumentException(
                "Uno o más candidatos seleccionados no están habilitados."
            );
        }

        List<EstadoCuestionario> estadosVigentes = List.of(
                EstadoCuestionario.ACTIVO,
                EstadoCuestionario.EN_PROCESO
        );

        List<Candidato> candidatosBloqueados =
                cuestionarioRepository
                    .buscarCandidatosConCuestionariosVigentes(
                        idsUnicos,
                        estadosVigentes
                    );

        List<CandidatoDTO> candidatosBloqueadosDTO =
                candidatosBloqueados.stream()
                    .map(this::convertirADTO)
                    .toList();

        boolean puedeAvanzar =
                candidatosBloqueadosDTO.isEmpty();

        return new ValidarCandidatosResponseDTO(
                puedeAvanzar,
                candidatosBloqueadosDTO
        );
    }

    private CandidatoDTO convertirADTO(Candidato candidato) {

        return new CandidatoDTO(
                candidato.getId(),
                candidato.getNroCandidato(),
                candidato.getApellido(),
                candidato.getNombre(),
                candidato.getTipoDoc(),
                candidato.getNroDoc()
        );
    }

    private void validarDisponibilidadYCerrarSiVencio(Cuestionario cuestionario, LocalDateTime ahora, boolean validarMaxAccesos){

        // Precondicion: ya esta COMPLETADO, INCOMPLETO o SIN_CONTESTAR. Va primero porque
        // finalizar() falla con un cuestionario cerrado, y no hay nada que cerrar.
        if(!cuestionario.estaVigente()){
            throw new IllegalStateException("El cuestionario ya fue finalizado.");
        }

        EstadoCuestionario estadoCierre = (cuestionario.getFechaHoraInicio() == null)
        ? EstadoCuestionario.SIN_CONTESTAR : EstadoCuestionario.INCOMPLETO;

        // Flujo 1.A: empezo y ya paso la duracion de la evaluacion. Se cierra y se avisa.
        if(cuestionario.superoTiempoMaximo(ahora)){
            cuestionario.finalizar(estadoCierre, ahora);
            cuestionarioRepository.save(cuestionario);
            throw new IllegalStateException("Se agotó el tiempo para completar el cuestionario.");
        }

        // Flujo 1.B: paso la fecha de cierre de la evaluacion. Se cierra y se avisa.
        if(cuestionario.estaVencido(ahora)){
            cuestionario.finalizar(estadoCierre, ahora);
            cuestionarioRepository.save(cuestionario);
            throw new IllegalStateException("La evaluación ya cerró y el cuestionario no está disponible.");
        }

        // Solo al iniciar o reanudar (validarMaxAccesos = true): el +1 cuenta este ingreso,
        // que todavia no se registro. Si se pasa del maximo, se cierra y se avisa.
        if(validarMaxAccesos && cuestionario.getCantidadAccesos() + 1 > maxAccesos){
            cuestionario.finalizar(estadoCierre, ahora);
            cuestionarioRepository.save(cuestionario);
            throw new IllegalStateException("Superó la cantidad máxima de ingresos permitidos.");
        }
    }

    @Transactional(noRollbackFor = IllegalStateException.class)
    public CuestionarioDTO.Inicio iniciarCuestionario(Long idCuestionario){
        Cuestionario cuestionario = cuestionarioRepository.findById(idCuestionario)
                                .orElseThrow(() -> new NoSuchElementException("No existe un cuestionario con ese ID"));

        LocalDateTime ahora = LocalDateTime.now();
        validarDisponibilidadYCerrarSiVencio(cuestionario, ahora, true);

        if(cuestionario.getEstado() == EstadoCuestionario.ACTIVO){
            cuestionario.iniciar(ahora);
        }

        cuestionario.registrarIngreso(ahora);
        cuestionarioRepository.save(cuestionario);

        return new CuestionarioDTO.Inicio(
            idCuestionario, 
            cuestionario.getBloques().size(),
            calcularBloqueActual(cuestionario), 
            cuestionario.getEvaluacion().getDuracionEnMinutos(),
            cuestionario.getEstado(), 
            cuestionario.getFechaHoraInicio());
    }

    private Integer calcularBloqueActual(Cuestionario cuestionario){
        return cuestionario.obtenerBloqueSinResponder().orElse(cuestionario.getBloques().size());
    }

    @Transactional(noRollbackFor = IllegalStateException.class)
    public CuestionarioDTO.Bloque obtenerBloque(Long idCuestionario, Integer numeroBloque){
        Cuestionario cuestionario = cuestionarioRepository.findById(idCuestionario)
                             .orElseThrow(() -> new NoSuchElementException("No existe un cuestionario con ese ID"));

        LocalDateTime ahora = LocalDateTime.now();
        //Pedir un bloque no cuenta como acceso, por eso esta en false
        validarDisponibilidadYCerrarSiVencio(cuestionario, ahora, false); 

        // Sin iniciar no corre el reloj asi que no se pueden ver las preguntas
        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO) {
            throw new IllegalStateException("Primero hay que iniciar el cuestionario.");
        }

        Bloque bloque = buscarBloque(cuestionario, numeroBloque);

        return new CuestionarioDTO.Bloque(
            bloque.getId(), 
            bloque.getItemsPregunta().stream().map(this::convertirADTO).toList());
    }

    private CuestionarioDTO.ItemOpcion convertirADTO(ItemOpcion itemOpcion){
        return new CuestionarioDTO.ItemOpcion(
            itemOpcion.getId(), 
            itemOpcion.getOpcion().getOrdenVisualizacion(),
            itemOpcion.getOpcion().getTexto(),
            itemOpcion.getRespondido());
    }

    private CuestionarioDTO.ItemPregunta convertirADTO(ItemPregunta itemPregunta){
        return new CuestionarioDTO.ItemPregunta(
            itemPregunta.getId(),
            itemPregunta.getOrdenVisualizacion(),
            itemPregunta.getPregunta().getTexto(),
            itemPregunta.getPregunta().getTipo() == TipoPregunta.OPCION_MULTIPLE,
            itemPregunta.getItemsOpcion().stream()
                    .sorted(Comparator.comparing(itemOpcion -> itemOpcion.getOpcion().getOrdenVisualizacion()))
                    .map(this::convertirADTO).toList()
        );
    }

    private Bloque buscarBloque(Cuestionario cuestionario, Integer numeroBloque){
        return cuestionario.getBloques().stream()
                    .filter(b -> b.getNroBloque().equals(numeroBloque))
                    .findFirst()
                    .orElseThrow(() -> new NoSuchElementException("No existe el bloque " + numeroBloque + " en el cuestionario"));
    }

    @Transactional(noRollbackFor = IllegalStateException.class) 
    //en el map, el long es el id del ItemPreguna, y la lista son los ids de los ItemOpcion
    public void guardarRespuestasBloque(Long idCuestionario, Integer numeroBloque, Map<Long, List<Long>> respuestas){
        Cuestionario cuestionario = cuestionarioRepository.findById(idCuestionario)
                        .orElseThrow(() -> new NoSuchElementException("No existe un cuestionario con ese ID"));

        LocalDateTime ahora = LocalDateTime.now(); //Lo mismo que en obtenerBloque
        validarDisponibilidadYCerrarSiVencio(cuestionario, ahora, false);

        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO) {//Igual que en obtenerBloque
            throw new IllegalStateException("Primero hay que iniciar el cuestionario.");
        }

        Bloque bloque = buscarBloque(cuestionario, numeroBloque);

        for (ItemPregunta item : bloque.getItemsPregunta()) {
            List<Long> elegidas = respuestas.get(item.getId());
            item.responder(elegidas);
        }

        if(cuestionario.obtenerBloqueSinResponder().isEmpty()){
            cuestionario.finalizar(EstadoCuestionario.COMPLETADO, ahora);
            eventPublisher.publishEvent(new CuestionarioCompletadoEvent(cuestionario.getId()));
        }

        cuestionarioRepository.save(cuestionario);
    }

    @Transactional
    public void finalizarPorTiempoAgotado(Long idCuestionario){
        Cuestionario cuestionario = cuestionarioRepository.findById(idCuestionario)
                     .orElseThrow(() -> new NoSuchElementException("No existe un cuestionario con ese ID"));

        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO) {//Igual que en obtenerBloque
            throw new IllegalStateException("Primero hay que iniciar el cuestionario.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        
        cuestionario.finalizar(EstadoCuestionario.INCOMPLETO, ahora);

        cuestionarioRepository.save(cuestionario);
    }
}