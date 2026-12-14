package ar.edu.utn.frsf4.api.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Representa a un usuario consultor habilitado en el directorio LDAP de la organización.
 */
@Entity
@Table(name = "usuario_consultor")
@Getter
@Setter
@NoArgsConstructor
public class UsuarioConsultor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 15)
    private String usuario;

    @Column(nullable = false, length = 64)
    private String contrasenaHash;

    @Column(nullable = false)
    private String nombreCompleto;

    @Column(nullable = false)
    private boolean activo = true;

    public UsuarioConsultor(String usuario, String contrasenaHash, String nombreCompleto, boolean activo) {
        this.usuario = usuario;
        this.contrasenaHash = contrasenaHash;
        this.nombreCompleto = nombreCompleto;
        this.activo = activo;
    }
}
