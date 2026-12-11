import FormularioPregunta from "../../../../components/FormularioPregunta";

export default async function ModificarPreguntaPage({ params }) {

    const { id } = await params;

    return (
        <FormularioPregunta
            modo="modificacion"
            idPregunta={id}
        />
    );
}