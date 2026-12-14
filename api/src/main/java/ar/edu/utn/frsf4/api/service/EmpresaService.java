package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.EmpresaDTO;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.repository.EmpresaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmpresaService {

    private final EmpresaRepository empresaRepository;

    public EmpresaService(EmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    @Transactional(readOnly = true)
    public List<EmpresaDTO> obtenerEmpresas() {
        return empresaRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    private EmpresaDTO convertirADTO(Empresa empresa) {
        return new EmpresaDTO(
                empresa.getId(),
                empresa.getNombre()
        );
    }
}
