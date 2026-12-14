package ar.edu.utn.frsf4.api.service.auth;

import ar.edu.utn.frsf4.api.dto.LoginRequestDTO;
import ar.edu.utn.frsf4.api.dto.SesionAutenticadaDTO;
import ar.edu.utn.frsf4.api.exception.AutenticacionException;
import ar.edu.utn.frsf4.api.model.Candidato;
import ar.edu.utn.frsf4.api.model.Cuestionario;
import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import ar.edu.utn.frsf4.api.model.enums.TipoAcceso;
import ar.edu.utn.frsf4.api.repository.CuestionarioRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Estrategia de autenticación para el perfil Candidato (CU001 - Flujo alternativo 3.A).
 */
@Component
public class EstrategiaAutenticacionCandidato implements EstrategiaAutenticacion {

    private static final String MENSAJE_DATOS_INVALIDOS =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";

    private final CuestionarioRepository cuestionarioRepository;

    public EstrategiaAutenticacionCandidato(CuestionarioRepository cuestionarioRepository) {
        this.cuestionarioRepository = cuestionarioRepository;
    }

    @Override
    public TipoAcceso tipoSoportado() {
        return TipoAcceso.CANDIDATO;
    }

    @Override
    public SesionAutenticadaDTO autenticar(LoginRequestDTO solicitud) {
        if (solicitud.getTipoDocumento() == null
                || solicitud.getNumeroDocumento() == null || solicitud.getNumeroDocumento().isBlank()
                || solicitud.getClave() == null || solicitud.getClave().isBlank()) {
            throw new IllegalArgumentException(
                    "Debe ingresar el tipo de documento, número de documento y clave de acceso.");
        }

        int nroDocumento;
        try {
            nroDocumento = Integer.parseInt(solicitud.getNumeroDocumento().trim());
        } catch (NumberFormatException e) {
            throw new AutenticacionException(MENSAJE_DATOS_INVALIDOS);
        }

        if (nroDocumento <= 0) {
            throw new AutenticacionException(MENSAJE_DATOS_INVALIDOS);
        }

        String claveIngresada = solicitud.getClave().trim();

        List<Cuestionario> vigentes = cuestionarioRepository.buscarVigentesPorDocumentoCandidato(
                solicitud.getTipoDocumento(),
                nroDocumento,
                List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO)
        );

        Cuestionario cuestionario = vigentes.stream()
                .filter(c -> c.getClaveIngreso().equals(claveIngresada))
                .findFirst()
                .orElseThrow(() -> new AutenticacionException(MENSAJE_DATOS_INVALIDOS));

        Candidato candidato = cuestionario.getCandidato();

        SesionAutenticadaDTO sesion = new SesionAutenticadaDTO();
        sesion.setTipoAcceso(TipoAcceso.CANDIDATO);
        sesion.setNombreCompleto(candidato.getApellido() + ", " + candidato.getNombre());
        sesion.setCandidatoId(candidato.getId());
        sesion.setNroCandidato(candidato.getNroCandidato());
        sesion.setCuestionarioId(cuestionario.getId());
        sesion.setEstadoCuestionario(cuestionario.getEstado());
        sesion.setPuestoNombre(cuestionario.getEvaluacion().getPuesto().getNombre());
        sesion.setEmpresaNombre(cuestionario.getEvaluacion().getPuesto().getEmpresa().getNombre());
        return sesion;
    }
}
