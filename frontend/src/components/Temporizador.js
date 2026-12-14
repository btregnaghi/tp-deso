"use client";

import { useEffect, useState } from "react";

import styles from "./Temporizador.module.css";

export default function Temporizador({ fechaInicio, duracionEnMinutos, onAgotado }) {

    // momento en que se termina el tiempo, en milisegundos
    const fin = new Date(fechaInicio).getTime() + duracionEnMinutos * 60 * 1000;

    const [restante, setRestante] = useState(() => fin - Date.now());

    useEffect(() => {
        const intervalo = setInterval(() => {
            const quedan = fin - Date.now();
            setRestante(quedan);

            if (quedan <= 0) {
                clearInterval(intervalo);   // se frena así onAgotado se llama una sola vez
                onAgotado();
            }
        }, 1000);

        return () => clearInterval(intervalo);
    }, [fin, onAgotado]);

    const totalSegundos = Math.max(0, Math.floor(restante / 1000));
    const minutos = Math.floor(totalSegundos / 60);
    const segundos = totalSegundos % 60;

    const clases = minutos < 5
        ? `${styles.temporizador} ${styles.pocoTiempo}`
        : styles.temporizador;

    return (
        <p className={clases}>
            Tiempo restante
            <span className={styles.tiempo}>
                {minutos}:{String(segundos).padStart(2, "0")}
            </span>
        </p>
    );
}