package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.OpcionDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaAltaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaDTO;
import ar.edu.utn.frsf4.api.dto.PreguntaModificacionDTO;

import ar.edu.utn.frsf4.api.model.AlternativaRespuesta;
import ar.edu.utn.frsf4.api.model.Factor;
import ar.edu.utn.frsf4.api.model.Opcion;
import ar.edu.utn.frsf4.api.model.OpcionRespuesta;
import ar.edu.utn.frsf4.api.model.Pregunta;
import ar.edu.utn.frsf4.api.model.RegistroAuditoria;
import ar.edu.utn.frsf4.api.model.enums.TipoPregunta;

import ar.edu.utn.frsf4.api.repository.FactorRepository;
import ar.edu.utn.frsf4.api.repository.ItemPreguntaRepository;
import ar.edu.utn.frsf4.api.repository.OpcionRespuestaRepository;
import ar.edu.utn.frsf4.api.repository.PreguntaRepository;
import ar.edu.utn.frsf4.api.repository.RegistroAuditoriaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
public class PreguntaService {

    private final PreguntaRepository preguntaRepository;
    private final RegistroAuditoriaRepository registroAuditoriaRepository;
    private final FactorRepository factorRepository;
    private final OpcionRespuestaRepository opcionRespuestaRepository;
    private final ItemPreguntaRepository itemPreguntaRepository;

    public PreguntaService(
            PreguntaRepository preguntaRepository,
            RegistroAuditoriaRepository registroAuditoriaRepository,
            FactorRepository factorRepository,
            OpcionRespuestaRepository opcionRespuestaRepository,
            ItemPreguntaRepository itemPreguntaRepository) {

        this.preguntaRepository = preguntaRepository;
        this.registroAuditoriaRepository = registroAuditoriaRepository;
        this.factorRepository = factorRepository;
        this.opcionRespuestaRepository = opcionRespuestaRepository;
        this.itemPreguntaRepository = itemPreguntaRepository;
    }

    // =========================================================
    // CONSULTA DE PREGUNTAS ACTIVAS
    // =========================================================

    public List<Pregunta> obtenerPreguntasActivas() {

        return preguntaRepository.findByFechaBajaIsNull();
    }

    // =========================================================
    // CU020 - GESTIONAR PREGUNTAS
    // =========================================================

    @Transactional(readOnly = true)
    public List<PreguntaDTO> buscarPreguntas(
            String competencia,
            String factor,
            String nombre) {

        competencia = normalizarCriterio(competencia);
        factor = normalizarCriterio(factor);
        nombre = normalizarCriterio(nombre);

        if (competencia == null && factor == null && nombre == null) {

            throw new IllegalArgumentException(
                    "Debe ingresar al menos un criterio de búsqueda."
            );
        }

        List<Pregunta> preguntas =
                preguntaRepository.buscarPorCriterios(
                        competencia,
                        factor,
                        nombre
                );

        return preguntas.stream()
                .map(this::convertirADTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public PreguntaDTO obtenerPregunta(Long idPregunta) {

        Pregunta pregunta = buscarPreguntaPorId(idPregunta);

        return convertirADTO(pregunta);
    }

    // =========================================================
    // CU021 - DAR DE ALTA PREGUNTA
    // =========================================================

    @Transactional
    public PreguntaDTO darDeAltaPregunta(PreguntaAltaDTO datos) {

        if (datos == null) {

            throw new IllegalArgumentException(
                    "Debe ingresar los datos de la pregunta."
            );
        }

        validarCamposPregunta(
                datos.getNombre(),
                datos.getTexto(),
                datos.getDescripcion(),
                datos.getTipo()
        );

        String nombre = normalizarTexto(datos.getNombre());
        String texto = normalizarTexto(datos.getTexto());

        String descripcion =
                normalizarTextoOpcional(datos.getDescripcion());

        // Recuperar el factor y validar su competencia.
        Factor factor = obtenerFactorValido(
                datos.getFactorId(),
                datos.getCompetenciaId()
        );

        // Recuperar el conjunto de respuestas seleccionado.
        OpcionRespuesta opcionRespuesta =
                obtenerConjuntoRespuesta(datos.getOpcionRespuestaId());

        // Validar nombre y texto duplicados.
        validarDuplicados(
                factor.getId(),
                nombre,
                texto,
                null
        );

        // Validar las ponderaciones y construir las opciones.
        List<Opcion> opciones = construirOpciones(
                opcionRespuesta,
                datos.getOpciones()
        );

        // Crear la pregunta.
        Pregunta pregunta = new Pregunta(
                nombre,
                texto,
                descripcion,
                datos.getTipo(),
                factor
        );

        pregunta.setOpcionRespuesta(opcionRespuesta);

        // Incorporar las opciones propias de la pregunta.
        opciones.forEach(pregunta::agregarOpcion);

        // Persistir la pregunta y sus opciones.
        Pregunta preguntaGuardada =
                preguntaRepository.save(pregunta);

        return convertirADTO(preguntaGuardada);
    }

    // =========================================================
    // CU022 - MODIFICAR PREGUNTA
    // =========================================================

    @Transactional
    public PreguntaDTO modificarPregunta(
            Long idPregunta,
            PreguntaModificacionDTO datos) {

        if (datos == null) {

            throw new IllegalArgumentException(
                    "Debe ingresar los datos de la modificación."
            );
        }

        // Recuperar la pregunta original.
        Pregunta pregunta = buscarPreguntaPorId(idPregunta);

        if (!pregunta.estaActiva()) {

            throw new IllegalStateException(
                    "No se puede modificar una pregunta dada de baja."
            );
        }

        // Validar los campos modificables.
        validarCamposPregunta(
                datos.getNombre(),
                datos.getTexto(),
                datos.getDescripcion(),
                datos.getTipo()
        );

        String nombre = normalizarTexto(datos.getNombre());
        String texto = normalizarTexto(datos.getTexto());

        String descripcion =
                normalizarTextoOpcional(datos.getDescripcion());

        // La competencia y el factor no se modifican.
        Factor factor = pregunta.getFactor();

        // Recuperar el conjunto de respuestas.
        OpcionRespuesta opcionRespuesta =
                obtenerConjuntoRespuesta(datos.getOpcionRespuestaId());

        // Validar duplicados excluyendo la propia pregunta.
        validarDuplicados(
                factor.getId(),
                nombre,
                texto,
                pregunta.getId()
        );

        // Validar y construir las nuevas opciones ponderadas.
        List<Opcion> opciones = construirOpciones(
                opcionRespuesta,
                datos.getOpciones()
        );

        // Evitar generar una nueva versión si no hubo cambios.
        if (!hayCambios(
                pregunta,
                nombre,
                texto,
                descripcion,
                datos.getTipo(),
                opcionRespuesta,
                opciones)) {

            return convertirADTO(pregunta);
        }

        // Verificar si la pregunta ya fue utilizada.
        boolean preguntaUtilizada =
                itemPreguntaRepository.existsByPregunta_Id(
                        pregunta.getId()
                );

        LocalDateTime fechaModificacion = LocalDateTime.now();

        Pregunta preguntaModificada;

        if (preguntaUtilizada) {

            // La pregunta ya pertenece a un cuestionario.
            // Se debe conservar la versión anterior.
            preguntaModificada = crearNuevaVersion(
                    pregunta,
                    nombre,
                    texto,
                    descripcion,
                    datos.getTipo(),
                    opcionRespuesta,
                    opciones,
                    fechaModificacion
            );

        } else {

            // La pregunta nunca fue utilizada.
            // Puede modificarse directamente.
            preguntaModificada = actualizarPreguntaExistente(
                    pregunta,
                    nombre,
                    texto,
                    descripcion,
                    datos.getTipo(),
                    opcionRespuesta,
                    opciones,
                    fechaModificacion
            );
        }

        return convertirADTO(preguntaModificada);
    }

    // =========================================================
    // CU022 - ACTUALIZAR PREGUNTA EXISTENTE
    // =========================================================

    private Pregunta actualizarPreguntaExistente(
            Pregunta pregunta,
            String nombre,
            String texto,
            String descripcion,
            TipoPregunta tipo,
            OpcionRespuesta opcionRespuesta,
            List<Opcion> opciones,
            LocalDateTime fechaModificacion) {

        pregunta.setNombre(nombre);
        pregunta.setTexto(texto);
        pregunta.setDescripcion(descripcion);
        pregunta.setTipo(tipo);
        pregunta.setOpcionRespuesta(opcionRespuesta);
        pregunta.setFechaModificacion(fechaModificacion);

        // Eliminar las opciones anteriores.
        // orphanRemoval permite eliminarlas de la base de datos.
        pregunta.getOpciones().clear();

        // Incorporar las nuevas opciones.
        opciones.forEach(pregunta::agregarOpcion);

        return preguntaRepository.save(pregunta);
    }

    // =========================================================
    // CU022 - CREAR NUEVA VERSION
    // =========================================================

    private Pregunta crearNuevaVersion(
            Pregunta preguntaAnterior,
            String nombre,
            String texto,
            String descripcion,
            TipoPregunta tipo,
            OpcionRespuesta opcionRespuesta,
            List<Opcion> opciones,
            LocalDateTime fechaModificacion) {

        // Crear una nueva entidad conservando el factor original.
        Pregunta nuevaPregunta = new Pregunta(
                nombre,
                texto,
                descripcion,
                tipo,
                preguntaAnterior.getFactor()
        );

        // Incrementar la versión de negocio.
        nuevaPregunta.setVersion(
                preguntaAnterior.getVersion() + 1
        );

        nuevaPregunta.setFechaModificacion(fechaModificacion);
        nuevaPregunta.setOpcionRespuesta(opcionRespuesta);

        // Crear opciones independientes de la versión anterior.
        opciones.forEach(nuevaPregunta::agregarOpcion);

        // Desactivar la versión anterior sin eliminarla.
        preguntaAnterior.darDeBaja(fechaModificacion);

        preguntaRepository.save(preguntaAnterior);

        // Persistir la nueva versión.
        return preguntaRepository.save(nuevaPregunta);
    }

    // =========================================================
    // CU023 - DAR DE BAJA PREGUNTA
    // =========================================================

    @Transactional
    public void darDeBajaPregunta(
            Long idPregunta,
            String usuarioResponsable) {

        if (usuarioResponsable == null
                || usuarioResponsable.isBlank()) {

            throw new IllegalArgumentException(
                    "Debe identificarse al usuario responsable."
            );
        }

        Pregunta pregunta = buscarPreguntaPorId(idPregunta);

        LocalDateTime fechaHora = LocalDateTime.now();

        pregunta.darDeBaja(fechaHora);

        preguntaRepository.save(pregunta);

        RegistroAuditoria registro = new RegistroAuditoria(
                fechaHora.toLocalDate(),
                fechaHora.toLocalTime(),
                usuarioResponsable,
                pregunta
        );

        registroAuditoriaRepository.save(registro);
    }

    // =========================================================
    // VALIDACION DE CAMPOS OBLIGATORIOS Y LONGITUDES
    // =========================================================

    private void validarCamposPregunta(
            String nombre,
            String texto,
            String descripcion,
            TipoPregunta tipo) {

        List<String> errores = new ArrayList<>();

        if (nombre == null || nombre.isBlank()) {

            errores.add(
                    "Debe ingresar el nombre de la pregunta."
            );

        } else if (normalizarTexto(nombre).length() > 255) {

            errores.add(
                    "El nombre no puede superar los 255 caracteres."
            );
        }

        if (texto == null || texto.isBlank()) {

            errores.add(
                    "Debe ingresar el texto de la pregunta."
            );

        } else if (normalizarTexto(texto).length() > 1000) {

            errores.add(
                    "La pregunta no puede superar los 1000 caracteres."
            );
        }

        if (descripcion != null
                && normalizarTexto(descripcion).length() > 500) {

            errores.add(
                    "La descripción no puede superar los 500 caracteres."
            );
        }

        if (tipo == null) {

            errores.add(
                    "Debe seleccionar el tipo de pregunta."
            );
        }

        if (!errores.isEmpty()) {

            throw new IllegalArgumentException(
                    String.join(" ", errores)
            );
        }
    }

    // =========================================================
    // VALIDACION DE COMPETENCIA Y FACTOR
    // =========================================================

    private Factor obtenerFactorValido(
            Long factorId,
            Long competenciaId) {

        if (competenciaId == null || competenciaId <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una competencia válida."
            );
        }

        if (factorId == null || factorId <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un factor válido."
            );
        }

        Factor factor = factorRepository.findById(factorId)
                .orElseThrow(() -> new NoSuchElementException(
                        "No se encontró el factor seleccionado."
                ));

        if (factor.getFechaBaja() != null) {

            throw new IllegalArgumentException(
                    "El factor seleccionado se encuentra dado de baja."
            );
        }

        if (!Objects.equals(
                factor.getCompetencia().getId(),
                competenciaId)) {

            throw new IllegalArgumentException(
                    "El factor no pertenece a la competencia seleccionada."
            );
        }

        if (factor.getCompetencia().getFechaBaja() != null) {

            throw new IllegalArgumentException(
                    "La competencia seleccionada se encuentra dada de baja."
            );
        }

        return factor;
    }

    // =========================================================
    // RECUPERAR CONJUNTO DE RESPUESTAS
    // =========================================================

    private OpcionRespuesta obtenerConjuntoRespuesta(
            Long opcionRespuestaId) {

        if (opcionRespuestaId == null || opcionRespuestaId <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un conjunto de respuestas válido."
            );
        }

        return opcionRespuestaRepository
                .findById(opcionRespuestaId)
                .orElseThrow(() -> new NoSuchElementException(
                        "No se encontró el conjunto de respuestas seleccionado."
                ));
    }

    // =========================================================
    // VALIDACION DE PREGUNTAS DUPLICADAS
    // =========================================================

    private void validarDuplicados(
            Long factorId,
            String nombre,
            String texto,
            Long idPregunta) {

        boolean nombreDuplicado;
        boolean textoDuplicado;

        if (idPregunta == null) {

            // CU021 - Alta.
            nombreDuplicado = preguntaRepository
                    .existsByFactor_IdAndNombreIgnoreCaseAndFechaBajaIsNull(
                            factorId,
                            nombre
                    );

            textoDuplicado = preguntaRepository
                    .existsByFactor_IdAndTextoIgnoreCaseAndFechaBajaIsNull(
                            factorId,
                            texto
                    );

        } else {

            // CU022 - Modificación.
            nombreDuplicado = preguntaRepository
                    .existsByFactor_IdAndNombreIgnoreCaseAndFechaBajaIsNullAndIdNot(
                            factorId,
                            nombre,
                            idPregunta
                    );

            textoDuplicado = preguntaRepository
                    .existsByFactor_IdAndTextoIgnoreCaseAndFechaBajaIsNullAndIdNot(
                            factorId,
                            texto,
                            idPregunta
                    );
        }

        List<String> errores = new ArrayList<>();

        if (nombreDuplicado) {

            errores.add(
                    "Ya existe una pregunta activa con el mismo nombre "
                            + "para la competencia y el factor seleccionados."
            );
        }

        if (textoDuplicado) {

            errores.add(
                    "Ya existe una pregunta activa con el mismo texto "
                            + "para la competencia y el factor seleccionados."
            );
        }

        if (!errores.isEmpty()) {

            throw new IllegalStateException(
                    String.join(" ", errores)
            );
        }
    }

    // =========================================================
    // VALIDACION Y CONSTRUCCION DE OPCIONES PONDERADAS
    // =========================================================

    private List<Opcion> construirOpciones(
            OpcionRespuesta opcionRespuesta,
            List<OpcionDTO> opcionesDTO) {

        if (opcionesDTO == null || opcionesDTO.size() < 2) {

            throw new IllegalArgumentException(
                    "La pregunta debe tener al menos dos opciones de respuesta."
            );
        }

        List<AlternativaRespuesta> alternativas =
                opcionRespuesta.getAlternativas();

        if (alternativas.size() < 2) {

            throw new IllegalArgumentException(
                    "El conjunto seleccionado debe tener al menos dos alternativas."
            );
        }

        if (opcionesDTO.size() != alternativas.size()) {

            throw new IllegalArgumentException(
                    "Las opciones ingresadas no coinciden con el conjunto seleccionado."
            );
        }

        // Asociar cada opción recibida con su orden de visualización.
        Map<Integer, OpcionDTO> opcionesPorOrden = new HashMap<>();

        for (OpcionDTO opcionDTO : opcionesDTO) {

            if (opcionDTO == null) {

                throw new IllegalArgumentException(
                        "Las opciones de respuesta no pueden ser nulas."
                );
            }

            Integer orden = opcionDTO.getOrdenVisualizacion();

            if (orden == null || orden <= 0) {

                throw new IllegalArgumentException(
                        "El orden de visualización debe ser mayor que cero."
                );
            }

            if (opcionesPorOrden.putIfAbsent(
                    orden, opcionDTO) != null) {

                throw new IllegalArgumentException(
                        "No puede haber opciones con el mismo orden de visualización."
                );
            }

            if (opcionDTO.getTexto() == null
                    || opcionDTO.getTexto().isBlank()) {

                throw new IllegalArgumentException(
                        "El texto de las opciones es obligatorio."
                );
            }

            if (opcionDTO.getTexto().length() > 500) {

                throw new IllegalArgumentException(
                        "El texto de las opciones no puede superar los 500 caracteres."
                );
            }

            Integer ponderacion = opcionDTO.getPonderacion();

            if (ponderacion == null) {

                throw new IllegalArgumentException(
                        "Debe ingresar la ponderación de todas las opciones."
                );
            }

            if (ponderacion < 0 || ponderacion > 10) {

                throw new IllegalArgumentException(
                        "Las ponderaciones deben estar comprendidas entre 0 y 10."
                );
            }
        }

        // Validar la suma total de las ponderaciones.
        validarPonderacionesOpciones(opcionesDTO);

        List<Opcion> opciones = new ArrayList<>();

        // Construir las opciones a partir de las alternativas
        // almacenadas en la base de datos.
        List<AlternativaRespuesta> alternativasOrdenadas =
                alternativas.stream()
                        .sorted(Comparator.comparing(
                                AlternativaRespuesta::getOrdenVisualizacion
                        ))
                        .toList();

        for (AlternativaRespuesta alternativa : alternativasOrdenadas) {

            OpcionDTO opcionDTO = opcionesPorOrden.get(
                    alternativa.getOrdenVisualizacion()
            );

            if (opcionDTO == null) {

                throw new IllegalArgumentException(
                        "Las opciones no coinciden con las alternativas "
                                + "del conjunto seleccionado."
                );
            }

            if (!alternativa.getDescripcion().trim()
                    .equalsIgnoreCase(opcionDTO.getTexto().trim())) {

                throw new IllegalArgumentException(
                        "El texto de las opciones debe coincidir "
                                + "con el conjunto de respuestas seleccionado."
                );
            }

            Opcion opcion = new Opcion(
                    alternativa.getOrdenVisualizacion(),
                    alternativa.getDescripcion(),
                    opcionDTO.getPonderacion()
            );

            opciones.add(opcion);
        }

        return opciones;
    }

    // =========================================================
    // VALIDACION DE LA SUMA DE PONDERACIONES
    // =========================================================

    private void validarPonderacionesOpciones(
            List<OpcionDTO> opciones) {

        long sumaPonderaciones = opciones.stream()
                .mapToLong(OpcionDTO::getPonderacion)
                .sum();

        if (sumaPonderaciones != 10) {

            throw new IllegalArgumentException(
                    "La suma de las ponderaciones debe ser igual a 10."
            );
        }
    }

    // =========================================================
    // DETECTAR CAMBIOS EN UNA PREGUNTA
    // =========================================================

    private boolean hayCambios(
            Pregunta pregunta,
            String nombre,
            String texto,
            String descripcion,
            TipoPregunta tipo,
            OpcionRespuesta opcionRespuesta,
            List<Opcion> nuevasOpciones) {

        if (!Objects.equals(pregunta.getNombre(), nombre)
                || !Objects.equals(pregunta.getTexto(), texto)
                || !Objects.equals(pregunta.getDescripcion(), descripcion)
                || pregunta.getTipo() != tipo) {

            return true;
        }

        if (pregunta.getOpcionRespuesta() == null
                || !Objects.equals(
                        pregunta.getOpcionRespuesta().getId(),
                        opcionRespuesta.getId())) {

            return true;
        }

        if (pregunta.getOpciones().size() != nuevasOpciones.size()) {

            return true;
        }

        List<Opcion> opcionesActuales =
                pregunta.getOpciones().stream()
                        .sorted(Comparator.comparing(
                                Opcion::getOrdenVisualizacion
                        ))
                        .toList();

        List<Opcion> opcionesOrdenadas =
                nuevasOpciones.stream()
                        .sorted(Comparator.comparing(
                                Opcion::getOrdenVisualizacion
                        ))
                        .toList();

        for (int i = 0; i < opcionesActuales.size(); i++) {

            Opcion actual = opcionesActuales.get(i);
            Opcion nueva = opcionesOrdenadas.get(i);

            if (!Objects.equals(
                    actual.getOrdenVisualizacion(),
                    nueva.getOrdenVisualizacion())

                    || !Objects.equals(
                            actual.getTexto(),
                            nueva.getTexto())

                    || !Objects.equals(
                            actual.getPonderacion(),
                            nueva.getPonderacion())) {

                return true;
            }
        }

        return false;
    }

    // =========================================================
    // BUSCAR PREGUNTA POR ID
    // =========================================================

    private Pregunta buscarPreguntaPorId(Long idPregunta) {

        if (idPregunta == null || idPregunta <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la pregunta no es válido."
            );
        }

        return preguntaRepository.findById(idPregunta)
                .orElseThrow(() -> new NoSuchElementException(
                        "No se encontró la pregunta seleccionada."
                ));
    }

    // =========================================================
    // NORMALIZACION DE TEXTOS
    // =========================================================

    private String normalizarCriterio(String criterio) {

        if (criterio == null || criterio.isBlank()) {

            return null;
        }

        return criterio.trim();
    }

    private String normalizarTexto(String texto) {

        return texto.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarTextoOpcional(String texto) {

        if (texto == null || texto.isBlank()) {

            return null;
        }

        return normalizarTexto(texto);
    }

    // =========================================================
    // CONVERSION DE ENTIDAD A DTO
    // =========================================================

    private PreguntaDTO convertirADTO(Pregunta pregunta) {

        PreguntaDTO dto = new PreguntaDTO();

        dto.setId(pregunta.getId());
        dto.setVersion(pregunta.getVersion());
        dto.setNombre(pregunta.getNombre());
        dto.setTexto(pregunta.getTexto());
        dto.setDescripcion(pregunta.getDescripcion());
        dto.setTipo(pregunta.getTipo());

        dto.setFechaModificacion(
                pregunta.getFechaModificacion()
        );

        dto.setFechaBaja(
                pregunta.getFechaBaja()
        );

        dto.setFactorId(
                pregunta.getFactor().getId()
        );

        dto.setFactorNombre(
                pregunta.getFactor().getNombre()
        );

        dto.setCompetenciaId(
                pregunta.getFactor().getCompetencia().getId()
        );

        dto.setCompetenciaNombre(
                pregunta.getFactor().getCompetencia().getNombre()
        );

        // Incorporar el conjunto de respuestas asociado.
        if (pregunta.getOpcionRespuesta() != null) {

            dto.setOpcionRespuestaId(
                    pregunta.getOpcionRespuesta().getId()
            );

            dto.setOpcionRespuestaNombre(
                    pregunta.getOpcionRespuesta().getNombre()
            );
        }

        // Convertir las opciones ponderadas a DTO.
        dto.setOpciones(
                pregunta.getOpciones().stream()
                        .sorted(Comparator.comparing(
                                Opcion::getOrdenVisualizacion
                        ))
                        .map(opcion -> new OpcionDTO(
                                opcion.getOrdenVisualizacion(),
                                opcion.getTexto(),
                                opcion.getPonderacion()
                        ))
                        .toList()
        );

        return dto;
    }
}