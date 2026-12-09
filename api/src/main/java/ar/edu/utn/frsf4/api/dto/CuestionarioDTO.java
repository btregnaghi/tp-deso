package ar.edu.utn.frsf4.api.dto;

import java.time.LocalDateTime;
import java.util.List;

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

    @Getter 
    @Setter 
    @NoArgsConstructor 
    @AllArgsConstructor 
    public static class Bloque{
        private Long id;
        private List<ItemPregunta> itemsPregunta;
    }

    @Getter 
    @Setter 
    @NoArgsConstructor 
    @AllArgsConstructor 
    public static class ItemPregunta{
        private Long id;
        private Integer ordenVisualizacion;
        private String texto;
        private boolean esMultiple;
        private List<CuestionarioDTO.ItemOpcion> itemsOpcion;
    }

    @Getter 
    @Setter 
    @NoArgsConstructor 
    @AllArgsConstructor 
    public static class ItemOpcion{
        private Long id;
        private Integer ordenVisualizacion;
        private String texto;
        private boolean estaRespondida;
    }
}
