
"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../components/Encabezado";
import TarjetaModulo from "../../components/TarjetaModulo";
import VentanaModal from "../../components/VentanaModal";
import { cerrarSesionBackend, obtenerSesion } from "../../lib/auth";

import styles from "./consultor.module.css";


// ==========================================
// ICONOS DE LAS OPERACIONES
// ==========================================

function IconoModulo({ tipo }) {

    const iconos = {

        candidatos: (
            <>
                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                <circle cx="9" cy="7" r="4" />
                <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
                <path d="M16 3.13a4 4 0 0 1 0 7.75" />
            </>
        ),

        puestos: (
            <>
                <rect x="3" y="7" width="18" height="14" rx="2" />
                <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
                <path d="M3 13h18" />
                <path d="M10 13v2h4v-2" />
            </>
        ),

        competencias: (
            <>
                <circle cx="12" cy="8" r="6" />
                <path d="m8 13-2 8 6-3 6 3-2-8" />
            </>
        ),

        factores: (
            <>
                <path d="m12 2 10 5-10 5L2 7Z" />
                <path d="m2 12 10 5 10-5" />
                <path d="m2 17 10 5 10-5" />
            </>
        ),

        preguntas: (
            <>
                <rect x="5" y="4" width="14" height="18" rx="2" />
                <rect x="9" y="2" width="6" height="4" rx="1" />
                <path d="M9 10h6" />
                <path d="M9 14h6" />
                <path d="M9 18h6" />
            </>
        ),

        respuestas: (
            <>
                <path d="m3 6 2 2 4-4" />
                <path d="M12 6h9" />
                <path d="m3 12 2 2 4-4" />
                <path d="M12 12h9" />
                <path d="m3 18 2 2 4-4" />
                <path d="M12 18h9" />
            </>
        ),

        evaluaciones: (
            <>
                <rect x="5" y="4" width="14" height="18" rx="2" />
                <rect x="9" y="2" width="6" height="4" rx="1" />
                <path d="m9 14 2 2 4-4" />
            </>
        ),

        merito: (
            <>
                <path d="M8 21h8" />
                <path d="M12 17v4" />
                <path d="M7 3h10v8a5 5 0 0 1-10 0Z" />
                <path d="M7 5H3v3a4 4 0 0 0 4 4" />
                <path d="M17 5h4v3a4 4 0 0 1-4 4" />
            </>
        )

    };

    return (

        <svg
            width="26"
            height="26"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.5"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >

            {iconos[tipo]}

        </svg>

    );
}


// ==========================================
// CONFIGURACIÓN DE LAS OPERACIONES
// ==========================================

const gruposModulos = [

    {
        titulo: "Administración general",

        modulos: [

            {
                codigo: "CU006",
                titulo: "Importar candidatos",
                descripcion: "Incorpore nuevos candidatos al sistema.",
                icono: "candidatos",
                ruta: "/candidatos/importar"
            },

            {
                codigo: "CU009",
                titulo: "Dar de alta puesto",
                descripcion: "Registre puestos de trabajo y sus requerimientos.",
                icono: "puestos",
                ruta: "/puestos"
            },

            {
                codigo: "CU013",
                titulo: "Dar de alta competencia",
                descripcion: "Registre nuevas competencias laborales.",
                icono: "competencias",
                ruta: "/competencias"
            },

            {
                codigo: "CU017",
                titulo: "Dar de alta factor",
                descripcion: "Defina nuevos factores de evaluación.",
                icono: "factores",
                ruta: "/factores"
            }

        ]

    },

    {
        titulo: "Gestión de cuestionarios",

        modulos: [

            {
                codigo: "CU020",
                titulo: "Gestionar preguntas",
                descripcion: "Consulte y administre las preguntas del sistema.",
                icono: "preguntas",
                ruta: "/preguntas"
            },

            {
                codigo: "CU024",
                titulo: "Opciones de respuestas",
                descripcion: "Consulte y administre los conjuntos de respuestas.",
                icono: "respuestas",
                ruta: "/opciones-respuesta"
            }

        ]

    },

    {
        titulo: "Evaluaciones y resultados",

        modulos: [

            {
                codigo: "CU025",
                titulo: "Evaluar candidatos",
                descripcion: "Organice las evaluaciones de los candidatos.",
                icono: "evaluaciones",
                ruta: "/evaluaciones"
            },

            {
                codigo: "CU028",
                titulo: "Emitir orden de mérito",
                descripcion: "Obtenga el orden de mérito de los candidatos evaluados.",
                icono: "merito",
                ruta: "/orden-merito"
            }

        ]

    }

];


// ==========================================
// PÁGINA PRINCIPAL DEL CONSULTOR
// ==========================================

export default function PanelConsultor() {

    const router = useRouter();

    const [moduloPendiente, setModuloPendiente] =
        useState(null);

    const [etiquetaRol, setEtiquetaRol] =
        useState("Consultor");

    useEffect(() => {
        const sesion = obtenerSesion();
        if (sesion && sesion.tipoAcceso === "CONSULTOR" && sesion.usuario) {
            setEtiquetaRol(`Consultor · ${sesion.usuario}`);
        }
    }, []);


    // ==========================================
    // NAVEGACIÓN ENTRE MÓDULOS
    // ==========================================

    function ingresarModulo(modulo) {

        if (modulo.ruta) {

            router.push(modulo.ruta);

        } else {

            setModuloPendiente(modulo);

        }

    }

    function cerrarModal() {

        setModuloPendiente(null);

    }


    // ==========================================
    // CIERRE DE SESIÓN
    // ==========================================

    async function cerrarSesion() {

        await cerrarSesionBackend();

        router.replace("/");

    }


    // ==========================================
    // INTERFAZ DEL CONSULTOR
    // ==========================================

    return (

        <div className={styles.pagina}>

            <Encabezado
                rol={etiquetaRol}
                mostrarInicio={false}
                onCerrarSesion={cerrarSesion}
            />

            <main className={styles.contenido}>

                {/* PRESENTACIÓN DEL PANEL */}

                <section className={styles.presentacion}>

                    <h1>Panel del consultor</h1>

                    <p>
                        Seleccione la operación que desea realizar.
                    </p>

                </section>


                {/* GRUPOS DE OPERACIONES */}

                {gruposModulos.map((grupo) => (

                    <section
                        key={grupo.titulo}
                        className={styles.grupo}
                    >

                        <h2 className={styles.tituloGrupo}>

                            {grupo.titulo}

                        </h2>

                        <div className={styles.modulos}>

                            {grupo.modulos.map((modulo) => (

                                <TarjetaModulo
                                    key={modulo.codigo}
                                    titulo={modulo.titulo}
                                    descripcion={modulo.descripcion}
                                    icono={
                                        <IconoModulo
                                            tipo={modulo.icono}
                                        />
                                    }
                                    onIngresar={() =>
                                        ingresarModulo(modulo)
                                    }
                                />

                            ))}

                        </div>

                    </section>

                ))}

            </main>


            {/* PIE DE PÁGINA */}

            <footer className={styles.piePagina}>

                Capit@l Humano — Gestión de evaluaciones de perfiles

            </footer>


            {/* ADVERTENCIA DE FUNCIONALIDAD PENDIENTE */}

            <VentanaModal
                abierta={moduloPendiente !== null}
                tipo="advertencia"
                titulo="Funcionalidad pendiente"
                mensaje={
                    moduloPendiente
                        ? `El caso de uso ${moduloPendiente.codigo} - ${moduloPendiente.titulo} aún no ha sido implementado.`
                        : ""
                }
                onCerrar={cerrarModal}
            />

        </div>

    );
}
