package ar.edu.utn.frsf4.api.model;

import ar.edu.utn.frsf4.api.model.enums.TipoCompetencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
public class Competencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoCompetencia tipo;

    // null mientras la competencia está activa (baja lógica)
    private LocalDate fechaBaja;

    /**
     * Crea una nueva competencia activa con todos sus datos obligatorios.
     */
    public Competencia(String codigo, String nombre, String descripcion, TipoCompetencia tipo) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.tipo = tipo;
        this.fechaBaja = null;
    }

    /**
     * Indica si la competencia no posee baja lógica registrada.
     */
    public boolean estaActiva() {
        return this.fechaBaja == null;
    }
}
