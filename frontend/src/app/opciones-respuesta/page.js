
"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";

import CampoFormulario from "../../components/CampoFormulario";
import VentanaModal from "../../components/VentanaModal";

import styles from "./opciones-respuesta.module.css";
import { fetchApi } from "../../lib/auth";

export default function GestionarOpcionesRespuesta() {

    const router = useRouter();

    // ==========================================
    // CU024 - ESTADOS DE BÚSQUEDA
    // ==========================================

    const [nombre, setNombre] = useState("");

    const [opcionesRespuesta, setOpcionesRespuesta] = useState([]);

    const [opcionSeleccionada, setOpcionSeleccionada] = useState(null);

    const [busquedaRealizada, setBusquedaRealizada] = useState(false);

    const [buscando, setBuscando] = useState(false);

    // ==========================================
    // VENTANAS MODALES
    // ==========================================

    const [ventana, setVentana] = useState(null);

    function mostrarMensaje(mensaje, tipo = "advertencia") {

        setVentana({
            mensaje,
            tipo
        });

    }

    function cerrarMensaje() {

        setVentana(null);

    }

    // ==========================================
    // CU024 - BUSCAR OPCIONES DE RESPUESTA
    // ==========================================

    async function buscarOpciones(evento) {

        evento.preventDefault();

        if (buscando) {
            return;
        }

        setBuscando(true);
        setOpcionSeleccionada(null);
        setBusquedaRealizada(false);
        setOpcionesRespuesta([]);

        try {

            const parametros = new URLSearchParams();

            if (nombre.trim() !== "") {

                parametros.set("nombre", nombre.trim());

            }

            const consulta = parametros.toString();

            const url = consulta
                ? `/api/opciones-respuesta?${consulta}`
                : "/api/opciones-respuesta";

            const respuesta = await fetchApi(url, {
                method: "GET",
                cache: "no-store"
            });

            if (!respuesta.ok) {

                const error = await respuesta.json().catch(() => null);

                throw new Error(
                    error?.mensaje ||
                    "No se pudieron recuperar las opciones de respuestas."
                );

            }

            const datos = await respuesta.json();

            setOpcionesRespuesta(datos);
            setBusquedaRealizada(true);

        } catch (error) {

            mostrarMensaje(
                error.message ||
                "Ocurrió un error al realizar la búsqueda.",
                "error"
            );

        } finally {

            setBuscando(false);

        }

    }

    // ==========================================
    // SELECCIÓN DE UNA OPCIÓN DE RESPUESTA
    // ==========================================

    function seleccionarOpcion(id) {

        setOpcionSeleccionada(id);

    }

    // ==========================================
    // CU029 - DAR DE ALTA OPCIÓN DE RESPUESTA
    // ==========================================

    function nuevaOpcion() {

        router.push("/opciones-respuesta/alta");

    }

    // ==========================================
    // CU030 - MODIFICAR OPCIÓN DE RESPUESTA
    // ==========================================

    function modificarOpcion() {

        mostrarMensaje(
            "CU030 pendiente de implementación."
        );

    }

    // ==========================================
    // CU031 - ELIMINAR OPCIÓN DE RESPUESTA
    // ==========================================

    function eliminarOpcion() {

        mostrarMensaje(
            "CU031 pendiente de implementación."
        );

    }

    // ==========================================
    // SALIR DE LA PANTALLA
    // ==========================================

    function salir() {

        router.push("/consultor");

    }

    // ==========================================
    // INTERFAZ DE USUARIO
    // ==========================================

    return (

        <div className={styles.pagina}>

            {/* ENCABEZADO */}

            <header className={styles.encabezado}>

                <div className={styles.logo}>

                    Capit@l Humano

                </div>

                <nav className={styles.navegacion}>

                    <Link href="/consultor">
                        Inicio
                    </Link>

                    <Link href="/opciones-respuesta">
                        Opciones de respuestas
                    </Link>

                    <span className={styles.consultor}>
                        Consultor
                    </span>

                </nav>

            </header>

            {/* CONTENIDO PRINCIPAL */}

            <main className={styles.contenido}>

                <h1>
                    Gestionar opciones de respuestas
                </h1>

                {/* FORMULARIO DE BÚSQUEDA */}

                <form
                    className={styles.formulario}
                    onSubmit={buscarOpciones}
                >

                    <div className={styles.campoFiltro}>

                        <CampoFormulario
                            id="nombre"
                            etiqueta="Nombre:"
                            valor={nombre}
                            maxLength={255}
                            onChange={(evento) =>
                                setNombre(
                                    evento.target.value.toUpperCase()
                                )
                            }
                        />

                    </div>

                    <div className={styles.botonesBusqueda}>

                        <button
                            type="submit"
                            disabled={buscando}
                        >

                            {buscando ? "Buscando..." : "Buscar"}

                        </button>

                    </div>

                </form>

                {/* GRILLA DE RESULTADOS */}

                <section
                    className={styles.resultados}
                    aria-label="Resultados de búsqueda"
                    aria-busy={buscando}
                >

                    <div className={styles.contenedorTabla}>

                        <table className={styles.tabla}>

                            <thead>

                                <tr>

                                    <th
                                        scope="col"
                                        className={styles.columnaSeleccion}
                                        aria-label="Selección"
                                    />

                                    <th
                                        scope="col"
                                        className={styles.columnaNombre}
                                    >
                                        Nombre
                                    </th>

                                    <th scope="col">
                                        Descripción
                                    </th>

                                </tr>

                            </thead>

                            <tbody>

                                {opcionesRespuesta.map((opcion) => (

                                    <tr
                                        key={opcion.id}
                                        className={
                                            opcionSeleccionada === opcion.id
                                                ? styles.filaSeleccionada
                                                : ""
                                        }
                                        onClick={() =>
                                            seleccionarOpcion(opcion.id)
                                        }
                                    >

                                        <td className={styles.columnaSeleccion}>

                                            <input
                                                type="radio"
                                                name="opcionSeleccionada"
                                                value={opcion.id}
                                                checked={
                                                    opcionSeleccionada === opcion.id
                                                }
                                                onChange={() =>
                                                    seleccionarOpcion(opcion.id)
                                                }
                                                aria-label={
                                                    `Seleccionar ${opcion.nombre}`
                                                }
                                            />

                                        </td>

                                        <td>
                                            {opcion.nombre}
                                        </td>

                                        <td>
                                            {opcion.descripcion}
                                        </td>

                                    </tr>

                                ))}

                                {opcionesRespuesta.length === 0 && (

                                    <tr className={styles.filaVacia}>

                                        <td colSpan={3}>

                                            {buscando
                                                ? "Buscando opciones de respuestas..."
                                                : busquedaRealizada
                                                    ? "No se encontraron opciones de respuestas."
                                                    : ""
                                            }

                                        </td>

                                    </tr>

                                )}

                            </tbody>

                        </table>

                    </div>

                    {busquedaRealizada &&
                        opcionesRespuesta.length > 0 && (

                        <p
                            className={styles.cantidadResultados}
                            role="status"
                        >

                            Resultados encontrados: {opcionesRespuesta.length}

                        </p>

                    )}

                </section>

                {/* BOTONES DE GESTIÓN */}

                <div className={styles.botonesGestion}>

                    <button
                        type="button"
                        onClick={nuevaOpcion}
                    >
                        Nuevo
                    </button>

                    <button
                        type="button"
                        onClick={modificarOpcion}
                    >
                        Modificar
                    </button>

                    <button
                        type="button"
                        onClick={eliminarOpcion}
                    >
                        Eliminar
                    </button>

                    <button
                        type="button"
                        onClick={salir}
                    >
                        Salir
                    </button>

                </div>

            </main>

            {/* VENTANA MODAL */}

            <VentanaModal
                abierta={ventana !== null}
                tipo={ventana?.tipo || "advertencia"}
                mensaje={ventana?.mensaje || ""}
                onCerrar={cerrarMensaje}
            />

        </div>

    );

}
