package ar.edu.utn.frsf4.api.exception;

/**
 * Excepción de dominio lanzada cuando fallan las credenciales o condiciones de acceso en CU001.
 */
public class AutenticacionException extends RuntimeException {

    public AutenticacionException(String mensaje) {
        super(mensaje);
    }
}
