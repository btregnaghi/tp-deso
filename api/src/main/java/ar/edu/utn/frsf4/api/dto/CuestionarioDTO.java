package ar.edu.utn.frsf4.api.dto;

import java.time.LocalDateTime;

import ar.edu.utn.frsf4.api.model.enums.EstadoCuestionario;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public class CuestionarioDTO {
    
    @Getter 
    @Setter 
    @NoArgsConstructor 
    @AllArgsConstructor 
    public static class Inicio{
        private Long idCuestionario;
        private int totalBloques;
        private Integer bloqueActual;
        private Integer duracionEnMinutos;
        private EstadoCuestionario estado;
        private LocalDateTime fechaInicio;
    }
}
