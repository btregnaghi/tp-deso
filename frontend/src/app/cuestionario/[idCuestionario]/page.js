"use client";

import { useState } from "react";
import { useParams } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import VentanaModal from "../../../components/VentanaModal";
import PreguntaCuestionario from "../../../components/PreguntaCuestionario";
import Temporizador from "../../../components/Temporizador";

// CU026: Completar cuestionario
export default function CompletarCuestionario() {

    const { idCuestionario } = useParams();

    const [inicio, setInicio] = useState(null);             // respuesta de /iniciar
    const [numeroBloque, setNumeroBloque] = useState(null); // bloque que se está mostrando
    const [bloque, setBloque] = useState(null);             // respuesta del GET del bloque
    const [respuestas, setRespuestas] = useState({});       // { idPregunta: [idsOpcion] }, mismo formato que el POST
    const [finalizado, setFinalizado] = useState(false);
    const [error, setError] = useState("");                 // errores del back
    const [aviso, setAviso] = useState("");                 // advertencias de validación

    async function comenzar() {
        const respuesta = await fetch(`/api/cuestionarios/${idCuestionario}/iniciar`, {
            method: "POST"
        });
        const datos = await respuesta.json();

        if (!respuesta.ok) {
            setError(datos.mensaje);
            return;
        }

        setInicio(datos);
        setNumeroBloque(datos.bloqueActual);
        await cargarBloque(datos.bloqueActual);
    }

    async function cargarBloque(numero) {
        const respuesta = await fetch(`/api/cuestionarios/${idCuestionario}/bloques/${numero}`);
        const datos = await respuesta.json();

        if (!respuesta.ok) {
            setError(datos.mensaje);
            return;
        }

        // Marca lo que el candidato ya había respondido en un ingreso anterior
        const iniciales = {};
        datos.itemsPregunta.forEach((pregunta) => {
            iniciales[pregunta.id] = pregunta.itemsOpcion
                .filter((opcion) => opcion.estaRespondida)
                .map((opcion) => opcion.id);
        });

        setRespuestas(iniciales);
        setBloque(datos);
    }

    async function siguiente() {
        if (!bloque.itemsPregunta.every((pregunta) => respuestas[pregunta.id].length > 0)) {
            setAviso("Por favor, responde todas las preguntas antes de avanzar.");
            return;
        }

        const respuesta = await fetch(`/api/cuestionarios/${idCuestionario}/bloques/${numeroBloque}/responder`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(respuestas)
        });

        // Si sale bien el back no devuelve body: el JSON se lee solo en el error
        if (!respuesta.ok) {
            const datos = await respuesta.json();
            setError(datos.mensaje);
            return;
        }

        if (numeroBloque < inicio.totalBloques) {
            setNumeroBloque(numeroBloque + 1);
            await cargarBloque(numeroBloque + 1);
        } else {
            setBloque(null);
            setFinalizado(true);
        }
    }

    async function tiempoAgotado() {
        await fetch(`/api/cuestionarios/${idCuestionario}/expirar`, { method: "POST" });

        setBloque(null);
        setAviso("¡Se acabó el tiempo! Tu evaluación será cerrada.");
    }

    return (
        <div>
            <Encabezado rol="Candidato" />

            <main>
                {inicio === null && (
                    <button type="button" onClick={comenzar}>Comenzar</button>
                )}

                {bloque !== null && (
                    <section>
                        <Temporizador
                            fechaInicio={inicio.fechaInicio}
                            duracionEnMinutos={inicio.duracionEnMinutos}
                            onAgotado={tiempoAgotado}
                        />

                        <h2>Bloque {numeroBloque} de {inicio.totalBloques}</h2>

                        {bloque.itemsPregunta.map((pregunta) => (
                            <PreguntaCuestionario
                                key={pregunta.id}
                                pregunta={pregunta}
                                seleccionadas={respuestas[pregunta.id]}
                                onCambiar={(nuevaLista) =>
                                    setRespuestas({ ...respuestas, [pregunta.id]: nuevaLista })
                                }
                            />
                        ))}

                        <button type="button" onClick={siguiente}>
                            {numeroBloque < inicio.totalBloques ? "Siguiente" : "Finalizar"}
                        </button>
                    </section>
                )}

                {finalizado && <p>¡Evaluación finalizada con éxito!</p>}
            </main>

            <VentanaModal
                abierta={error !== ""}
                tipo="error"
                titulo="Error"
                mensaje={error}
                onCerrar={() => setError("")}
            />

            <VentanaModal
                abierta={aviso !== ""}
                tipo="advertencia"
                titulo="Faltan respuestas"
                mensaje={aviso}
                onCerrar={() => setAviso("")}
            />
        </div>
    );
}
