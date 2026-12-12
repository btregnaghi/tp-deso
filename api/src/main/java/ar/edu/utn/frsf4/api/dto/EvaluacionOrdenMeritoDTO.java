package ar.edu.utn.frsf4.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EvaluacionOrdenMeritoDTO {

    private Long id;

    private String codigo;

    private LocalDateTime fechaCreacion;

    private LocalDate fechaCierre;

    private long totalCandidatos;

    private long completados;

    private String descripcion;
}
