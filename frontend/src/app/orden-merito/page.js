"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../components/Encabezado";
import CampoFormulario from "../../components/CampoFormulario";
import VentanaModal from "../../components/VentanaModal";

import styles from "./orden-merito.module.css";
import { fetchApi } from "../../lib/auth";

export default function OrdenMeritoPage() {

    const router = useRouter();
    const modalEvaluacionesRef = useRef(null);

    // ==========================================
    // FILTROS DE BÚSQUEDA
    // ==========================================

    const [empresas, setEmpresas] = useState([]);
    const [idEmpresa, setIdEmpresa] = useState("");
    const [nombrePuesto, setNombrePuesto] = useState("");
    const [codigo, setCodigo] = useState("");

    // ==========================================
    // RESULTADOS DE PUESTOS
    // ==========================================

    const [puestos, setPuestos] = useState([]);
    const [buscando, setBuscando] = useState(false);
    const [busquedaRealizada, setBusquedaRealizada] = useState(false);

    // ==========================================
    // SELECCIÓN DE EVALUACIÓN (PASO 6)
    // ==========================================

    const [puestoSeleccionado, setPuestoSeleccionado] = useState(null);
    const [evaluacionesPuesto, setEvaluacionesPuesto] = useState([]);
    const [evaluacionElegida, setEvaluacionElegida] = useState("TODAS");
    const [consultandoEvaluacionesId, setConsultandoEvaluacionesId] = useState(null);

    // ==========================================
    // MENSAJES MODALES
    // ==========================================

    const [ventana, setVentana] = useState(null);

    function mostrarMensaje(mensaje, tipo = "advertencia", titulo = null) {
        setVentana({ mensaje, tipo, titulo });
    }

    function cerrarMensaje() {
        setVentana(null);
    }

    // ==========================================
    // CARGA INICIAL
    // ==========================================

    useEffect(() => {

        async function cargarInicial() {
            try {
                const [respEmpresas, respPuestos] = await Promise.all([
                    fetchApi("/api/empresas", { cache: "no-store" }),
                    fetchApi("/api/orden-merito/puestos", { cache: "no-store" })
                ]);

                if (!respEmpresas.ok || !respPuestos.ok) {
                    throw new Error("No se pudieron cargar los datos iniciales.");
                }

                setEmpresas(await respEmpresas.json());
                setPuestos(await respPuestos.json());
                setBusquedaRealizada(true);
            } catch (error) {
                mostrarMensaje(
                    error.message || "Ocurrió un error al consultar el servidor.",
                    "error"
                );
            }
        }

        cargarInicial();
    }, []);

    // ==========================================
    // APERTURA / CIERRE DEL MODAL DE EVALUACIONES
    // ==========================================

    useEffect(() => {
        const dialogo = modalEvaluacionesRef.current;
        if (!dialogo) {
            return;
        }

        if (puestoSeleccionado && !dialogo.open) {
            dialogo.showModal();
        } else if (!puestoSeleccionado && dialogo.open) {
            dialogo.close();
        }
    }, [puestoSeleccionado]);

    // ==========================================
    // BÚSQUEDA DE PUESTOS (PASOS 3 Y 4)
    // ==========================================

    async function buscarPuestos(evento) {
        evento.preventDefault();

        if (buscando) {
            return;
        }

        setBuscando(true);

        try {
            const parametros = new URLSearchParams();

            if (idEmpresa) {
                parametros.set("idEmpresa", idEmpresa);
            }
            if (nombrePuesto.trim()) {
                parametros.set("nombrePuesto", nombrePuesto.trim());
            }
            if (codigo.trim()) {
                parametros.set("codigo", codigo.trim());
            }

            const query = parametros.toString();
            const url = query
                ? `/api/orden-merito/puestos?${query}`
                : "/api/orden-merito/puestos";

            const respuesta = await fetchApi(url, { cache: "no-store" });

            if (!respuesta.ok) {
                const error = await respuesta.json().catch(() => null);
                throw new Error(
                    error?.mensaje || "No se pudieron buscar los puestos."
                );
            }

            setPuestos(await respuesta.json());
            setBusquedaRealizada(true);
        } catch (error) {
            mostrarMensaje(
                error.message || "Ocurrió un error al buscar los puestos.",
                "error"
            );
        } finally {
            setBuscando(false);
        }
    }

    async function limpiarFiltros() {
        setIdEmpresa("");
        setNombrePuesto("");
        setCodigo("");
        setBuscando(true);

        try {
            const respuesta = await fetchApi("/api/orden-merito/puestos", {
                cache: "no-store"
            });

            if (respuesta.ok) {
                setPuestos(await respuesta.json());
                setBusquedaRealizada(true);
            }
        } finally {
            setBuscando(false);
        }
    }

    // ==========================================
    // SELECCIONAR EVALUACIONES DEL PUESTO (PASOS 5 Y 6)
    // ==========================================

    async function emitirOrdenMerito(puesto) {
        if (consultandoEvaluacionesId !== null) {
            return;
        }

        setConsultandoEvaluacionesId(puesto.id);

        try {
            const respuesta = await fetchApi(
                `/api/orden-merito/puestos/${puesto.id}/evaluaciones`,
                { cache: "no-store" }
            );

            if (!respuesta.ok) {
                const error = await respuesta.json().catch(() => null);
                throw new Error(
                    error?.mensaje || "No se pudieron consultar las evaluaciones del puesto."
                );
            }

            const evaluaciones = await respuesta.json();
            const tieneCompletados = evaluaciones.some((ev) => ev.completados > 0);

            // Flujo 6.A: sin evaluaciones o ninguna con cuestionarios completos.
            if (evaluaciones.length === 0 || !tieneCompletados) {
                mostrarMensaje(
                    `El puesto "${puesto.nombre}" no posee evaluaciones con cuestionarios completados para emitir el orden de mérito.`,
                    "advertencia",
                    "Sin evaluaciones disponibles"
                );
                return;
            }

            setEvaluacionesPuesto(evaluaciones);
            setEvaluacionElegida("TODAS");
            setPuestoSeleccionado(puesto);
        } catch (error) {
            mostrarMensaje(
                error.message || "No se pudieron recuperar las evaluaciones.",
                "error"
            );
        } finally {
            setConsultandoEvaluacionesId(null);
        }
    }

    function cerrarModalEvaluaciones() {
        setPuestoSeleccionado(null);
        setEvaluacionesPuesto([]);
    }

    function generarReporte() {
        if (!puestoSeleccionado) {
            return;
        }

        const rutaBase = `/orden-merito/${puestoSeleccionado.id}`;
        const url = evaluacionElegida === "TODAS"
            ? rutaBase
            : `${rutaBase}?idEvaluacion=${evaluacionElegida}`;

        cerrarModalEvaluaciones();
        router.push(url);
    }

    const opcionesEmpresas = empresas.map((emp) => ({
        valor: String(emp.id),
        etiqueta: emp.nombre
    }));

    return (
        <div className={styles.pagina}>

            <Encabezado
                rol="Consultor"
                rutaInicio="/consultor"
                onCerrarSesion={() => router.replace("/")}
            />

            <main className={styles.contenido}>

                <div className={styles.cabeceraSeccion}>
                    <h1>Emitir orden de mérito</h1>
                    <p>
                        Busque el puesto de trabajo y seleccione la evaluación para generar el orden de mérito de los candidatos.
                    </p>
                </div>

                {/* CRITERIOS DE BÚSQUEDA */}

                <form className={styles.formulario} onSubmit={buscarPuestos}>

                    <CampoFormulario
                        id="empresa"
                        etiqueta="Empresa"
                        tipo="select"
                        valor={idEmpresa}
                        onChange={(e) => setIdEmpresa(e.target.value)}
                        placeholder="Todas las empresas"
                        opciones={opcionesEmpresas}
                    />

                    <CampoFormulario
                        id="nombrePuesto"
                        etiqueta="Puesto"
                        tipo="text"
                        valor={nombrePuesto}
                        onChange={(e) => setNombrePuesto(e.target.value)}
                        placeholder="Ej: Desarrollador Java"
                        maxLength={100}
                    />

                    <CampoFormulario
                        id="codigo"
                        etiqueta="Código"
                        tipo="text"
                        valor={codigo}
                        onChange={(e) => setCodigo(e.target.value)}
                        placeholder="Ej: DEV01"
                        maxLength={30}
                    />

                    <div className={styles.botonesBusqueda}>
                        <button
                            type="submit"
                            className={styles.botonPrincipal}
                            disabled={buscando}
                        >
                            {buscando ? "Buscando..." : "Buscar"}
                        </button>

                        <button
                            type="button"
                            className={styles.botonSecundario}
                            onClick={limpiarFiltros}
                            disabled={buscando}
                        >
                            Limpiar
                        </button>

                        <button
                            type="button"
                            className={styles.botonSecundario}
                            onClick={() => router.push("/consultor")}
                        >
                            Cancelar
                        </button>
                    </div>

                </form>

                {/* GRILLA DE PUESTOS */}

                {busquedaRealizada && (
                    <section className={styles.resultados}>
                        <div className={styles.resultadosCabecera}>
                            <h2>Puestos encontrados</h2>
                            <span className={styles.contadorResultados}>
                                {puestos.length} {puestos.length === 1 ? "puesto" : "puestos"}
                            </span>
                        </div>

                        {puestos.length === 0 ? (
                            <div className={styles.mensajeVacio}>
                                No se encontraron puestos que coincidan con los criterios ingresados.
                            </div>
                        ) : (
                            <div className={styles.tablaContenedor}>
                                <table className={styles.tabla}>
                                    <thead>
                                        <tr>
                                            <th>Código</th>
                                            <th>Puesto</th>
                                            <th>Empresa</th>
                                            <th className={styles.columnaNumero}>Total candidatos</th>
                                            <th className={styles.columnaNumero}>Completados</th>
                                            <th className={styles.columnaAccion}>Acción</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {puestos.map((puesto) => (
                                            <tr key={puesto.id}>
                                                <td>{puesto.codigo}</td>
                                                <td>{puesto.nombre}</td>
                                                <td>{puesto.empresa}</td>
                                                <td className={styles.columnaNumero}>
                                                    {puesto.totalCandidatos}
                                                </td>
                                                <td className={styles.columnaNumero}>
                                                    {puesto.evaluacionesCompletadas}
                                                </td>
                                                <td className={styles.columnaAccion}>
                                                    <button
                                                        type="button"
                                                        className={styles.botonTabla}
                                                        onClick={() => emitirOrdenMerito(puesto)}
                                                        disabled={consultandoEvaluacionesId === puesto.id}
                                                    >
                                                        {consultandoEvaluacionesId === puesto.id
                                                            ? "Cargando..."
                                                            : "Emitir orden de mérito"}
                                                    </button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </section>
                )}

            </main>

            {/* MODAL DE SELECCIÓN DE EVALUACIÓN */}

            <dialog
                ref={modalEvaluacionesRef}
                className={styles.modalSeleccion}
                onCancel={(e) => {
                    e.preventDefault();
                    cerrarModalEvaluaciones();
                }}
            >
                <div className={styles.modalCabecera}>
                    <h2>Seleccione una o todas las evaluaciones</h2>
                </div>

                <div className={styles.modalCuerpo}>
                    {puestoSeleccionado && (
                        <p className={styles.modalDescripcion}>
                            Puesto: <strong>{puestoSeleccionado.codigo} - {puestoSeleccionado.nombre}</strong> ({puestoSeleccionado.empresa}).
                        </p>
                    )}

                    <div className={styles.listaEvaluaciones}>
                        <label className={styles.opcionEvaluacion}>
                            <input
                                type="radio"
                                name="evaluacionSeleccionada"
                                value="TODAS"
                                checked={evaluacionElegida === "TODAS"}
                                onChange={() => setEvaluacionElegida("TODAS")}
                            />
                            <div className={styles.opcionTexto}>
                                <strong>Todas las evaluaciones del puesto</strong>
                                <span className={styles.opcionSubtexto}>
                                    Incluye todos los candidatos evaluados para el puesto.
                                </span>
                            </div>
                        </label>

                        {evaluacionesPuesto.map((ev) => {
                            const sinCompletados = ev.completados === 0;
                            return (
                                <label
                                    key={ev.id}
                                    className={`${styles.opcionEvaluacion} ${
                                        sinCompletados ? styles.opcionDeshabilitada : ""
                                    }`}
                                >
                                    <input
                                        type="radio"
                                        name="evaluacionSeleccionada"
                                        value={String(ev.id)}
                                        disabled={sinCompletados}
                                        checked={evaluacionElegida === String(ev.id)}
                                        onChange={() => setEvaluacionElegida(String(ev.id))}
                                    />
                                    <div className={styles.opcionTexto}>
                                        <strong>{ev.codigo}</strong>
                                        <span className={styles.opcionSubtexto}>
                                            {ev.descripcion}
                                            {sinCompletados ? " — Sin cuestionarios completados" : ""}
                                        </span>
                                    </div>
                                </label>
                            );
                        })}
                    </div>
                </div>

                <div className={styles.modalPie}>
                    <button
                        type="button"
                        className={styles.botonSecundario}
                        onClick={cerrarModalEvaluaciones}
                    >
                        Cancelar
                    </button>
                    <button
                        type="button"
                        className={styles.botonPrincipal}
                        onClick={generarReporte}
                    >
                        Generar
                    </button>
                </div>
            </dialog>

            <VentanaModal
                abierta={ventana !== null}
                tipo={ventana?.tipo}
                titulo={ventana?.titulo}
                mensaje={ventana?.mensaje || ""}
                onCerrar={cerrarMensaje}
            />

        </div>
    );
}
