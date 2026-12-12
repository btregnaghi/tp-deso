
import Link from "next/link";

import styles from "./Encabezado.module.css";


export default function Encabezado({
    rol = "",
    rutaInicio = "/",
    mostrarInicio = true,
    enlaces = [],
    onCerrarSesion = null
}) {

    return (

        <header className={styles.encabezado}>

            {/* IDENTIDAD DEL SISTEMA */}

            <div className={styles.logo}>

                Capit@l Humano

                <span>
                    Gestión de evaluaciones de perfiles
                </span>

            </div>


            {/* NAVEGACIÓN PRINCIPAL */}

            <nav
                className={styles.navegacion}
                aria-label="Navegación principal"
            >

                {/* ENLACE DE INICIO */}

                {mostrarInicio && (

                    <Link href={rutaInicio}>

                        Inicio

                    </Link>

                )}


                {/* ENLACES ADICIONALES */}

                {enlaces.map((enlace) => (

                    <Link
                        key={enlace.ruta}
                        href={enlace.ruta}
                    >

                        {enlace.texto}

                    </Link>

                ))}


                {/* IDENTIFICACIÓN DEL ROL */}

                {rol && (

                    <span className={styles.rol}>

                        {rol}

                    </span>

                )}


                {/* CIERRE DE SESIÓN */}

                {onCerrarSesion && (

                    <button
                        type="button"
                        className={styles.cerrarSesion}
                        onClick={onCerrarSesion}
                    >

                        <svg
                            width="18"
                            height="18"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="1.8"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            aria-hidden="true"
                        >

                            <path d="M10 17l5-5-5-5" />

                            <path d="M15 12H3" />

                            <path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4" />

                        </svg>

                        Cerrar sesión

                    </button>

                )}

            </nav>

        </header>

    );
}
