package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.AlternativaRespuestaAltaDTO;
import ar.edu.utn.frsf4.api.dto.AlternativaRespuestaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaAltaDTO;
import ar.edu.utn.frsf4.api.dto.OpcionRespuestaDTO;
import ar.edu.utn.frsf4.api.model.AlternativaRespuesta;
import ar.edu.utn.frsf4.api.model.OpcionRespuesta;
import ar.edu.utn.frsf4.api.repository.OpcionRespuestaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class OpcionRespuestaService {

    private static final int LONGITUD_MAXIMA_NOMBRE = 255;
    private static final int LONGITUD_MAXIMA_DESCRIPCION = 500;
    private static final int CANTIDAD_MINIMA_ALTERNATIVAS = 2;

    private final OpcionRespuestaRepository opcionRespuestaRepository;

    public OpcionRespuestaService(
            OpcionRespuestaRepository opcionRespuestaRepository) {

        this.opcionRespuestaRepository = opcionRespuestaRepository;
    }

    // Recuperar todos los conjuntos de respuestas.
    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> obtenerOpcionesRespuesta() {

        return opcionRespuestaRepository
                .findAllByOrderByNombreAsc()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // CU024: buscar conjuntos por nombre.
    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> buscarOpcionesRespuesta(
            String nombre) {

        if (nombre == null || nombre.isBlank()) {
            return obtenerOpcionesRespuesta();
        }

        return opcionRespuestaRepository
                .findByNombreContainingIgnoreCaseOrderByNombreAsc(
                        nombre.trim()
                )
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // Recuperar un conjunto de respuestas por su identificador.
    @Transactional(readOnly = true)
    public OpcionRespuestaDTO obtenerOpcionRespuesta(Long id) {

        OpcionRespuesta opcionRespuesta = opcionRespuestaRepository
                .findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "No se encontro el conjunto de respuestas seleccionado."
                ));

        return convertirADTO(opcionRespuesta);
    }

    // CU029: dar de alta un conjunto de respuestas.
    @Transactional
    public OpcionRespuestaDTO darDeAltaOpcionRespuesta(
            OpcionRespuestaAltaDTO datos) {

        validarCamposObligatoriosYLongitudes(datos);

        String nombre = normalizarTexto(datos.getNombre());
        String descripcion = normalizarTexto(datos.getDescripcion());

        validarNombreUnico(nombre);

        validarAlternativas(datos.getAlternativas());

        OpcionRespuesta opcionRespuesta = new OpcionRespuesta(
                nombre,
                descripcion
        );

        datos.getAlternativas()
                .stream()
                .sorted(Comparator.comparing(
                        AlternativaRespuestaAltaDTO::getOrdenVisualizacion
                ))
                .forEach(alternativa -> {

                    AlternativaRespuesta nuevaAlternativa =
                            new AlternativaRespuesta(
                                    alternativa.getOrdenVisualizacion(),
                                    normalizarTexto(
                                            alternativa.getDescripcion()
                                    )
                            );

                    opcionRespuesta.agregarAlternativa(
                            nuevaAlternativa
                    );
                });

        OpcionRespuesta opcionGuardada =
                opcionRespuestaRepository.save(opcionRespuesta);

        return convertirADTO(opcionGuardada);
    }

    // Validar los campos obligatorios y sus longitudes.
    private void validarCamposObligatoriosYLongitudes(
            OpcionRespuestaAltaDTO datos) {

        if (datos == null) {
            throw new IllegalArgumentException(
                    "Los datos de la opcion de respuesta son obligatorios."
            );
        }

        List<String> errores = new ArrayList<>();

        if (datos.getNombre() == null
                || datos.getNombre().isBlank()) {

            errores.add("El nombre es obligatorio.");

        } else if (normalizarTexto(datos.getNombre()).length()
                > LONGITUD_MAXIMA_NOMBRE) {

            errores.add(
                    "El nombre no puede superar los 255 caracteres."
            );
        }

        if (datos.getDescripcion() == null
                || datos.getDescripcion().isBlank()) {

            errores.add("La descripcion es obligatoria.");

        } else if (normalizarTexto(datos.getDescripcion()).length()
                > LONGITUD_MAXIMA_DESCRIPCION) {

            errores.add(
                    "La descripcion no puede superar los 500 caracteres."
            );
        }

        List<AlternativaRespuestaAltaDTO> alternativas =
                datos.getAlternativas();

        if (alternativas == null) {

            errores.add(
                    "La lista de alternativas es obligatoria."
            );

        } else {

            if (alternativas.size()
                    < CANTIDAD_MINIMA_ALTERNATIVAS) {

                errores.add(
                        "Debe ingresar al menos dos alternativas."
                );
            }

            for (int i = 0; i < alternativas.size(); i++) {

                AlternativaRespuestaAltaDTO alternativa =
                        alternativas.get(i);

                int fila = i + 1;

                if (alternativa == null) {

                    errores.add(
                            "La alternativa de la fila "
                                    + fila
                                    + " no puede ser nula."
                    );

                    continue;
                }

                if (alternativa.getOrdenVisualizacion() == null) {

                    errores.add(
                            "El orden de la alternativa de la fila "
                                    + fila
                                    + " es obligatorio."
                    );

                } else if (alternativa.getOrdenVisualizacion() <= 0) {

                    errores.add(
                            "El orden de la alternativa de la fila "
                                    + fila
                                    + " debe ser mayor a cero."
                    );
                }

                if (alternativa.getDescripcion() == null
                        || alternativa.getDescripcion().isBlank()) {

                    errores.add(
                            "La descripcion de la alternativa de la fila "
                                    + fila
                                    + " es obligatoria."
                    );

                } else if (
                        normalizarTexto(
                                alternativa.getDescripcion()
                        ).length() > LONGITUD_MAXIMA_DESCRIPCION) {

                    errores.add(
                            "La descripcion de la alternativa de la fila "
                                    + fila
                                    + " no puede superar los 500 caracteres."
                    );
                }
            }
        }

        if (!errores.isEmpty()) {

            throw new IllegalArgumentException(
                    String.join("\n", errores)
            );
        }
    }

    // Validar que no exista otro conjunto con el mismo nombre.
    private void validarNombreUnico(String nombre) {

        if (opcionRespuestaRepository.existsByNombreIgnoreCase(nombre)) {

            throw new IllegalStateException(
                    "Ya existe una opcion de respuesta con el nombre "
                            + nombre
                            + "."
            );
        }
    }

    // Validar las reglas de negocio de las alternativas.
    private void validarAlternativas(
            List<AlternativaRespuestaAltaDTO> alternativas) {

        List<String> errores = new ArrayList<>();

        Set<Integer> ordenes = new HashSet<>();
        Set<String> descripciones = new HashSet<>();

        for (AlternativaRespuestaAltaDTO alternativa : alternativas) {

            Integer orden = alternativa.getOrdenVisualizacion();

            String descripcion = normalizarTexto(
                    alternativa.getDescripcion()
            );

            if (!ordenes.add(orden)) {

                errores.add(
                        "El orden de visualizacion "
                                + orden
                                + " se encuentra repetido."
                );
            }

            if (!descripciones.add(descripcion)) {

                errores.add(
                        "La descripcion "
                                + descripcion
                                + " se encuentra repetida."
                );
            }
        }

        for (int orden = 1; orden <= alternativas.size(); orden++) {

            if (!ordenes.contains(orden)) {

                errores.add(
                        "Los ordenes de visualizacion deben ser "
                                + "consecutivos y comenzar en 1. "
                                + "Falta el orden "
                                + orden
                                + "."
                );
            }
        }

        if (!errores.isEmpty()) {

            throw new IllegalArgumentException(
                    String.join("\n", errores)
            );
        }
    }

    // Normalizar los datos literales.
    private String normalizarTexto(String texto) {

        return texto.trim().toUpperCase(Locale.ROOT);
    }

    // Convertir una entidad a su DTO de respuesta.
    private OpcionRespuestaDTO convertirADTO(
            OpcionRespuesta opcionRespuesta) {

        List<AlternativaRespuestaDTO> alternativas =
                opcionRespuesta.getAlternativas()
                        .stream()
                        .map(alternativa -> new AlternativaRespuestaDTO(
                                alternativa.getId(),
                                alternativa.getOrdenVisualizacion(),
                                alternativa.getDescripcion()
                        ))
                        .toList();

        return new OpcionRespuestaDTO(
                opcionRespuesta.getId(),
                opcionRespuesta.getNombre(),
                opcionRespuesta.getDescripcion(),
                alternativas
        );
    }
}