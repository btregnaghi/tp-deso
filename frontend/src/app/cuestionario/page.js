"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";

import Encabezado from "../../components/Encabezado";
import { cerrarSesionBackend, obtenerSesion } from "../../lib/auth";

import styles from "./cuestionario.module.css";

export default function CuestionarioCandidatoPage() {

    const router = useRouter();
    const [sesion, setSesion] = useState(null);
    const [cargado, setCargado] = useState(false);

    useEffect(() => {
        const sesionActual = obtenerSesion();
        if (sesionActual && sesionActual.tipoAcceso === "CANDIDATO") {
            setSesion(sesionActual);
        }
        setCargado(true);
    }, []);

    async function cerrarSesion() {
        await cerrarSesionBackend();
        router.replace("/");
    }

    return (
        <div className={styles.pagina}>
            <Encabezado
                rol={sesion ? `Candidato · ${sesion.nombreCompleto}` : "Candidato"}
                mostrarInicio={false}
                onCerrarSesion={sesion ? cerrarSesion : null}
            />

            <main className={styles.contenido}>
                {!cargado ? (
                    <p className={styles.cargando}>Cargando sesión...</p>
                ) : !sesion ? (
                    <section className={styles.tarjeta}>
                        <h1>Sesión no iniciada</h1>
                        <p>
                            Debe autenticarse con su documento y clave de acceso
                            para acceder a su cuestionario.
                        </p>
                        <Link href="/login/candidato" className={styles.botonPrimario}>
                            Ir al acceso de candidato
                        </Link>
                    </section>
                ) : (
                    <section className={styles.tarjeta}>
                        <span className={styles.etiquetaEstado}>
                            Estado: {sesion.estadoCuestionario}
                        </span>
                        <h1>Cuestionario asignado</h1>
                        <p className={styles.subtitulo}>
                            Autenticación completada correctamente (CU001).
                        </p>

                        <dl className={styles.detalles}>
                            <div>
                                <dt>Candidato</dt>
                                <dd>{sesion.nombreCompleto} (N° {sesion.nroCandidato})</dd>
                            </div>
                            <div>
                                <dt>Puesto / Función</dt>
                                <dd>{sesion.puestoNombre}</dd>
                            </div>
                            <div>
                                <dt>Empresa</dt>
                                <dd>{sesion.empresaNombre}</dd>
                            </div>
                            <div>
                                <dt>Identificador de cuestionario</dt>
                                <dd>#{sesion.cuestionarioId}</dd>
                            </div>
                        </dl>

                        <div className={styles.aviso}>
                            El caso de uso <strong>CU026 – Completar cuestionario</strong>{" "}
                            se integrará en esta vista para responder las preguntas por bloques.
                        </div>

                        <div className={styles.acciones}>
                            <button
                                type="button"
                                className={styles.botonSecundario}
                                onClick={cerrarSesion}
                            >
                                Cerrar sesión
                            </button>
                        </div>
                    </section>
                )}
            </main>

            <footer className={styles.piePagina}>
                Capit@l Humano — Gestión de evaluaciones de perfiles
            </footer>
        </div>
    );
}
