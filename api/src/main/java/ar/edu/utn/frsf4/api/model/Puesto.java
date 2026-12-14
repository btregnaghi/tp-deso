package ar.edu.utn.frsf4.api.model;

import ar.edu.utn.frsf4.api.model.builder.PuestoBuilder;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Puesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @OneToMany(
        mappedBy = "puesto",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    private List<CaracteristicaPuesto> caracteristicas = new ArrayList<>();

    public Puesto(
            String codigo,
            String nombre,
            String descripcion,
            Empresa empresa) {

        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.empresa = empresa;

    }

    /**
     * Inicia la construcción fluida de un {@link Puesto} mediante el patrón Builder.
     */
    public static PuestoBuilder builder() {
        return new PuestoBuilder();
    }

    /**
     * Asocia una característica asegurando la relación bidireccional con el puesto.
     */
    public void agregarCaracteristica(CaracteristicaPuesto caracteristica) {
        if (caracteristica == null) {
            return;
        }
        caracteristica.setPuesto(this);
        this.caracteristicas.add(caracteristica);
    }

}