
"use client";

import styles from "./TarjetaModulo.module.css";

export default function TarjetaModulo({
    titulo,
    descripcion,
    icono,
    onIngresar
}) {

    return (

        <button
            type="button"
            className={styles.tarjeta}
            onClick={onIngresar}
            aria-label={`Ingresar a ${titulo}`}
        >

            {/* ICONO Y ACCESO AL MÓDULO */}

            <span className={styles.encabezado}>

                <span
                    className={styles.icono}
                    aria-hidden="true"
                >

                    {icono}

                </span>

                <svg
                    className={styles.flecha}
                    width="20"
                    height="20"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.8"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    aria-hidden="true"
                >

                    <path d="m9 18 6-6-6-6" />

                </svg>

            </span>


            {/* NOMBRE DEL MÓDULO */}

            <span className={styles.titulo}>

                {titulo}

            </span>


            {/* DESCRIPCIÓN DE LA OPERACIÓN */}

            <span className={styles.descripcion}>

                {descripcion}

            </span>

        </button>

    );
}
