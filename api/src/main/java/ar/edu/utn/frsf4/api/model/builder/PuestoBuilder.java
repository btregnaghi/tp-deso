package ar.edu.utn.frsf4.api.model.builder;

import ar.edu.utn.frsf4.api.model.CaracteristicaPuesto;
import ar.edu.utn.frsf4.api.model.Competencia;
import ar.edu.utn.frsf4.api.model.Empresa;
import ar.edu.utn.frsf4.api.model.Puesto;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Patrón creacional Builder (GoF) para construir el agregado {@link Puesto}
 * junto con sus {@link CaracteristicaPuesto}, garantizando consistencia
 * bidireccional, normalización de literales y ausencia de competencias duplicadas.
 */
public class PuestoBuilder {

    public static final int PONDERACION_MINIMA = 0;
    public static final int PONDERACION_MAXIMA = 10;

    private String codigo;
    private String nombre;
    private String descripcion;
    private Empresa empresa;
    private final Map<Long, CaracteristicaDefinida> caracteristicasPorCompetencia = new LinkedHashMap<>();

    public PuestoBuilder codigo(String codigo) {
        this.codigo = normalizarLiteral(codigo);
        return this;
    }

    public PuestoBuilder nombre(String nombre) {
        this.nombre = normalizarLiteral(nombre);
        return this;
    }

    public PuestoBuilder descripcion(String descripcion) {
        this.descripcion = normalizarLiteral(descripcion);
        return this;
    }

    public PuestoBuilder empresa(Empresa empresa) {
        this.empresa = empresa;
        return this;
    }

    /**
     * Agrega una competencia y su ponderación requerida (0 a 10), rechazando duplicados.
     */
    public PuestoBuilder agregarCaracteristica(Competencia competencia, Integer ponderacion) {
        if (competencia == null) {
            throw new IllegalArgumentException("Cada característica debe indicar una competencia.");
        }
        if (ponderacion == null || ponderacion < PONDERACION_MINIMA || ponderacion > PONDERACION_MAXIMA) {
            throw new IllegalArgumentException(
                    "La ponderación debe estar entre " + PONDERACION_MINIMA + " y " + PONDERACION_MAXIMA + "."
            );
        }

        Long claveCompetencia = competencia.getId();
        if (claveCompetencia != null && caracteristicasPorCompetencia.containsKey(claveCompetencia)) {
            throw new IllegalArgumentException(
                    "La competencia \"" + competencia.getNombre() + "\" solo puede asociarse una vez por puesto."
            );
        }

        boolean duplicadaPorReferencia = caracteristicasPorCompetencia.values()
                .stream()
                .anyMatch(item -> item.competencia().equals(competencia));
        if (duplicadaPorReferencia) {
            throw new IllegalArgumentException(
                    "La competencia \"" + competencia.getNombre() + "\" solo puede asociarse una vez por puesto."
            );
        }

        Long claveMapa = claveCompetencia != null
                ? claveCompetencia
                : -1L - caracteristicasPorCompetencia.size();
        caracteristicasPorCompetencia.put(claveMapa, new CaracteristicaDefinida(competencia, ponderacion));
        return this;
    }

    /**
     * Valida las invariantes estructurales y retorna un {@link Puesto} consistente listo para persistir.
     */
    public Puesto build() {
        if (esBlanco(codigo) || esBlanco(nombre) || esBlanco(descripcion) || empresa == null) {
            throw new IllegalStateException(
                    "Código, nombre, descripción y empresa son obligatorios para construir un puesto."
            );
        }
        if (caracteristicasPorCompetencia.isEmpty()) {
            throw new IllegalStateException(
                    "Un puesto debe poseer al menos una competencia asociada."
            );
        }

        Puesto puesto = new Puesto(codigo, nombre, descripcion, empresa);
        for (CaracteristicaDefinida item : caracteristicasPorCompetencia.values()) {
            CaracteristicaPuesto caracteristica = new CaracteristicaPuesto(
                    item.ponderacion(),
                    puesto,
                    item.competencia()
            );
            puesto.agregarCaracteristica(caracteristica);
        }
        return puesto;
    }

    private String normalizarLiteral(String valor) {
        return valor == null ? null : valor.trim().toUpperCase(Locale.ROOT);
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private record CaracteristicaDefinida(Competencia competencia, Integer ponderacion) {
    }
}
