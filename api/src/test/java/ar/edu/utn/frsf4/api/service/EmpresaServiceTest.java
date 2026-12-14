package ar.edu.utn.frsf4.api.service;

import ar.edu.utn.frsf4.api.dto.EmpresaDTO;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock
    private EmpresaRepository empresaRepository;

    @InjectMocks
    private EmpresaService empresaService;

    @Test
    void obtenerEmpresas_debeRetornarEmpresasOrdenadas() {
        Empresa e1 = new Empresa("Banco Santafesino");
        e1.setId(2L);
        Empresa e2 = new Empresa("Sistemas del Litoral S.A.");
        e2.setId(1L);

        when(empresaRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(e1, e2));

        List<EmpresaDTO> resultado = empresaService.obtenerEmpresas();

        assertEquals(2, resultado.size());
        assertEquals("Banco Santafesino", resultado.get(0).getNombre());
        assertEquals(1L, resultado.get(1).getId());
        verify(empresaRepository).findAllByOrderByNombreAsc();
    }

    @Test
    void obtenerEmpresas_sinEmpresas_debeRetornarListaVacia() {
        when(empresaRepository.findAllByOrderByNombreAsc()).thenReturn(List.of());

        List<EmpresaDTO> resultado = empresaService.obtenerEmpresas();

        assertTrue(resultado.isEmpty());
    }
}
