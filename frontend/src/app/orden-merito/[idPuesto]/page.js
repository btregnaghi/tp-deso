"use client";

import { Suspense, useEffect, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import styles from "./orden-merito-resultado.module.css";
import { fetchApi } from "../../../lib/auth";

function formatearFechaHora(valor) {
    if (!valor) {
        return "—";
    }

    const fecha = new Date(valor);
    if (Number.isNaN(fecha.getTime())) {
        return valor;
    }

    return fecha.toLocaleString("es-AR", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit"
    });
}

function formatearPuntaje(puntaje) {
    if (puntaje === null || puntaje === undefined) {
        return "—";
    }
    return Number(puntaje).toFixed(2);
}

function describirEstado(estado) {
    const mapa = {
        COMPLETADO: "No alcanzó ponderación mínima",
        INCOMPLETO: "Incompleto",
        SIN_CONTESTAR: "Sin contestar",
        EN_PROCESO: "En proceso",
        ACTIVO: "Activo"
    };
    return mapa[estado] || estado;
}

function ContenidoReporteOrdenMerito() {
    const router = useRouter();
    const params = useParams();
    const searchParams = useSearchParams();

    const idPuesto = params?.idPuesto;
    const idEvaluacion = searchParams.get("idEvaluacion");

    const [reporte, setReporte] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        if (!idPuesto) {
            return;
        }

        async function cargarReporte() {
            setCargando(true);
            setError("");

            try {
                const url = idEvaluacion
                    ? `/api/orden-merito/puestos/${idPuesto}?idEvaluacion=${encodeURIComponent(idEvaluacion)}`
                    : `/api/orden-merito/puestos/${idPuesto}`;

                const respuesta = await fetchApi(url, { cache: "no-store" });

                if (!respuesta.ok) {
                    const detalle = await respuesta.json().catch(() => null);
                    throw new Error(
                        detalle?.mensaje || "No se pudo generar el orden de mérito."
                    );
                }

                setReporte(await respuesta.json());
            } catch (err) {
                setError(err.message || "Ocurrió un error al consultar el reporte.");
            } finally {
                setCargando(false);
            }
        }

        cargarReporte();
    }, [idPuesto, idEvaluacion]);

    function descargarPdf() {
        window.print();
    }

    return (
        <div className={styles.pagina}>

            <div className={styles.soloPantalla}>
                <Encabezado
                    rol="Consultor"
                    rutaInicio="/consultor"
                    onCerrarSesion={() => router.replace("/")}
                />
            </div>

            <main className={styles.contenido}>

                <div className={`${styles.barraAcciones} ${styles.soloPantalla}`}>
                    <button
                        type="button"
                        className={styles.botonSecundario}
                        onClick={() => router.push("/orden-merito")}
                    >
                        Volver a puestos
                    </button>

                    {reporte && (
                        <button
                            type="button"
                            className={styles.botonPrincipal}
                            onClick={descargarPdf}
                        >
                            Descargar PDF / Imprimir
                        </button>
                    )}
                </div>

                {cargando ? (
                    <div className={styles.estadoCarga}>
                        Generando orden de mérito...
                    </div>
                ) : error ? (
                    <div className={styles.estadoError}>
                        <p>{error}</p>
                        <button
                            type="button"
                            className={styles.botonSecundario}
                            onClick={() => router.push("/orden-merito")}
                        >
                            Volver
                        </button>
                    </div>
                ) : reporte && (
                    <article className={styles.hojaReporte}>

                        <header className={styles.cabeceraReporte}>
                            <div>
                                <div className={styles.marcaSistema}>
                                    Capit@l Humano — Gestión de evaluaciones de perfiles
                                </div>
                                <h1>Orden de Mérito</h1>
                            </div>
                            <div className={styles.fechaEmision}>
                                <div>
                                    <strong>Fecha de emisión:</strong> {formatearFechaHora(reporte.fechaEmision)}
                                </div>
                                <div>
                                    <strong>Emitido por:</strong> {reporte.emitidoPor}
                                </div>
                            </div>
                        </header>

                        <section className={styles.metadatos}>
                            <div className={styles.datoMeta}>
                                <span className={styles.etiquetaMeta}>Empresa</span>
                                <span className={styles.valorMeta}>{reporte.nombreEmpresa}</span>
                            </div>
                            <div className={styles.datoMeta}>
                                <span className={styles.etiquetaMeta}>Código de puesto</span>
                                <span className={styles.valorMeta}>{reporte.codigoPuesto}</span>
                            </div>
                            <div className={styles.datoMeta}>
                                <span className={styles.etiquetaMeta}>Puesto</span>
                                <span className={styles.valorMeta}>{reporte.nombrePuesto}</span>
                            </div>
                            <div className={styles.datoMeta}>
                                <span className={styles.etiquetaMeta}>Evaluación</span>
                                <span className={styles.valorMeta}>
                                    {reporte.codigoEvaluacion || "Todas las evaluaciones"}
                                </span>
                            </div>
                        </section>

                        <div className={styles.resumenTotales}>
                            <div className={styles.tarjetaResumen}>
                                Candidatos aprobados:
                                <strong>{reporte.aprobados.length}</strong>
                            </div>
                            <div className={styles.tarjetaResumen}>
                                No aprobados / Incompletos:
                                <strong>{reporte.noAprobados.length}</strong>
                            </div>
                            <div className={styles.tarjetaResumen}>
                                Total evaluados:
                                <strong>{reporte.aprobados.length + reporte.noAprobados.length}</strong>
                            </div>
                        </div>

                        {/* CANDIDATOS APROBADOS */}

                        <section className={styles.seccionTabla}>
                            <h2>Candidatos aprobados</h2>

                            {reporte.aprobados.length === 0 ? (
                                <div className={styles.mensajeVacio}>
                                    Ningún candidato alcanzó las ponderaciones mínimas requeridas para el puesto.
                                </div>
                            ) : (
                                <div className={styles.tablaContenedor}>
                                    <table className={styles.tabla}>
                                        <thead>
                                            <tr>
                                                <th className={styles.columnaCentro}>Orden</th>
                                                <th className={styles.columnaCentro}>Nro. candidato</th>
                                                <th>Apellido y nombre</th>
                                                <th>Documento</th>
                                                <th className={styles.columnaCentro}>Puntaje</th>
                                                <th>Inicio</th>
                                                <th>Finalización</th>
                                                <th className={styles.columnaCentro}>Accesos</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {reporte.aprobados.map((cand, indice) => (
                                                <tr key={`${cand.nroCandidato}-${indice}`}>
                                                    <td className={styles.columnaCentro}>
                                                        <span className={styles.posicionBadge}>
                                                            {indice + 1}°
                                                        </span>
                                                    </td>
                                                    <td className={styles.columnaCentro}>
                                                        {cand.nroCandidato}
                                                    </td>
                                                    <td>
                                                        {cand.apellido}, {cand.nombre}
                                                    </td>
                                                    <td>
                                                        {cand.tipoDocumento} {cand.numeroDocumento}
                                                    </td>
                                                    <td className={`${styles.columnaCentro} ${styles.puntajeDestacado}`}>
                                                        {formatearPuntaje(cand.puntaje)}
                                                    </td>
                                                    <td>{formatearFechaHora(cand.fechaInicio)}</td>
                                                    <td>{formatearFechaHora(cand.fechaFin)}</td>
                                                    <td className={styles.columnaCentro}>
                                                        {cand.cantidadAccesos}
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                        </section>

                        {/* CANDIDATOS NO APROBADOS O INCOMPLETOS */}

                        <section className={styles.seccionTabla}>
                            <h2>Candidatos rechazados o con cuestionario incompleto</h2>

                            {reporte.noAprobados.length === 0 ? (
                                <div className={styles.mensajeVacio}>
                                    No hay candidatos rechazados ni con cuestionarios incompletos.
                                </div>
                            ) : (
                                <div className={styles.tablaContenedor}>
                                    <table className={styles.tabla}>
                                        <thead>
                                            <tr>
                                                <th className={styles.columnaCentro}>Nro. candidato</th>
                                                <th>Apellido y nombre</th>
                                                <th>Documento</th>
                                                <th>Estado</th>
                                                <th className={styles.columnaCentro}>Puntaje</th>
                                                <th>Inicio</th>
                                                <th>Finalización</th>
                                                <th className={styles.columnaCentro}>Accesos</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {reporte.noAprobados.map((cand, indice) => (
                                                <tr key={`${cand.nroCandidato}-${indice}`}>
                                                    <td className={styles.columnaCentro}>
                                                        {cand.nroCandidato}
                                                    </td>
                                                    <td>
                                                        {cand.apellido}, {cand.nombre}
                                                    </td>
                                                    <td>
                                                        {cand.tipoDocumento} {cand.numeroDocumento}
                                                    </td>
                                                    <td>
                                                        <span
                                                            className={`${styles.estadoBadge} ${
                                                                cand.estado === "COMPLETADO"
                                                                    ? styles.estadoNoAlcanzo
                                                                    : cand.estado === "INCOMPLETO"
                                                                        ? styles.estadoIncompleto
                                                                        : ""
                                                            }`}
                                                        >
                                                            {describirEstado(cand.estado)}
                                                        </span>
                                                    </td>
                                                    <td className={styles.columnaCentro}>
                                                        {formatearPuntaje(cand.puntaje)}
                                                    </td>
                                                    <td>{formatearFechaHora(cand.fechaInicio)}</td>
                                                    <td>{formatearFechaHora(cand.fechaFin)}</td>
                                                    <td className={styles.columnaCentro}>
                                                        {cand.cantidadAccesos}
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                        </section>

                    </article>
                )}

            </main>

        </div>
    );
}

export default function ReporteOrdenMeritoPage() {
    return (
        <Suspense fallback={null}>
            <ContenidoReporteOrdenMerito />
        </Suspense>
    );
}
