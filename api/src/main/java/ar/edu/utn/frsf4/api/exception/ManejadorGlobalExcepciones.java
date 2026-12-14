package ar.edu.utn.frsf4.api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> manejarArgumentoInvalido(
            IllegalArgumentException e) {

        return ResponseEntity.badRequest()
                .body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> manejarElementoNoEncontrado(
            NoSuchElementException e) {

        return ResponseEntity.status(404)
                .body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> manejarEstadoInvalido(
            IllegalStateException e) {

        return ResponseEntity.status(409)
                .body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(AutenticacionException.class)
    public ResponseEntity<Map<String, String>> manejarErrorAutenticacion(
            AutenticacionException e) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> manejarArchivoMuyGrande(
            MaxUploadSizeExceededException e) {

        return ResponseEntity.badRequest()
                .body(Map.of("mensaje", "El archivo supera el tamaño máximo permitido."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> manejarJsonInvalido(
            HttpMessageNotReadableException e) {

        return ResponseEntity.badRequest()
                .body(Map.of("mensaje", "El formato de la solicitud es inválido o contiene valores no permitidos."));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarErroresValidacion(
            MethodArgumentNotValidException e) {

        List<String> errores = e.getBindingResult()
                .getAllErrors()
                .stream()
                .map(error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Valor inválido.")
                .distinct()
                .toList();

        Map<String, String> erroresPorCampo = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Valor inválido.",
                        (primero, segundo) -> primero,
                        LinkedHashMap::new
                ));

        String mensaje = errores.isEmpty()
                ? "Los datos ingresados no son validos."
                : String.join(" ", errores);

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("mensaje", mensaje);
        cuerpo.put("errores", errores);
        cuerpo.put("erroresPorCampo", erroresPorCampo);

        return ResponseEntity.badRequest().body(cuerpo);
    }
}