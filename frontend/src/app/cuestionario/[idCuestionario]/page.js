"use client";

import { useState } from "react";
import { useParams } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import VentanaModal from "../../../components/VentanaModal";
import PreguntaCuestionario from "../../../components/PreguntaCuestionario";
import Temporizador from "../../../components/Temporizador";

import styles from "./completar.module.css";
import { fetchApi } from "../../../lib/auth";

// CU026: Completar cuestionario
export default function CompletarCuestionario() {

    const { idCuestionario } = useParams();

    const [inicio, setInicio] = useState(null);             // respuesta de /iniciar
    const [numeroBloque, setNumeroBloque] = useState(null); // bloque que se está mostrando
    const [bloque, setBloque] = useState(null);             // respuesta del GET del bloque
    const [respuestas, setRespuestas] = useState({});       // { idPregunta: [idsOpcion] }, mismo formato que el POST
    const [finalizado, setFinalizado] = useState(false);
    const [agotado, setAgotado] = useState(false);          // se cerró por tiempo
    const [error, setError] = useState("");                 // errores del back
    const [aviso, setAviso] = useState("");                 // advertencias de validación

    async function comenzar() {
        const respuesta = await fetchApi(`/api/cuestionarios/${idCuestionario}/iniciar`, {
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
        const respuesta = await fetchApi(`/api/cuestionarios/${idCuestionario}/bloques/${numero}`);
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

        const respuesta = await fetchApi(`/api/cuestionarios/${idCuestionario}/bloques/${numeroBloque}/responder`, {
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
        await fetchApi(`/api/cuestionarios/${idCuestionario}/expirar`, { method: "POST" });

        setBloque(null);
        setAgotado(true);
        setAviso("¡Se acabó el tiempo! Tu evaluación será cerrada.");
    }

    return (
        <div className={styles.pagina}>
            <Encabezado rol="Candidato" mostrarInicio={false} />

            <main className={styles.contenido}>
                <section className={styles.tarjeta}>

                    {inicio === null && (
                        <>
                            <h1>Completar cuestionario</h1>
                            <p className={styles.subtitulo}>
                                Al comenzar se inicia el tiempo de la evaluación. Las preguntas
                                se muestran por bloques y para avanzar tenés que responder
                                todas las del bloque.
                            </p>
                            <div className={styles.acciones}>
                                <button type="button" className={styles.botonPrimario} onClick={comenzar}>
                                    Comenzar
                                </button>
                            </div>
                        </>
                    )}

                    {bloque !== null && (
                        <>
                            <div className={styles.cabeceraBloque}>
                                <h1>Bloque {numeroBloque} de {inicio.totalBloques}</h1>
                                <Temporizador
                                    fechaInicio={inicio.fechaInicio}
                                    duracionEnMinutos={inicio.duracionEnMinutos}
                                    onAgotado={tiempoAgotado}
                                />
                            </div>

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

                            <div className={styles.acciones}>
                                <button type="button" className={styles.botonPrimario} onClick={siguiente}>
                                    {numeroBloque < inicio.totalBloques ? "Siguiente" : "Finalizar"}
                                </button>
                            </div>
                        </>
                    )}

                    {finalizado && (
                        <>
                            <h1>¡Evaluación finalizada con éxito!</h1>
                            <p className={styles.subtitulo}>
                                Gracias por completar el cuestionario. Ya podés cerrar esta ventana.
                            </p>
                        </>
                    )}

                    {agotado && (
                        <>
                            <h1>Se acabó el tiempo</h1>
                            <p className={styles.subtitulo}>
                                Tu evaluación fue cerrada. Ya podés cerrar esta ventana.
                            </p>
                        </>
                    )}

                </section>
            </main>

            <footer className={styles.piePagina}>
                Capit@l Humano — Gestión de evaluaciones de perfiles
            </footer>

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
