package ar.edu.utn.frsf4.api.dto;

import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.model.enums.TipoDocumento;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDTO {

    @NotNull(message = "Debe seleccionar el tipo de acceso.")
    private TipoAcceso tipoAcceso;

    // Perfil CONSULTOR
    private String usuario;
    private String contrasena;

    // Perfil CANDIDATO
    private TipoDocumento tipoDocumento;
    private String numeroDocumento;
    private String clave;
}
