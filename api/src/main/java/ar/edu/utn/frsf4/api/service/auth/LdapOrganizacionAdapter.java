package ar.edu.utn.frsf4.api.service.auth;

import ar.edu.utn.frsf4.api.model.UsuarioConsultor;
import ar.edu.utn.frsf4.api.repository.UsuarioConsultorRepository;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Patrón estructural Adapter: adapta el repositorio local de usuarios consultores
 * al contrato {@link ProveedorIdentidadLdap} que representa el directorio LDAP de la organización.
 */
@Component
public class LdapOrganizacionAdapter implements ProveedorIdentidadLdap {

    private final UsuarioConsultorRepository usuarioConsultorRepository;

    public LdapOrganizacionAdapter(UsuarioConsultorRepository usuarioConsultorRepository) {
        this.usuarioConsultorRepository = usuarioConsultorRepository;
    }

    @Override
    public Optional<UsuarioConsultor> autenticar(String usuario, String contrasena) {
        return usuarioConsultorRepository.findByUsuarioIgnoreCaseAndActivoTrue(usuario)
                .filter(consultor -> coincideContrasena(contrasena, consultor.getContrasenaHash()));
    }

    private boolean coincideContrasena(String contrasenaPlana, String hashEsperado) {
        if (contrasenaPlana == null || hashEsperado == null) {
            return false;
        }
        byte[] hashCalculado = calcularSha256(contrasenaPlana).getBytes(StandardCharsets.UTF_8);
        byte[] hashAlmacenado = hashEsperado.toLowerCase().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(hashCalculado, hashAlmacenado);
    }

    public static String calcularSha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No se encuentra disponible el algoritmo SHA-256.", e);
        }
    }
}
