"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";

import CampoFormulario from "./CampoFormulario";
import VentanaModal from "./VentanaModal";

import estilosGenerales from "../app/preguntas/preguntas.module.css";
import styles from "./FormularioPregunta.module.css";
import { fetchApi } from "../lib/auth";

// ==========================================
// ESTADO INICIAL DEL FORMULARIO
// ==========================================

function crearFormularioVacio() {

    return {
        competenciaId: "",
        factorId: "",
        nombre: "",
        texto: "",
        descripcion: "",
        tipo: "",
        opcionRespuestaId: "",
        opciones: []
    };
}

// ==========================================
// COMPONENTE PRINCIPAL
// ==========================================

export default function FormularioPregunta({
    modo = "alta",
    idPregunta = null
}) {

    const router = useRouter();

    const esModificacion = modo === "modificacion";

    // ==========================================
    // ESTADOS
    // ==========================================

    const [formulario, setFormulario] = useState(
        crearFormularioVacio
    );

    const [competencias, setCompetencias] = useState([]);
    const [factores, setFactores] = useState([]);
    const [conjuntosRespuesta, setConjuntosRespuesta] = useState([]);

    const [errores, setErrores] = useState({});
    const [ventana, setVentana] = useState(null);

    const [cargando, setCargando] = useState(true);
    const [guardando, setGuardando] = useState(false);
    const [errorCarga, setErrorCarga] = useState("");

    // ==========================================
    // CONSULTAS AL BACKEND
    // ==========================================

    async function consultarDatos(url) {

        const respuesta = await fetchApi(url, {
            cache: "no-store"
        });

        if (!respuesta.ok) {

            const datos = await respuesta.json()
                .catch(() => ({}));

            throw new Error(
                datos.mensaje ||
                "No se pudieron recuperar los datos."
            );
        }

        return respuesta.json();
    }

    // ==========================================
    // CARGAR DATOS INICIALES
    // ==========================================

    useEffect(() => {

        let cancelado = false;

        async function cargarDatos() {

            setCargando(true);
            setErrorCarga("");

            try {

                const consultas = [
                    consultarDatos("/api/competencias"),
                    consultarDatos("/api/factores"),
                    consultarDatos("/api/opciones-respuesta")
                ];

                if (esModificacion) {

                    consultas.push(
                        consultarDatos(
                            `/api/preguntas/${idPregunta}`
                        )
                    );
                }

                const [
                    datosCompetencias,
                    datosFactores,
                    datosConjuntos,
                    pregunta
                ] = await Promise.all(consultas);

                if (cancelado) {
                    return;
                }

                setCompetencias(datosCompetencias);
                setFactores(datosFactores);
                setConjuntosRespuesta(datosConjuntos);

                if (esModificacion && pregunta) {

                    if (pregunta.fechaBaja) {

                        throw new Error(
                            "No se puede modificar una pregunta dada de baja."
                        );
                    }

                    setFormulario({

                        competenciaId: String(
                            pregunta.competenciaId
                        ),

                        factorId: String(
                            pregunta.factorId
                        ),

                        nombre: pregunta.nombre || "",

                        texto: pregunta.texto || "",

                        descripcion: pregunta.descripcion || "",

                        tipo: pregunta.tipo || "",

                        opcionRespuestaId:
                            pregunta.opcionRespuestaId
                                ? String(pregunta.opcionRespuestaId)
                                : "",

                        opciones: (pregunta.opciones || [])
                            .map(opcion => ({

                                ordenVisualizacion:
                                    opcion.ordenVisualizacion,

                                texto: opcion.texto,

                                ponderacion:
                                    opcion.ponderacion ?? ""

                            }))
                            .sort(
                                (a, b) =>
                                    a.ordenVisualizacion -
                                    b.ordenVisualizacion
                            )
                    });

                    // Conservar la competencia y el factor
                    // aunque ya no aparezcan en los listados activos.

                    if (!datosCompetencias.some(
                        item => item.id === pregunta.competenciaId
                    )) {

                        setCompetencias([
                            ...datosCompetencias,
                            {
                                id: pregunta.competenciaId,
                                nombre: pregunta.competenciaNombre
                            }
                        ]);
                    }

                    if (!datosFactores.some(
                        item => item.id === pregunta.factorId
                    )) {

                        setFactores([
                            ...datosFactores,
                            {
                                id: pregunta.factorId,
                                nombre: pregunta.factorNombre,
                                competenciaId: pregunta.competenciaId
                            }
                        ]);
                    }

                } else {

                    setFormulario(crearFormularioVacio());
                }

            } catch (error) {

                if (!cancelado) {

                    setErrorCarga(error.message);

                    setVentana({
                        tipo: "error",
                        mensaje: error.message
                    });
                }

            } finally {

                if (!cancelado) {
                    setCargando(false);
                }
            }
        }

        cargarDatos();

        return () => {
            cancelado = true;
        };

    }, [esModificacion, idPregunta]);

    // ==========================================
    // FACTORES DE LA COMPETENCIA SELECCIONADA
    // ==========================================

    const factoresDisponibles = factores.filter(
        factor =>
            String(factor.competenciaId) ===
            formulario.competenciaId
    );

    // ==========================================
    // SUMA DE PONDERACIONES
    // ==========================================

    const sumaPonderaciones = formulario.opciones.reduce(
        (total, opcion) =>
            total + (Number(opcion.ponderacion) || 0),
        0
    );

    const ponderacionesCompletas =
        formulario.opciones.length >= 2 &&
        formulario.opciones.every(
            opcion =>
                opcion.ponderacion !== "" &&
                Number.isInteger(Number(opcion.ponderacion)) &&
                Number(opcion.ponderacion) >= 0 &&
                Number(opcion.ponderacion) <= 10
        );

    // ==========================================
    // MANEJO DE ERRORES
    // ==========================================

    function limpiarError(campo) {

        setErrores(anteriores => {

            const nuevosErrores = {
                ...anteriores
            };

            delete nuevosErrores[campo];

            return nuevosErrores;
        });
    }

    function mostrarMensaje(mensaje, tipo = "error") {

        setVentana({
            tipo,
            mensaje
        });
    }

    function cerrarVentana() {

        setVentana(null);
    }

    // ==========================================
    // MODIFICAR CAMPOS DEL FORMULARIO
    // ==========================================

    function manejarCambio(campo, valor) {

        setFormulario(anterior => ({

            ...anterior,

            [campo]: valor

        }));

        limpiarError(campo);
    }

    function manejarCambioCompetencia(evento) {

        const competenciaId = evento.target.value;

        setFormulario(anterior => ({

            ...anterior,

            competenciaId,

            factorId: ""

        }));

        limpiarError("competenciaId");
        limpiarError("factorId");
    }

    // ==========================================
    // SELECCIONAR CONJUNTO DE RESPUESTAS
    // ==========================================

    function manejarCambioConjunto(evento) {

        const opcionRespuestaId = evento.target.value;

        const conjunto = conjuntosRespuesta.find(
            item =>
                String(item.id) === opcionRespuestaId
        );

        const opciones = conjunto
            ? conjunto.alternativas
                .map(alternativa => ({

                    ordenVisualizacion:
                        alternativa.ordenVisualizacion,

                    texto: alternativa.descripcion,

                    ponderacion: ""

                }))
                .sort(
                    (a, b) =>
                        a.ordenVisualizacion -
                        b.ordenVisualizacion
                )
            : [];

        setFormulario(anterior => ({

            ...anterior,

            opcionRespuestaId,

            opciones

        }));

        setErrores(anteriores => {

            const nuevosErrores = {
                ...anteriores
            };

            delete nuevosErrores.opcionRespuestaId;
            delete nuevosErrores.opciones;

            Object.keys(nuevosErrores)
                .filter(clave =>
                    clave.startsWith("ponderacion-")
                )
                .forEach(clave =>
                    delete nuevosErrores[clave]
                );

            return nuevosErrores;
        });
    }

    // ==========================================
    // MODIFICAR PONDERACIONES
    // ==========================================

    function manejarCambioPonderacion(indice, valor) {

        setFormulario(anterior => ({

            ...anterior,

            opciones: anterior.opciones.map(
                (opcion, posicion) =>

                    posicion === indice

                        ? {
                            ...opcion,
                            ponderacion: valor
                        }

                        : opcion
            )

        }));

        limpiarError(`ponderacion-${indice}`);
        limpiarError("opciones");
    }

    // ==========================================
    // VALIDAR FORMULARIO
    // ==========================================

    function validarFormulario() {

        const nuevosErrores = {};

        if (!formulario.competenciaId) {

            nuevosErrores.competenciaId =
                "Debe seleccionar una competencia.";
        }

        if (!formulario.factorId) {

            nuevosErrores.factorId =
                "Debe seleccionar un factor.";
        }

        if (!formulario.nombre.trim()) {

            nuevosErrores.nombre =
                "Debe ingresar el nombre de la pregunta.";

        } else if (
            formulario.nombre.trim().length > 255
        ) {

            nuevosErrores.nombre =
                "El nombre no puede superar los 255 caracteres.";
        }

        if (!formulario.texto.trim()) {

            nuevosErrores.texto =
                "Debe ingresar el texto de la pregunta.";

        } else if (
            formulario.texto.trim().length > 1000
        ) {

            nuevosErrores.texto =
                "La pregunta no puede superar los 1000 caracteres.";
        }

        if (formulario.descripcion.trim().length > 500) {

            nuevosErrores.descripcion =
                "La descripción no puede superar los 500 caracteres.";
        }

        if (!formulario.tipo) {

            nuevosErrores.tipo =
                "Debe seleccionar el tipo de pregunta.";
        }

        if (!formulario.opcionRespuestaId) {

            nuevosErrores.opcionRespuestaId =
                "Debe seleccionar una opción de respuesta.";
        }

        if (formulario.opcionRespuestaId) {

            if (formulario.opciones.length < 2) {

                nuevosErrores.opciones =
                    "Debe haber al menos dos alternativas.";
            }

            formulario.opciones.forEach(
                (opcion, indice) => {

                    const valor = opcion.ponderacion;
                    const ponderacion = Number(valor);

                    if (
                        valor === "" ||
                        valor === null ||
                        valor === undefined
                    ) {

                        nuevosErrores[`ponderacion-${indice}`] =
                            "Debe ingresar una ponderación.";

                    } else if (
                        !Number.isInteger(ponderacion) ||
                        ponderacion < 0 ||
                        ponderacion > 10
                    ) {

                        nuevosErrores[`ponderacion-${indice}`] =
                            "Debe ingresar un entero entre 0 y 10.";
                    }
                }
            );

            if (
                ponderacionesCompletas &&
                sumaPonderaciones !== 10
            ) {

                nuevosErrores.opciones =
                    "La suma de las ponderaciones debe ser igual a 10.";
            }
        }

        setErrores(nuevosErrores);

        if (Object.keys(nuevosErrores).length > 0) {

            mostrarMensaje(
                "No se pudo realizar la operación. " +
                "Verifique los campos indicados.",
                "error"
            );

            return false;
        }

        return true;
    }

    // ==========================================
    // CONSTRUIR DTO PARA EL BACKEND
    // ==========================================

    function construirSolicitud() {

        const datos = {

            nombre: formulario.nombre.trim(),

            texto: formulario.texto.trim(),

            descripcion:
                formulario.descripcion.trim() || null,

            tipo: formulario.tipo,

            opcionRespuestaId:
                Number(formulario.opcionRespuestaId),

            opciones: formulario.opciones.map(
                opcion => ({

                    ordenVisualizacion:
                        opcion.ordenVisualizacion,

                    texto: opcion.texto,

                    ponderacion:
                        Number(opcion.ponderacion)

                })
            )
        };

        // La competencia y el factor solamente
        // se envían durante el alta.

        if (!esModificacion) {

            datos.competenciaId =
                Number(formulario.competenciaId);

            datos.factorId =
                Number(formulario.factorId);
        }

        return datos;
    }

    // ==========================================
    // CU021 Y CU022 - GUARDAR PREGUNTA
    // ==========================================

    async function guardarPregunta(evento) {

        evento.preventDefault();

        if (guardando || cargando || errorCarga) {
            return;
        }

        if (!validarFormulario()) {
            return;
        }

        setGuardando(true);

        try {

            const url = esModificacion

                ? `/api/preguntas/${idPregunta}`

                : "/api/preguntas";

            const metodo = esModificacion

                ? "PUT"

                : "POST";

            const respuesta = await fetchApi(url, {

                method: metodo,

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(
                    construirSolicitud()
                )
            });

            const datos = await respuesta.json()
                .catch(() => ({}));

            if (!respuesta.ok) {

                const mensaje =
                    Array.isArray(datos.errores) &&
                    datos.errores.length > 0

                        ? datos.errores.join("\n")

                        : datos.mensaje ||
                          "No se pudo guardar la pregunta.";

                throw new Error(mensaje);
            }

            if (esModificacion) {

                setVentana({

                    tipo: "exito",

                    mensaje:
                        `La pregunta "${datos.nombre}" ` +
                        "se ha modificado correctamente.",

                    accion: "modificacionExitosa"

                });

            } else {

                setVentana({

                    tipo: "exito",

                    mensaje:
                        `La pregunta "${datos.nombre}" ` +
                        "se ha creado correctamente. " +
                        "¿Desea cargar otra?",

                    accion: "altaExitosa"

                });
            }

        } catch (error) {

            mostrarMensaje(
                error.message ||
                "Ocurrió un error al guardar la pregunta."
            );

        } finally {

            setGuardando(false);
        }
    }

    // ==========================================
    // LIMPIAR FORMULARIO
    // ==========================================

    function limpiarFormulario() {

        setFormulario(crearFormularioVacio());

        setErrores({});

        setVentana(null);
    }

    // ==========================================
    // REGRESAR A GESTIONAR PREGUNTAS
    // ==========================================

    function regresar() {

        router.push("/preguntas");
    }

    // ==========================================
    // BOTONES DE LAS VENTANAS MODALES
    // ==========================================

    function obtenerBotonesVentana() {

        if (ventana?.accion === "altaExitosa") {

            return [
                {
                    texto: "Sí",
                    principal: true,
                    onClick: limpiarFormulario
                },
                {
                    texto: "No",
                    onClick: regresar
                }
            ];
        }

        if (ventana?.accion === "modificacionExitosa") {

            return [
                {
                    texto: "Aceptar",
                    principal: true,
                    onClick: regresar
                }
            ];
        }

        return [];
    }

    const controlesDeshabilitados =
        cargando || guardando || Boolean(errorCarga);

    // ==========================================
    // INTERFAZ GRÁFICA
    // ==========================================

    return (

        <div className={estilosGenerales.pagina}>

            {/* ENCABEZADO */}

            <header className={estilosGenerales.encabezado}>

                <div className={estilosGenerales.logo}>

                    Capit@l Humano

                    <span>Gestión de evaluaciones</span>

                </div>

                <nav className={estilosGenerales.navegacion}>

                    <Link href="/consultor">Inicio</Link>

                    <Link href="/preguntas">
                        Preguntas
                    </Link>

                    <span className={estilosGenerales.consultor}>

                        Consultor

                    </span>

                </nav>

            </header>

            {/* CONTENIDO PRINCIPAL */}

            <main className={estilosGenerales.contenido}>

                <h1>

                    {esModificacion
                        ? "Modificar Pregunta"
                        : "Dar de Alta Pregunta"}

                </h1>

                {cargando && (

                    <p role="status">

                        Cargando datos...

                    </p>
                )}

                {errorCarga && (

                    <p role="alert" className={styles.errorGeneral}>

                        {errorCarga}

                    </p>
                )}

                <form
                    className={styles.formulario}
                    onSubmit={guardarPregunta}
                    noValidate
                >

                    {/* COMPETENCIA */}

                    <CampoFormulario

                        id="competenciaId"

                        etiqueta="Competencia"

                        tipo="select"

                        valor={formulario.competenciaId}

                        placeholder="Seleccione una competencia"

                        obligatorio

                        error={errores.competenciaId}

                        deshabilitado={
                            controlesDeshabilitados ||
                            esModificacion
                        }

                        opciones={competencias.map(
                            competencia => ({

                                valor: String(competencia.id),

                                etiqueta: competencia.nombre

                            })
                        )}

                        onChange={manejarCambioCompetencia}

                    />

                    {/* NOMBRE DE PREGUNTA */}

                    <CampoFormulario

                        id="nombre"

                        etiqueta="Nombre de pregunta"

                        valor={formulario.nombre}

                        placeholder="Nombre de pregunta"

                        obligatorio

                        maxLength={255}

                        error={errores.nombre}

                        deshabilitado={controlesDeshabilitados}

                        onChange={evento =>

                            manejarCambio(
                                "nombre",
                                evento.target.value.toUpperCase()
                            )
                        }

                    />

                    {/* FACTOR */}

                    <CampoFormulario

                        id="factorId"

                        etiqueta="Factor"

                        tipo="select"

                        valor={formulario.factorId}

                        placeholder="Seleccione un factor"

                        obligatorio

                        error={errores.factorId}

                        deshabilitado={
                            controlesDeshabilitados ||
                            esModificacion ||
                            !formulario.competenciaId
                        }

                        opciones={factoresDisponibles.map(
                            factor => ({

                                valor: String(factor.id),

                                etiqueta: factor.nombre

                            })
                        )}

                        onChange={evento =>

                            manejarCambio(
                                "factorId",
                                evento.target.value
                            )
                        }

                    />

                    {/* TEXTO DE LA PREGUNTA */}

                    <CampoFormulario

                        id="texto"

                        etiqueta="Pregunta"

                        tipo="textarea"

                        valor={formulario.texto}

                        placeholder="Ingrese la pregunta"

                        obligatorio

                        filas={3}

                        maxLength={1000}

                        error={errores.texto}

                        deshabilitado={controlesDeshabilitados}

                        onChange={evento =>

                            manejarCambio(
                                "texto",
                                evento.target.value.toUpperCase()
                            )
                        }

                    />

                    {/* CONJUNTO DE RESPUESTAS */}

                    <CampoFormulario

                        id="opcionRespuestaId"

                        etiqueta="Opción de respuesta"

                        tipo="select"

                        valor={formulario.opcionRespuestaId}

                        placeholder="Seleccione una opción"

                        obligatorio

                        error={errores.opcionRespuestaId}

                        deshabilitado={controlesDeshabilitados}

                        opciones={conjuntosRespuesta.map(
                            conjunto => ({

                                valor: String(conjunto.id),

                                etiqueta: conjunto.nombre

                            })
                        )}

                        onChange={manejarCambioConjunto}

                    />

                    {/* DESCRIPCIÓN */}

                    <CampoFormulario

                        id="descripcion"

                        etiqueta="Descripción"

                        tipo="textarea"

                        valor={formulario.descripcion}

                        placeholder="Descripción"

                        filas={4}

                        maxLength={500}

                        error={errores.descripcion}

                        deshabilitado={controlesDeshabilitados}

                        onChange={evento =>

                            manejarCambio(
                                "descripcion",
                                evento.target.value.toUpperCase()
                            )
                        }

                    />

                    {/* TIPO DE PREGUNTA */}

                    <CampoFormulario

                        id="tipo"

                        etiqueta="Tipo de pregunta"

                        tipo="select"

                        valor={formulario.tipo}

                        placeholder="Seleccione un tipo"

                        obligatorio

                        error={errores.tipo}

                        deshabilitado={controlesDeshabilitados}

                        opciones={[
                            {
                                valor: "OPCION_SIMPLE",
                                etiqueta: "Opción simple"
                            },
                            {
                                valor: "OPCION_MULTIPLE",
                                etiqueta: "Opción múltiple"
                            }
                        ]}

                        onChange={evento =>

                            manejarCambio(
                                "tipo",
                                evento.target.value
                            )
                        }

                    />

                    {/* GRILLA DE OPCIONES */}

                    <section className={styles.seccionOpciones}>

                        <h2>Opciones de respuesta</h2>

                        {formulario.opciones.length > 0 ? (

                            <>

                                <div className={styles.contenedorTabla}>

                                    <table className={styles.tabla}>

                                        <thead>

                                            <tr>

                                                <th>Orden</th>

                                                <th>Descripción</th>

                                                <th>Ponderación</th>

                                            </tr>

                                        </thead>

                                        <tbody>

                                            {formulario.opciones.map(
                                                (opcion, indice) => (

                                                    <tr
                                                        key={
                                                            opcion.ordenVisualizacion
                                                        }
                                                    >

                                                        <td>

                                                            {opcion.ordenVisualizacion}

                                                        </td>

                                                        <td>

                                                            {opcion.texto}

                                                        </td>

                                                        <td>

                                                            <CampoFormulario

                                                                id={`ponderacion-${indice}`}

                                                                etiqueta={
                                                                    `Ponderación ${opcion.ordenVisualizacion}`
                                                                }

                                                                tipo="number"

                                                                valor={opcion.ponderacion}

                                                                min={0}

                                                                max={10}

                                                                step={1}

                                                                error={
                                                                    errores[
                                                                        `ponderacion-${indice}`
                                                                    ]
                                                                }

                                                                deshabilitado={
                                                                    controlesDeshabilitados
                                                                }

                                                                onChange={evento =>

                                                                    manejarCambioPonderacion(
                                                                        indice,
                                                                        evento.target.value
                                                                    )
                                                                }

                                                            />

                                                        </td>

                                                    </tr>
                                                )
                                            )}

                                        </tbody>

                                    </table>

                                </div>

                                <div className={styles.resumenPonderacion}>

                                    <span>

                                        Ponderación total:

                                    </span>

                                    <strong
                                        className={
                                            ponderacionesCompletas &&
                                            sumaPonderaciones === 10

                                                ? styles.sumaValida

                                                : styles.sumaInvalida
                                        }
                                    >

                                        {sumaPonderaciones} / 10

                                    </strong>

                                </div>

                            </>

                        ) : (

                            <p className={styles.sinOpciones}>

                                Seleccione una opción de respuesta
                                para visualizar sus alternativas.

                            </p>

                        )}

                        {errores.opciones && (

                            <p
                                className={styles.errorGeneral}
                                role="alert"
                            >

                                {errores.opciones}

                            </p>
                        )}

                    </section>

                    {/* CAMPOS OBLIGATORIOS */}

                    <p className={styles.camposObligatorios}>

                        (*) Campos obligatorios

                    </p>

                    {/* BOTONES */}

                    <div className={styles.botones}>

                        {!esModificacion && (

                            <button
                                type="button"
                                disabled
                                title="Funcionalidad de IA pendiente"
                            >

                                Generar con IA

                            </button>
                        )}

                        <div className={styles.botonesDerecha}>

                            <button
                                type="button"
                                onClick={regresar}
                                disabled={guardando}
                            >

                                Cancelar

                            </button>

                            <button
                                type="submit"
                                disabled={controlesDeshabilitados}
                            >

                                {guardando
                                    ? "Guardando..."
                                    : "Aceptar"}

                            </button>

                        </div>

                    </div>

                </form>

            </main>

            {/* VENTANAS MODALES */}

            <VentanaModal

                abierta={Boolean(ventana)}

                tipo={ventana?.tipo || "error"}

                mensaje={ventana?.mensaje || ""}

                botones={obtenerBotonesVentana()}

                onCerrar={
                    ventana?.accion
                        ? regresar
                        : cerrarVentana
                }

            />

        </div>
    );
}