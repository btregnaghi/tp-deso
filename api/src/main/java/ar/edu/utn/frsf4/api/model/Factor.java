package ar.edu.utn.frsf4.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Factor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    // posición en la que se muestra dentro de su competencia
    private Integer nroOrden;

    // null mientras el factor está activo (baja lógica)
    private LocalDate fechaBaja;

    // el factor es el lado "muchos": guarda la clave foránea a competencia
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competencia_id", nullable = false)
    private Competencia competencia;

    /**
     * Crea un nuevo factor activo asociado a una competencia.
     */
    public Factor(String codigo, String nombre, String descripcion, Integer nroOrden, Competencia competencia) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.nroOrden = nroOrden;
        this.competencia = competencia;
        this.fechaBaja = null;
    }

    /**
     * Indica si el factor no posee baja lógica registrada.
     */
    public boolean estaActivo() {
        return this.fechaBaja == null;
    }
}
