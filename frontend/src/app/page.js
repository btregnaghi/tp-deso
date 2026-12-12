
import Link from "next/link";
import Encabezado from "../components/Encabezado";
import styles from "./page.module.css";

export default function Home() {

    return (

        <div className={styles.pagina}>

            <Encabezado mostrarInicio={false} />

            <main className={styles.contenido}>

                {/* PRESENTACIÓN DEL SISTEMA */}

                <section className={styles.presentacion}>

                    <h1>
                        Bienvenido a Capit@l Humano
                    </h1>

                    <p>
                        Sistema de gestión de evaluaciones de perfiles
                    </p>

                    <p className={styles.indicacion}>
                        Seleccione su perfil para ingresar al sistema.
                    </p>

                </section>

                {/* PERFILES DE ACCESO */}

                <section
                    className={styles.perfiles}
                    aria-label="Perfiles de acceso"
                >

                    {/* ACCESO DEL CONSULTOR */}

                    <article className={styles.tarjeta}>

                        <div className={styles.icono}>

                            <svg
                                width="42"
                                height="42"
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="1.5"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                                aria-hidden="true"
                            >

                                <rect
                                    x="3"
                                    y="7"
                                    width="18"
                                    height="14"
                                    rx="2"
                                />

                                <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />

                                <path d="M3 13h18" />

                                <path d="M10 13v2h4v-2" />

                            </svg>

                        </div>

                        <h2>Consultor</h2>

                        <p>
                            Gestione candidatos, puestos, competencias,
                            preguntas y evaluaciones.
                        </p>

                        <Link
                            href="/login/consultor"
                            className={styles.boton}
                            aria-label="Ingresar como consultor"
                        >
                            Ingresar
                        </Link>

                    </article>

                    {/* ACCESO DEL CANDIDATO */}

                    <article className={styles.tarjeta}>

                        <div className={styles.icono}>

                            <svg
                                width="42"
                                height="42"
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="1.5"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                                aria-hidden="true"
                            >

                                <circle
                                    cx="12"
                                    cy="8"
                                    r="4"
                                />

                                <path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2" />

                            </svg>

                        </div>

                        <h2>Candidato</h2>

                        <p>
                            Acceda a su cuestionario y complete
                            la evaluación asignada.
                        </p>

                        <Link
                            href="/login/candidato"
                            className={styles.boton}
                            aria-label="Ingresar como candidato"
                        >
                            Ingresar
                        </Link>

                    </article>

                </section>

            </main>

            {/* PIE DE PÁGINA */}

            <footer className={styles.piePagina}>

                Capit@l Humano — Gestión de evaluaciones de perfiles

            </footer>

        </div>

    );
}
