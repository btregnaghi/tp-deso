package ar.edu.utn.frsf4.api.service.auth;

import ar.edu.utn.frsf4.api.model.UsuarioConsultor;

import java.util.Optional;

/**
 * Puerto de salida para validar credenciales de consultores contra el directorio LDAP.
 * Forma parte del patrón estructural Adapter.
 */
public interface ProveedorIdentidadLdap {

    Optional<UsuarioConsultor> autenticar(String usuario, String contrasena);
}
