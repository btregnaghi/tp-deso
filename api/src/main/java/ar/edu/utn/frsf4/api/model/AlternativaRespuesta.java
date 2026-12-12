package ar.edu.utn.frsf4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class AlternativaRespuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer ordenVisualizacion;

    @Column(nullable = false, length = 500)
    private String descripcion;

    public AlternativaRespuesta(
            Integer ordenVisualizacion,
            String descripcion) {

        this.ordenVisualizacion = ordenVisualizacion;
        this.descripcion = descripcion;
    }
}