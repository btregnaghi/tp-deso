"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import VentanaModal from "../../../components/VentanaModal";
import { cerrarSesionBackend, obtenerSesion, fetchApi } from "../../../lib/auth";

import styles from "./importar.module.css";

const COLUMNAS_CSV = [
    "Nro candidato",
    "Apellido",
    "Nombre",
    "Nro documento",
    "Tipo documento",
    "Fecha de nacimiento",
    "Género",
    "Nacionalidad",
    "Email",
    "Escolaridad",
    "Eliminado"
];

const CONTENIDO_EJEMPLO_CSV = [
    "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado",
    "1017;Alvarez;Valentina;40888111;DNI;1997-04-15;M;Argentina;valentina.alvarez@mail.com;UNIVERSITARIO_COMPLETO;False",
    "1018;Mendoza;Lucas;39222444;DNI;1995-09-22;H;Argentina;lucas.mendoza@mail.com;UNIVERSITARIO_INCOMPLETO;False"
].join("\n");

export default function ImportarCandidatosPage() {

    const router = useRouter();
    const inputArchivoRef = useRef(null);

    const [etiquetaRol, setEtiquetaRol] = useState("Consultor");
    const [archivo, setArchivo] = useState(null);
    const [errorArchivo, setErrorArchivo] = useState("");
    const [importando, setImportando] = useState(false);
    const [progreso, setProgreso] = useState(0);
    const [resultado, setResultado] = useState(null);
    const [modalError, setModalError] = useState("");

    useEffect(() => {
        const sesion = obtenerSesion();
        if (sesion && sesion.tipoAcceso === "CONSULTOR" && sesion.usuario) {
            setEtiquetaRol(`Consultor · ${sesion.usuario}`);
        }
    }, []);

    // Avance visual mientras dura la importación (CU006 Requerimiento Especial)
    useEffect(() => {
        if (!importando) {
            setProgreso(0);
            return;
        }
        setProgreso(20);
        const intervalo = window.setInterval(() => {
            setProgreso((anterior) => (anterior < 90 ? anterior + 12 : anterior));
        }, 250);
        return () => window.clearInterval(intervalo);
    }, [importando]);

    async function cerrarSesion() {
        await cerrarSesionBackend();
        router.replace("/");
    }

    function seleccionarArchivo(archivoElegido) {
        setErrorArchivo("");
        if (!archivoElegido) {
            setArchivo(null);
            return;
        }
        if (!archivoElegido.name.toLowerCase().endsWith(".csv")) {
            setArchivo(null);
            setErrorArchivo("Debe seleccionar un archivo con extensión .csv.");
            return;
        }
        setArchivo(archivoElegido);
    }

    function manejarCambioInput(evento) {
        const seleccionado = evento.target.files?.[0] || null;
        seleccionarArchivo(seleccionado);
    }

    function manejarDrop(evento) {
        evento.preventDefault();
        if (importando) {
            return;
        }
        const arrastrado = evento.dataTransfer.files?.[0] || null;
        seleccionarArchivo(arrastrado);
    }

    function descargarEjemplo() {
        const blob = new Blob(["\uFEFF" + CONTENIDO_EJEMPLO_CSV], {
            type: "text/csv;charset=utf-8;"
        });
        const url = window.URL.createObjectURL(blob);
        const enlace = document.createElement("a");
        enlace.href = url;
        enlace.download = "ejemplo-candidatos.csv";
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        window.URL.revokeObjectURL(url);
    }

    async function manejarImportacion(evento) {
        evento.preventDefault();

        if (importando) {
            return;
        }

        if (!archivo) {
            setErrorArchivo("Debe seleccionar un archivo CSV para importar.");
            return;
        }

        setErrorArchivo("");
        setImportando(true);

        try {
            const formData = new FormData();
            formData.append("archivo", archivo);

            const respuesta = await fetchApi("/api/candidatos/importar", {
                method: "POST",
                body: formData
            });

            if (!respuesta.ok) {
                const error = await respuesta.json().catch(() => ({}));
                throw new Error(
                    error.mensaje || "No se pudo realizar la importación de candidatos."
                );
            }

            const datos = await respuesta.json();
            setProgreso(100);
            setResultado(datos);
        } catch (error) {
            setModalError(
                error.message || "Ocurrió un error al importar los candidatos."
            );
        } finally {
            setImportando(false);
        }
    }

    function aceptarResultado() {
        setResultado(null);
        router.push("/consultor");
    }

    function formatearTamano(bytes) {
        if (bytes < 1024) {
            return `${bytes} B`;
        }
        return `${(bytes / 1024).toFixed(1)} KB`;
    }

    return (
        <div className={styles.pagina}>
            <Encabezado
                rol={etiquetaRol}
                rutaInicio="/consultor"
                onCerrarSesion={cerrarSesion}
            />

            <main className={styles.contenido}>
                <section className={styles.cabecera}>
                    <h1>Importar candidatos</h1>
                    <p>
                        Seleccione el archivo CSV exportado desde el sistema de gestión de Candidatos y CV.
                    </p>
                </section>

                <form className={styles.tarjeta} onSubmit={manejarImportacion} noValidate>
                    <div
                        className={styles.zonaArchivo}
                        onDragOver={(evento) => evento.preventDefault()}
                        onDrop={manejarDrop}
                    >
                        <input
                            ref={inputArchivoRef}
                            id="archivoCsv"
                            type="file"
                            accept=".csv,text/csv"
                            className={styles.inputOculto}
                            onChange={manejarCambioInput}
                            disabled={importando}
                        />

                        <svg
                            width="36"
                            height="36"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="1.5"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            aria-hidden="true"
                            className={styles.iconoSubida}
                        >
                            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
                            <polyline points="17 8 12 3 7 8" />
                            <line x1="12" y1="3" x2="12" y2="15" />
                        </svg>

                        <p className={styles.textoZona}>
                            Arrastre un archivo <strong>.csv</strong> aquí o selecciónelo desde su equipo.
                        </p>

                        <button
                            type="button"
                            className={styles.botonSeleccionar}
                            onClick={() => inputArchivoRef.current?.click()}
                            disabled={importando}
                        >
                            Seleccionar archivo CSV
                        </button>

                        {archivo && (
                            <p className={styles.archivoSeleccionado}>
                                Archivo seleccionado: <strong>{archivo.name}</strong> ({formatearTamano(archivo.size)})
                            </p>
                        )}
                    </div>

                    {errorArchivo && (
                        <p className={styles.errorMensaje} role="alert">
                            {errorArchivo}
                        </p>
                    )}

                    {/* Indicador de avance / reloj (CU006 Requerimiento Especial) */}
                    {importando && (
                        <div className={styles.progresoContenedor} aria-live="polite">
                            <div className={styles.progresoCabecera}>
                                <span className={styles.relojEstado}>
                                    <svg
                                        width="16"
                                        height="16"
                                        viewBox="0 0 24 24"
                                        fill="none"
                                        stroke="currentColor"
                                        strokeWidth="2"
                                        strokeLinecap="round"
                                        strokeLinejoin="round"
                                        aria-hidden="true"
                                    >
                                        <circle cx="12" cy="12" r="10" />
                                        <polyline points="12 6 12 12 16 14" />
                                    </svg>
                                    Importando candidatos, por favor aguarde...
                                </span>
                                <span>{progreso}%</span>
                            </div>
                            <div className={styles.barraFondo}>
                                <div
                                    className={styles.barraRelleno}
                                    style={{ width: `${progreso}%` }}
                                />
                            </div>
                        </div>
                    )}

                    {/* Especificación de formato CSV */}
                    <section className={styles.especificacion}>
                        <div className={styles.especificacionCabecera}>
                            <h2>Formato esperado del archivo (separado por ;)</h2>
                            <button
                                type="button"
                                className={styles.botonEjemplo}
                                onClick={descargarEjemplo}
                                disabled={importando}
                            >
                                Descargar ejemplo CSV
                            </button>
                        </div>
                        <p className={styles.columnas}>
                            {COLUMNAS_CSV.join(" ; ")}
                        </p>
                        <p className={styles.notaFormato}>
                            Clave única por fila: <strong>Nro candidato</strong>. Fecha: <code>aaaa-mm-dd</code>.
                            Tipo documento: <code>DNI</code>, <code>LE</code>, <code>LC</code> o <code>PP</code>.
                            Género: <code>H</code>/<code>M</code>. Eliminado: <code>True</code>/<code>False</code>.
                        </p>
                    </section>

                    <div className={styles.botones}>
                        <button
                            type="button"
                            className={styles.botonCancelar}
                            onClick={() => router.push("/consultor")}
                            disabled={importando}
                        >
                            Cancelar
                        </button>
                        <button
                            type="submit"
                            className={styles.botonImportar}
                            disabled={importando || !archivo}
                        >
                            {importando ? "Importando..." : "Importar"}
                        </button>
                    </div>
                </form>
            </main>

            <footer className={styles.piePagina}>
                Capit@l Humano — Gestión de evaluaciones de perfiles
            </footer>

            {/* Resultado exitoso con estadísticas (CU006 paso 4) */}
            <VentanaModal
                abierta={resultado !== null}
                tipo="exito"
                titulo="Importación realizada con éxito"
                mensaje={
                    resultado ? (
                        <span>
                            La importación de candidatos finalizó correctamente.
                            <br />
                            <br />
                            <strong>Candidatos creados:</strong> {resultado.creados}
                            <br />
                            <strong>Candidatos actualizados:</strong> {resultado.actualizados}
                            <br />
                            <strong>Candidatos eliminados:</strong> {resultado.eliminados}
                        </span>
                    ) : ""
                }
                botones={[
                    {
                        texto: "Aceptar",
                        principal: true,
                        onClick: aceptarResultado
                    }
                ]}
                onCerrar={aceptarResultado}
            />

            {/* Error durante la importación */}
            <VentanaModal
                abierta={modalError !== ""}
                tipo="error"
                titulo="Error en la importación"
                mensaje={modalError}
                onCerrar={() => setModalError("")}
            />
        </div>
    );
}
