package ar.edu.utn.frsf4.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PuestoOrdenMeritoDTO {

    private Long id;

    private String codigo;

    private String nombre;

    private String empresa;

    private long totalCandidatos;

    private long evaluacionesCompletadas;
}
