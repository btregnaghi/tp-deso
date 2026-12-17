
"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";

import VentanaModal from "../../../components/VentanaModal";

import styles from "../opciones-respuesta.module.css";
import stylesAlta from "./alta.module.css";
import { fetchApi } from "../../../lib/auth";

export default function AltaOpcionRespuesta() {

    const router = useRouter();

    const siguienteId = useRef(3);
    const nombreRef = useRef(null);

    // ==========================================
    // CU029 - ESTADOS DEL FORMULARIO
    // ==========================================

    const [nombre, setNombre] = useState("");
    const [descripcion, setDescripcion] = useState("");

    const [alternativas, setAlternativas] = useState([
        {
            id: 1,
            ordenVisualizacion: "1",
            descripcion: ""
        },
        {
            id: 2,
            ordenVisualizacion: "2",
            descripcion: ""
        }
    ]);

    const [erroresCampos, setErroresCampos] = useState({});
    const [erroresGenerales, setErroresGenerales] = useState([]);

    const [guardando, setGuardando] = useState(false);
    const [opcionCreada, setOpcionCreada] = useState(null);

    // ==========================================
    // NORMALIZACIÓN DE TEXTOS
    // ==========================================

    function normalizarTexto(texto) {

        return texto.trim().toUpperCase();

    }

    // ==========================================
    // LIMPIAR ERROR DE UN CAMPO
    // ==========================================

    function limpiarError(campo) {

        setErroresCampos((anteriores) => {

            const nuevosErrores = { ...anteriores };

            delete nuevosErrores[campo];

            return nuevosErrores;

        });

    }

    // ==========================================
    // MODIFICAR NOMBRE
    // ==========================================

    function modificarNombre(valor) {

        setNombre(valor.toUpperCase());

        limpiarError("nombre");

    }

    // ==========================================
    // MODIFICAR DESCRIPCIÓN
    // ==========================================

    function modificarDescripcion(valor) {

        setDescripcion(valor.toUpperCase());

        limpiarError("descripcion");

    }

    // ==========================================
    // AGREGAR ALTERNATIVA
    // ==========================================

    function agregarAlternativa() {

        const id = siguienteId.current++;

        setAlternativas((anteriores) => [

            ...anteriores,

            {
                id,
                ordenVisualizacion: String(anteriores.length + 1),
                descripcion: ""
            }

        ]);

        limpiarError("alternativas");
        limpiarError("ordenes");

    }

    // ==========================================
    // ELIMINAR ALTERNATIVA
    // ==========================================

    function eliminarAlternativa(id) {

        if (alternativas.length <= 2) {
            return;
        }

        const nuevasAlternativas = alternativas
            .filter((alternativa) => alternativa.id !== id)
            .map((alternativa, indice) => ({

                ...alternativa,

                ordenVisualizacion: String(indice + 1)

            }));

        setAlternativas(nuevasAlternativas);

        setErroresCampos((anteriores) => {

            const nuevosErrores = { ...anteriores };

            delete nuevosErrores[`orden_${id}`];
            delete nuevosErrores[`descripcion_${id}`];

            delete nuevosErrores.ordenes;
            delete nuevosErrores.alternativas;

            // Los órdenes se reorganizaron automáticamente.

            nuevasAlternativas.forEach((alternativa) => {

                delete nuevosErrores[`orden_${alternativa.id}`];

                const texto = normalizarTexto(
                    alternativa.descripcion
                );

                const cantidadCoincidencias =
                    nuevasAlternativas.filter((otra) =>

                        normalizarTexto(otra.descripcion) === texto

                    ).length;

                if (
                    nuevosErrores[`descripcion_${alternativa.id}`] ===
                        "La descripción se encuentra repetida." &&
                    cantidadCoincidencias < 2
                ) {

                    delete nuevosErrores[
                        `descripcion_${alternativa.id}`
                    ];

                }

            });

            return nuevosErrores;

        });

    }

    // ==========================================
    // MODIFICAR ALTERNATIVA
    // ==========================================

    function modificarAlternativa(id, campo, valor) {

        const nuevasAlternativas = alternativas.map((alternativa) =>

            alternativa.id === id

                ? {
                    ...alternativa,

                    [campo]: campo === "descripcion"
                        ? valor.toUpperCase()
                        : valor
                }

                : alternativa

        );

        setAlternativas(nuevasAlternativas);

        setErroresCampos((anteriores) => {

            const nuevosErrores = { ...anteriores };

            if (campo === "ordenVisualizacion") {

                delete nuevosErrores[`orden_${id}`];
                delete nuevosErrores.ordenes;

                // Limpiar errores de duplicidad que
                // hayan quedado resueltos.

                nuevasAlternativas.forEach((alternativa) => {

                    const orden = Number(
                        alternativa.ordenVisualizacion
                    );

                    const cantidadCoincidencias =
                        nuevasAlternativas.filter((otra) =>

                            Number(otra.ordenVisualizacion) === orden

                        ).length;

                    if (
                        nuevosErrores[`orden_${alternativa.id}`] ===
                            "El orden de visualización se encuentra repetido." &&
                        cantidadCoincidencias < 2
                    ) {

                        delete nuevosErrores[
                            `orden_${alternativa.id}`
                        ];

                    }

                });

            } else {

                delete nuevosErrores[`descripcion_${id}`];

                nuevasAlternativas.forEach((alternativa) => {

                    const texto = normalizarTexto(
                        alternativa.descripcion
                    );

                    const cantidadCoincidencias =
                        nuevasAlternativas.filter((otra) =>

                            normalizarTexto(otra.descripcion) === texto

                        ).length;

                    if (
                        nuevosErrores[`descripcion_${alternativa.id}`] ===
                            "La descripción se encuentra repetida." &&
                        cantidadCoincidencias < 2
                    ) {

                        delete nuevosErrores[
                            `descripcion_${alternativa.id}`
                        ];

                    }

                });

            }

            return nuevosErrores;

        });

    }

    // ==========================================
    // VALIDAR DATOS DEL FORMULARIO
    // ==========================================

    function validarFormulario() {

        const errores = {};

        const nombreNormalizado = normalizarTexto(nombre);

        const descripcionNormalizada =
            normalizarTexto(descripcion);

        // VALIDAR NOMBRE

        if (nombreNormalizado === "") {

            errores.nombre = "El nombre es obligatorio.";

        } else if (nombreNormalizado.length > 255) {

            errores.nombre =
                "El nombre no puede superar los 255 caracteres.";

        }

        // VALIDAR DESCRIPCIÓN

        if (descripcionNormalizada === "") {

            errores.descripcion =
                "La descripción es obligatoria.";

        } else if (descripcionNormalizada.length > 500) {

            errores.descripcion =
                "La descripción no puede superar los 500 caracteres.";

        }

        // VALIDAR CANTIDAD DE ALTERNATIVAS

        if (alternativas.length < 2) {

            errores.alternativas =
                "Debe ingresar al menos dos alternativas.";

        }

        // VALIDAR CADA ALTERNATIVA

        alternativas.forEach((alternativa) => {

            const orden = alternativa.ordenVisualizacion;

            const texto = normalizarTexto(
                alternativa.descripcion
            );

            // VALIDAR ORDEN

            if (String(orden).trim() === "") {

                errores[`orden_${alternativa.id}`] =
                    "El orden es obligatorio.";

            } else if (
                !Number.isInteger(Number(orden)) ||
                Number(orden) <= 0
            ) {

                errores[`orden_${alternativa.id}`] =
                    "Debe ser un número entero mayor a cero.";

            }

            // VALIDAR DESCRIPCIÓN DE LA ALTERNATIVA

            if (texto === "") {

                errores[`descripcion_${alternativa.id}`] =
                    "La descripción es obligatoria.";

            } else if (texto.length > 500) {

                errores[`descripcion_${alternativa.id}`] =
                    "No puede superar los 500 caracteres.";

            }

        });

        // INFORMAR PRIMERO TODAS LAS OMISIONES

        if (Object.keys(errores).length > 0) {

            return errores;

        }

        // VALIDAR ÓRDENES REPETIDOS

        alternativas.forEach((alternativa) => {

            const orden = Number(
                alternativa.ordenVisualizacion
            );

            const cantidadCoincidencias =
                alternativas.filter((otra) =>

                    Number(otra.ordenVisualizacion) === orden

                ).length;

            if (cantidadCoincidencias > 1) {

                errores[`orden_${alternativa.id}`] =
                    "El orden de visualización se encuentra repetido.";

            }

        });

        // VALIDAR DESCRIPCIONES REPETIDAS

        alternativas.forEach((alternativa) => {

            const texto = normalizarTexto(
                alternativa.descripcion
            );

            const cantidadCoincidencias =
                alternativas.filter((otra) =>

                    normalizarTexto(otra.descripcion) === texto

                ).length;

            if (cantidadCoincidencias > 1) {

                errores[`descripcion_${alternativa.id}`] =
                    "La descripción se encuentra repetida.";

            }

        });

        // VALIDAR ÓRDENES CONSECUTIVOS

        const ordenes = new Set(

            alternativas.map((alternativa) =>

                Number(alternativa.ordenVisualizacion)

            )

        );

        const ordenesFaltantes = [];

        for (
            let orden = 1;
            orden <= alternativas.length;
            orden++
        ) {

            if (!ordenes.has(orden)) {

                ordenesFaltantes.push(orden);

            }

        }

        if (ordenesFaltantes.length > 0) {

            errores.ordenes =
                "Los órdenes de visualización deben ser consecutivos " +
                "y comenzar en 1. Órdenes faltantes: " +
                ordenesFaltantes.join(", ") + ".";

        }

        return errores;

    }

    // ==========================================
    // CU029 - REGISTRAR OPCIÓN DE RESPUESTA
    // ==========================================

    async function aceptar(evento) {

        evento.preventDefault();

        if (guardando || opcionCreada !== null) {
            return;
        }

        setErroresCampos({});
        setErroresGenerales([]);

        const erroresValidacion = validarFormulario();

        if (Object.keys(erroresValidacion).length > 0) {

            setErroresCampos(erroresValidacion);

            return;

        }

        setGuardando(true);

        const datosAlta = {

            nombre: normalizarTexto(nombre),

            descripcion: normalizarTexto(descripcion),

            alternativas: alternativas.map((alternativa) => ({

                ordenVisualizacion: Number(
                    alternativa.ordenVisualizacion
                ),

                descripcion: normalizarTexto(
                    alternativa.descripcion
                )

            }))

        };

        try {

            const respuesta = await fetchApi(
                "/api/opciones-respuesta",
                {
                    method: "POST",

                    headers: {
                        "Content-Type": "application/json"
                    },

                    body: JSON.stringify(datosAlta)
                }
            );

            const datos = await respuesta
                .json()
                .catch(() => null);

            if (!respuesta.ok) {

                // NOMBRE DUPLICADO - HTTP 409

                if (
                    respuesta.status === 409 &&
                    typeof datos?.mensaje === "string" &&
                    datos.mensaje.startsWith(
                        "Ya existe una opcion de respuesta con el nombre"
                    )
                ) {

                    setErroresCampos({

                        nombre: datos.mensaje

                    });

                    return;

                }

                // OTROS ERRORES DEL BACKEND

                if (
                    Array.isArray(datos?.errores) &&
                    datos.errores.length > 0
                ) {

                    setErroresGenerales(datos.errores);

                } else {

                    setErroresGenerales(

                        (
                            datos?.mensaje ||
                            "No se pudo registrar la opción de respuesta."
                        ).split("\n")

                    );

                }

                return;

            }

            if (!datos) {

                setErroresGenerales([

                    "El servidor confirmó la operación, pero no devolvió los datos esperados. Verifique el registro antes de volver a intentar."

                ]);

                return;

            }

            setOpcionCreada(datos);

        } catch (error) {

            setErroresGenerales([

                "No se pudo confirmar la operación con el servidor. Verifique la conexión y consulte si el registro fue creado antes de volver a intentar."

            ]);

        } finally {

            setGuardando(false);

        }

    }

    // ==========================================
    // CARGAR OTRA OPCIÓN DE RESPUESTA
    // ==========================================

    function cargarOtra() {

        setNombre("");
        setDescripcion("");

        setAlternativas([

            {
                id: 1,
                ordenVisualizacion: "1",
                descripcion: ""
            },

            {
                id: 2,
                ordenVisualizacion: "2",
                descripcion: ""
            }

        ]);

        siguienteId.current = 3;

        setErroresCampos({});
        setErroresGenerales([]);

        setOpcionCreada(null);

        requestAnimationFrame(() => {

            nombreRef.current?.focus();

        });

    }

    // ==========================================
    // REGRESAR AL CU024
    // ==========================================

    function regresarGestion() {

        router.push("/opciones-respuesta?actualizar=1");

    }

    function cancelar() {

        if (!guardando) {

            regresarGestion();

        }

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
                    Dar de alta opción de respuesta
                </h1>

                <form
                    className={stylesAlta.formularioAlta}
                    onSubmit={aceptar}
                    noValidate
                >

                    <fieldset
                        className={stylesAlta.campos}
                        disabled={guardando || opcionCreada !== null}
                    >

                        {/* DATOS GENERALES */}

                        <div className={stylesAlta.datosGenerales}>

                            {/* NOMBRE */}

                            <div className={stylesAlta.campo}>

                                <label htmlFor="nombre">

                                    Nombre:
                                    <span className={stylesAlta.obligatorio}>
                                        {" *"}
                                    </span>

                                </label>

                                <input
                                    ref={nombreRef}
                                    id="nombre"
                                    type="text"
                                    value={nombre}
                                    maxLength={255}
                                    required
                                    autoFocus
                                    className={
                                        erroresCampos.nombre
                                            ? stylesAlta.campoInvalido
                                            : ""
                                    }
                                    aria-invalid={
                                        Boolean(erroresCampos.nombre)
                                    }
                                    aria-describedby={
                                        erroresCampos.nombre
                                            ? "error-nombre"
                                            : undefined
                                    }
                                    onChange={(evento) =>
                                        modificarNombre(
                                            evento.target.value
                                        )
                                    }
                                />

                                {erroresCampos.nombre && (

                                    <span
                                        id="error-nombre"
                                        className={stylesAlta.errorCampo}
                                        role="alert"
                                    >

                                        {erroresCampos.nombre}

                                    </span>

                                )}

                            </div>

                            {/* DESCRIPCIÓN */}

                            <div className={stylesAlta.campo}>

                                <label htmlFor="descripcion">

                                    Descripción:
                                    <span className={stylesAlta.obligatorio}>
                                        {" *"}
                                    </span>

                                </label>

                                <textarea
                                    id="descripcion"
                                    value={descripcion}
                                    maxLength={500}
                                    rows={4}
                                    required
                                    className={
                                        erroresCampos.descripcion
                                            ? stylesAlta.campoInvalido
                                            : ""
                                    }
                                    aria-invalid={
                                        Boolean(erroresCampos.descripcion)
                                    }
                                    aria-describedby={
                                        erroresCampos.descripcion
                                            ? "error-descripcion"
                                            : undefined
                                    }
                                    onChange={(evento) =>
                                        modificarDescripcion(
                                            evento.target.value
                                        )
                                    }
                                />

                                {erroresCampos.descripcion && (

                                    <span
                                        id="error-descripcion"
                                        className={stylesAlta.errorCampo}
                                        role="alert"
                                    >

                                        {erroresCampos.descripcion}

                                    </span>

                                )}

                            </div>

                        </div>

                        {/* LISTA DE ALTERNATIVAS */}

                        <section className={stylesAlta.seccionAlternativas}>

                            <h2>

                                Lista de opciones

                                <span className={stylesAlta.obligatorio}>
                                    {" *"}
                                </span>

                            </h2>

                            <div className={stylesAlta.contenedorTabla}>

                                <table className={stylesAlta.tablaAlternativas}>

                                    <thead>

                                        <tr>

                                            <th scope="col">
                                                Orden de visualización
                                            </th>

                                            <th scope="col">
                                                Descripción
                                            </th>

                                            <th scope="col">
                                                Acción
                                            </th>

                                        </tr>

                                    </thead>

                                    <tbody>

                                        {alternativas.map((alternativa, indice) => {

                                            const errorOrden =
                                                erroresCampos[
                                                    `orden_${alternativa.id}`
                                                ];

                                            const errorDescripcion =
                                                erroresCampos[
                                                    `descripcion_${alternativa.id}`
                                                ];

                                            return (

                                                <tr key={alternativa.id}>

                                                    {/* ORDEN */}

                                                    <td className={stylesAlta.columnaOrden}>

                                                        <div className={stylesAlta.campoTabla}>

                                                            <input
                                                                type="number"
                                                                min={1}
                                                                step={1}
                                                                required
                                                                value={
                                                                    alternativa.ordenVisualizacion
                                                                }
                                                                className={
                                                                    errorOrden
                                                                        ? stylesAlta.campoInvalido
                                                                        : ""
                                                                }
                                                                aria-invalid={
                                                                    Boolean(errorOrden)
                                                                }
                                                                aria-label={
                                                                    `Orden de visualización de la alternativa ${indice + 1}`
                                                                }
                                                                aria-describedby={
                                                                    errorOrden
                                                                        ? `error-orden-${alternativa.id}`
                                                                        : undefined
                                                                }
                                                                onChange={(evento) =>
                                                                    modificarAlternativa(
                                                                        alternativa.id,
                                                                        "ordenVisualizacion",
                                                                        evento.target.value
                                                                    )
                                                                }
                                                            />

                                                            {errorOrden && (

                                                                <span
                                                                    id={`error-orden-${alternativa.id}`}
                                                                    className={stylesAlta.errorCampo}
                                                                    role="alert"
                                                                >

                                                                    {errorOrden}

                                                                </span>

                                                            )}

                                                        </div>

                                                    </td>

                                                    {/* DESCRIPCIÓN */}

                                                    <td>

                                                        <div className={stylesAlta.campoTabla}>

                                                            <input
                                                                type="text"
                                                                required
                                                                maxLength={500}
                                                                value={
                                                                    alternativa.descripcion
                                                                }
                                                                className={
                                                                    errorDescripcion
                                                                        ? stylesAlta.campoInvalido
                                                                        : ""
                                                                }
                                                                aria-invalid={
                                                                    Boolean(errorDescripcion)
                                                                }
                                                                aria-label={
                                                                    `Descripción de la alternativa ${indice + 1}`
                                                                }
                                                                aria-describedby={
                                                                    errorDescripcion
                                                                        ? `error-alternativa-${alternativa.id}`
                                                                        : undefined
                                                                }
                                                                onChange={(evento) =>
                                                                    modificarAlternativa(
                                                                        alternativa.id,
                                                                        "descripcion",
                                                                        evento.target.value
                                                                    )
                                                                }
                                                            />

                                                            {errorDescripcion && (

                                                                <span
                                                                    id={`error-alternativa-${alternativa.id}`}
                                                                    className={stylesAlta.errorCampo}
                                                                    role="alert"
                                                                >

                                                                    {errorDescripcion}

                                                                </span>

                                                            )}

                                                        </div>

                                                    </td>

                                                    {/* ACCIÓN */}

                                                    <td className={stylesAlta.columnaAccion}>

                                                        <button
                                                            type="button"
                                                            disabled={
                                                                alternativas.length <= 2
                                                            }
                                                            onClick={() =>
                                                                eliminarAlternativa(
                                                                    alternativa.id
                                                                )
                                                            }
                                                        >

                                                            Quitar

                                                        </button>

                                                    </td>

                                                </tr>

                                            );

                                        })}

                                    </tbody>

                                </table>

                            </div>

                            {/* ERRORES GENERALES DE LA GRILLA */}

                            {erroresCampos.alternativas && (

                                <p
                                    className={stylesAlta.errorGrilla}
                                    role="alert"
                                >

                                    {erroresCampos.alternativas}

                                </p>

                            )}

                            {erroresCampos.ordenes && (

                                <p
                                    className={stylesAlta.errorGrilla}
                                    role="alert"
                                >

                                    {erroresCampos.ordenes}

                                </p>

                            )}

                            <div className={stylesAlta.botonesAlternativas}>

                                <button
                                    type="button"
                                    onClick={agregarAlternativa}
                                >

                                    Agregar alternativa

                                </button>

                            </div>

                            <p className={stylesAlta.ayuda}>

                                Debe ingresar al menos dos alternativas.
                                Los órdenes deben ser consecutivos y
                                comenzar en 1.

                            </p>

                        </section>

                    </fieldset>

                    {/* MENSAJES GENERALES DE ERROR */}

                    {erroresGenerales.length > 0 && (

                        <section
                            className={stylesAlta.errores}
                            role="alert"
                        >

                            <h3>
                                No se pudo completar el alta.
                            </h3>

                            <ul>

                                {erroresGenerales.map((error, indice) => (

                                    <li key={indice}>
                                        {error}
                                    </li>

                                ))}

                            </ul>

                        </section>

                    )}

                    {/* BOTONES DEL FORMULARIO */}

                    <div className={stylesAlta.botonesFormulario}>

                        <button
                            type="submit"
                            disabled={
                                guardando || opcionCreada !== null
                            }
                        >

                            {guardando ? "Guardando..." : "Aceptar"}

                        </button>

                        <button
                            type="button"
                            onClick={cancelar}
                            disabled={
                                guardando || opcionCreada !== null
                            }
                        >

                            Cancelar

                        </button>

                    </div>

                </form>

            </main>

            {/* CONFIRMACIÓN DE ALTA EXITOSA */}

            <VentanaModal
                abierta={opcionCreada !== null}
                tipo="exito"
                mensaje={
                    opcionCreada
                        ? `La opción ${opcionCreada.nombre} se ha creado correctamente. ¿Desea cargar otra?`
                        : ""
                }
                botones={[

                    {
                        texto: "SI",
                        principal: true,
                        onClick: cargarOtra
                    },

                    {
                        texto: "NO",
                        onClick: regresarGestion
                    }

                ]}
                onCerrar={regresarGestion}
            />

        </div>

    );

}
