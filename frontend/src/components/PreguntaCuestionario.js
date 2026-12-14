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
        <fieldset>
            <legend>{pregunta.texto}</legend>

            {pregunta.itemsOpcion.map((opcion) => (
                <label key={opcion.id}>
                    <input
                        type={pregunta.esMultiple ? "checkbox" : "radio"}
                        name={`pregunta-${pregunta.id}`}
                        checked={seleccionadas.includes(opcion.id)}
                        onChange={() => tocarOpcion(opcion.id)}
                    />
                    {opcion.texto}
                </label>
            ))}
        </fieldset>
    );
}