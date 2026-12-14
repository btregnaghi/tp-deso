import styles from "./PreguntaCuestionario.module.css";

export default function PreguntaCuestionario({ pregunta, seleccionadas, onCambiar }) {

    function tocarOpcion(idOpcion) {
        if (!pregunta.esMultiple) {
            onCambiar([idOpcion]);
        } else {
            if (seleccionadas.includes(idOpcion)) {
                onCambiar(seleccionadas.filter((id) => id !== idOpcion));
            } else {
                onCambiar([...seleccionadas, idOpcion]);
            }
        }
    }

    return (
        <fieldset className={styles.pregunta}>
            <legend className={styles.texto}>{pregunta.texto}</legend>

            {pregunta.esMultiple && (
                <p className={styles.ayuda}>Podés marcar más de una opción.</p>
            )}

            <div className={styles.opciones}>
                {pregunta.itemsOpcion.map((opcion) => (
                    <label key={opcion.id} className={styles.opcion}>
                        <input
                            type={pregunta.esMultiple ? "checkbox" : "radio"}
                            name={`pregunta-${pregunta.id}`}
                            checked={seleccionadas.includes(opcion.id)}
                            onChange={() => tocarOpcion(opcion.id)}
                        />
                        {opcion.texto}
                    </label>
                ))}
            </div>
        </fieldset>
    );
}