"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";

import CampoFormulario from "../../components/CampoFormulario";
import VentanaModal from "../../components/VentanaModal";

import styles from "./factores.module.css";
import { fetchApi } from "../../lib/auth";

const ERRORES_INICIALES = {
    codigo: "",
    nombre: "",
    descripcion: "",
    competenciaId: "",
    nroOrden: "",
    general: ""
};

/**
 * Emite una suave alerta auditiva mediante Web Audio API sin bloquear el flujo
 * si el navegador no tiene soporte o permisos de audio.
 */
function emitirAlertaAuditiva() {
    try {
        const AudioCtx = window.AudioContext || window.webkitAudioContext;
        if (!AudioCtx) {
            return;
        }
        const contexto = new AudioCtx();
        const oscilador = contexto.createOscillator();
        const ganancia = contexto.createGain();

        oscilador.type = "sine";
        oscilador.frequency.setValueAtTime(520, contexto.currentTime);
        ganancia.gain.setValueAtTime(0.05, contexto.currentTime);
        ganancia.gain.exponentialRampToValueAtTime(
            0.001,
            contexto.currentTime + 0.18
        );

        oscilador.connect(ganancia);
        ganancia.connect(contexto.destination);

        oscilador.start();
        oscilador.stop(contexto.currentTime + 0.18);
        oscilador.onended = () => {
            contexto.close().catch(() => {});
        };
    } catch {
        // Ignorar si el navegador bloquea la reproducción de audio.
    }
}

function calcularSiguienteOrdenDisponible(factoresDeCompetencia) {
    const ocupados = new Set(
        factoresDeCompetencia
            .map((f) => f.nroOrden)
            .filter((n) => Number.isInteger(n) && n > 0)
    );
    let candidato = 1;
    while (ocupados.has(candidato)) {
        candidato += 1;
    }
    return candidato;
}

export default function AltaFactorPage() {
    const router = useRouter();
    const codigoInputRef = useRef(null);

    // ==========================================
    // ESTADO DEL FORMULARIO (CU017)
    // ==========================================

    const [codigo, setCodigo] = useState("");
    const [nombre, setNombre] = useState("");
    const [descripcion, setDescripcion] = useState("");
    const [competenciaId, setCompetenciaId] = useState("");
    const [nroOrden, setNroOrden] = useState("");

    const [errores, setErrores] = useState(ERRORES_INICIALES);
    const [guardando, setGuardando] = useState(false);

    // ==========================================
    // MODALES DE RESPUESTA
    // ==========================================

    const [factorCreado, setFactorCreado] = useState(null);
    const [ventanaError, setVentanaError] = useState(null);

    // ==========================================
    // DATOS DE REFERENCIA (COMPETENCIAS Y FACTORES)
    // ==========================================

    const [competencias, setCompetencias] = useState([]);
    const [factores, setFactores] = useState([]);
    const [cargandoDatos, setCargandoDatos] = useState(true);
    const [errorCarga, setErrorCarga] = useState("");

    async function recargarFactores() {
        try {
            const respuesta = await fetchApi("/api/factores/detalle", {
                cache: "no-store"
            });
            if (!respuesta.ok) {
                throw new Error(
                    "No se pudo conectar con el servidor backend (http://localhost:8080)."
                );
            }
            const datos = await respuesta.json();
            if (Array.isArray(datos)) {
                setFactores(datos);
                setErrorCarga("");
            }
        } catch (error) {
            setErrorCarga(
                error.message ||
                    "No se pudo conectar con el servidor backend (http://localhost:8080)."
            );
        }
    }

    useEffect(() => {
        let activo = true;

        async function cargarInicial() {
            try {
                const [respComp, respFact] = await Promise.all([
                    fetchApi("/api/competencias/select", { cache: "no-store" }),
                    fetchApi("/api/factores/detalle", { cache: "no-store" })
                ]);

                if (!respComp.ok || !respFact.ok) {
                    throw new Error(
                        "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                    );
                }

                const [datosComp, datosFact] = await Promise.all([
                    respComp.json(),
                    respFact.json()
                ]);

                if (activo) {
                    setCompetencias(Array.isArray(datosComp) ? datosComp : []);
                    setFactores(Array.isArray(datosFact) ? datosFact : []);
                    setErrorCarga("");
                }
            } catch (error) {
                if (activo) {
                    setErrorCarga(
                        error.message ||
                            "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                    );
                }
            } finally {
                if (activo) {
                    setCargandoDatos(false);
                }
            }
        }

        cargarInicial();
        codigoInputRef.current?.focus();

        return () => {
            activo = false;
        };
    }, []);

    // ==========================================
    // GESTIÓN DEL ORDEN DENTRO DE LA COMPETENCIA
    // ==========================================

    const factoresCompetenciaSeleccionada = useMemo(() => {
        if (!competenciaId) {
            return [];
        }
        const idComp = Number(competenciaId);
        return factores
            .filter((item) => item.competenciaId === idComp)
            .sort((a, b) => (a.nroOrden ?? 999) - (b.nroOrden ?? 999));
    }, [factores, competenciaId]);

    const ordenSugerido = useMemo(() => {
        if (!competenciaId) {
            return null;
        }
        return calcularSiguienteOrdenDisponible(
            factoresCompetenciaSeleccionada
        );
    }, [competenciaId, factoresCompetenciaSeleccionada]);

    const opcionesOrden = useMemo(() => {
        const ocupadosPorOrden = new Map();
        factoresCompetenciaSeleccionada.forEach((f) => {
            if (Number.isInteger(f.nroOrden) && f.nroOrden > 0) {
                ocupadosPorOrden.set(f.nroOrden, f.nombre);
            }
        });

        const maxExistente = factoresCompetenciaSeleccionada.reduce(
            (max, f) =>
                Number.isInteger(f.nroOrden) && f.nroOrden > max
                    ? f.nroOrden
                    : max,
            0
        );
        const limite = Math.max(10, maxExistente + 5);

        const lista = [];
        for (let n = 1; n <= limite; n += 1) {
            const nombreOcupante = ocupadosPorOrden.get(n);
            let etiqueta = String(n);
            if (nombreOcupante) {
                etiqueta = `${n} — En uso (${nombreOcupante})`;
            } else if (ordenSugerido === n) {
                etiqueta = `${n} — Sugerido (disponible)`;
            }
            lista.push({
                valor: String(n),
                etiqueta
            });
        }
        return lista;
    }, [factoresCompetenciaSeleccionada, ordenSugerido]);

    const factoresMostrados = competenciaId
        ? factoresCompetenciaSeleccionada
        : factores;

    // ==========================================
    // LIMPIEZA Y VALIDACIONES (CU017 - 2.A)
    // ==========================================

    function limpiarErrorCampo(campo) {
        setErrores((anteriores) => ({
            ...anteriores,
            [campo]: "",
            general: ""
        }));
    }

    function manejarCambioCompetencia(nuevoId) {
        setCompetenciaId(nuevoId);
        limpiarErrorCampo("competenciaId");
        limpiarErrorCampo("nroOrden");

        if (!nuevoId) {
            setNroOrden("");
            return;
        }

        const idNum = Number(nuevoId);
        const deEsaComp = factores.filter((f) => f.competenciaId === idNum);
        const sugerido = calcularSiguienteOrdenDisponible(deEsaComp);
        setNroOrden(String(sugerido));
    }

    function validarFormulario() {
        const nuevosErrores = { ...ERRORES_INICIALES };
        const omisiones = [];

        const codigoLimpio = codigo.trim();
        const nombreLimpio = nombre.trim();
        const descripcionLimpia = descripcion.trim();

        if (!codigoLimpio) {
            nuevosErrores.codigo = "El código es obligatorio.";
            omisiones.push("Código");
        } else if (codigoLimpio.length > 50) {
            nuevosErrores.codigo =
                "El código no puede superar los 50 caracteres.";
        }

        if (!nombreLimpio) {
            nuevosErrores.nombre = "El nombre es obligatorio.";
            omisiones.push("Nombre");
        } else if (nombreLimpio.length > 100) {
            nuevosErrores.nombre =
                "El nombre no puede superar los 100 caracteres.";
        }

        if (!competenciaId) {
            nuevosErrores.competenciaId = "La competencia es obligatoria.";
            omisiones.push("Competencia");
        }

        if (!nroOrden) {
            nuevosErrores.nroOrden = "El número de orden es obligatorio.";
            omisiones.push("Nro de orden");
        } else if (!Number.isInteger(Number(nroOrden)) || Number(nroOrden) <= 0) {
            nuevosErrores.nroOrden =
                "El número de orden debe ser mayor a cero.";
        }

        if (!descripcionLimpia) {
            nuevosErrores.descripcion = "La descripción es obligatoria.";
            omisiones.push("Descripción");
        } else if (descripcionLimpia.length > 255) {
            nuevosErrores.descripcion =
                "La descripción no puede superar los 255 caracteres.";
        }

        if (omisiones.length > 0) {
            nuevosErrores.general = `Debe completar los siguientes campos obligatorios: ${omisiones.join(", ")}.`;
        }

        setErrores(nuevosErrores);

        return Object.values(nuevosErrores).every((error) => error === "");
    }

    // ==========================================
    // ENVÍO DEL FORMULARIO (CU017 - PASOS 2 Y 3)
    // ==========================================

    async function manejarSubmit(evento) {
        evento.preventDefault();

        if (guardando) {
            return;
        }

        if (!validarFormulario()) {
            emitirAlertaAuditiva();
            return;
        }

        setGuardando(true);

        try {
            const respuesta = await fetchApi("/api/factores", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    codigo: codigo.trim().toUpperCase(),
                    nombre: nombre.trim().toUpperCase(),
                    descripcion: descripcion.trim().toUpperCase(),
                    competenciaId: Number(competenciaId),
                    nroOrden: Number(nroOrden)
                })
            });

            if (!respuesta.ok) {
                const cuerpoError = await respuesta.json().catch(() => ({}));

                const erroresCampo =
                    cuerpoError.erroresPorCampo ||
                    (!Array.isArray(cuerpoError.errores) &&
                    cuerpoError.errores &&
                    typeof cuerpoError.errores === "object"
                        ? cuerpoError.errores
                        : null);

                if (erroresCampo || cuerpoError.mensaje) {
                    setErrores((anteriores) => ({
                        ...anteriores,
                        ...(erroresCampo || {}),
                        general: cuerpoError.mensaje || ""
                    }));
                }

                emitirAlertaAuditiva();
                const mensajeError =
                    cuerpoError.mensaje ||
                    (respuesta.status >= 500
                        ? "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                        : "No se pudo registrar el factor.");
                setVentanaError(mensajeError);
                return;
            }

            const creado = await respuesta.json();
            setFactorCreado(creado);
            await recargarFactores();
        } catch {
            emitirAlertaAuditiva();
            setVentanaError(
                "No se pudo conectar con el servidor para registrar el factor."
            );
        } finally {
            setGuardando(false);
        }
    }

    // ==========================================
    // ACCIONES POST-REGISTRO Y CANCELACIÓN
    // ==========================================

    function limpiarFormulario() {
        setCodigo("");
        setNombre("");
        setDescripcion("");
        setCompetenciaId("");
        setNroOrden("");
        setErrores(ERRORES_INICIALES);
    }

    function cargarOtroFactor() {
        setFactorCreado(null);
        limpiarFormulario();
        setTimeout(() => {
            codigoInputRef.current?.focus();
        }, 0);
    }

    function finalizarAlta() {
        setFactorCreado(null);
        router.push("/consultor");
    }

    function cancelarAlta() {
        if (guardando) {
            return;
        }
        router.push("/consultor");
    }

    const sinCompetencias = !cargandoDatos && !errorCarga && competencias.length === 0;

    // ==========================================
    // INTERFAZ GRÁFICA
    // ==========================================

    return (
        <div className={styles.pagina}>
            {/* ENCABEZADO */}

            <header className={styles.encabezado}>
                <div className={styles.logo}>
                    Capit@l Humano
                    <span>Gestión de evaluaciones</span>
                </div>

                <nav className={styles.navegacion}>
                    <Link href="/consultor">Inicio</Link>
                    <Link href="/competencias">Competencias</Link>
                    <Link href="/factores">Factores</Link>
                    <span className={styles.consultor}>Consultor</span>
                </nav>
            </header>

            {/* CONTENIDO PRINCIPAL */}

            <main className={styles.contenido}>
                <h1>Dar de alta factor</h1>
                <p className={styles.subtitulo}>
                    Complete todos los datos requeridos. Los campos literales se
                    registran siempre en mayúsculas.
                </p>

                {sinCompetencias && (
                    <div className={styles.avisoPrecondicion} role="alert">
                        <span>
                            No existen competencias activas registradas. Debe crear
                            al menos una competencia antes de dar de alta un factor.
                        </span>
                        <Link href="/competencias" className={styles.enlaceAlta}>
                            Ir a Dar de alta competencia
                        </Link>
                    </div>
                )}

                <form
                    className={styles.formulario}
                    onSubmit={manejarSubmit}
                    noValidate
                >
                    <div className={styles.grillaCampos}>
                        <CampoFormulario
                            inputRef={codigoInputRef}
                            id="codigo"
                            etiqueta="Código"
                            valor={codigo}
                            placeholder="EJ: COMP01-F03"
                            obligatorio={true}
                            maxLength={50}
                            error={errores.codigo}
                            deshabilitado={guardando || sinCompetencias}
                            onChange={(evento) => {
                                setCodigo(evento.target.value.toUpperCase());
                                limpiarErrorCampo("codigo");
                            }}
                        />

                        <CampoFormulario
                            id="nombre"
                            etiqueta="Nombre"
                            valor={nombre}
                            placeholder="EJ: STREAMS Y LAMBDAS"
                            obligatorio={true}
                            maxLength={100}
                            error={errores.nombre}
                            deshabilitado={guardando || sinCompetencias}
                            onChange={(evento) => {
                                setNombre(evento.target.value.toUpperCase());
                                limpiarErrorCampo("nombre");
                            }}
                        />

                        <CampoFormulario
                            id="competenciaId"
                            etiqueta="Competencia"
                            tipo="select"
                            valor={competenciaId}
                            placeholder="Seleccione una competencia"
                            obligatorio={true}
                            opciones={competencias.map((item) => ({
                                valor: String(item.id),
                                etiqueta: item.nombre
                            }))}
                            error={errores.competenciaId}
                            deshabilitado={guardando || cargandoDatos || sinCompetencias}
                            onChange={(evento) =>
                                manejarCambioCompetencia(evento.target.value)
                            }
                        />

                        <CampoFormulario
                            id="nroOrden"
                            etiqueta="Nro de orden"
                            tipo="select"
                            valor={nroOrden}
                            placeholder={
                                competenciaId
                                    ? "Seleccione el número de orden"
                                    : "Seleccione primero una competencia"
                            }
                            obligatorio={true}
                            opciones={opcionesOrden}
                            error={errores.nroOrden}
                            deshabilitado={
                                guardando || !competenciaId || sinCompetencias
                            }
                            onChange={(evento) => {
                                setNroOrden(evento.target.value);
                                limpiarErrorCampo("nroOrden");
                            }}
                        />

                        <div className={styles.campoCompleto}>
                            <CampoFormulario
                                id="descripcion"
                                etiqueta="Descripción"
                                tipo="textarea"
                                valor={descripcion}
                                placeholder="INGRESE UNA DESCRIPCIÓN DEL FACTOR"
                                obligatorio={true}
                                maxLength={255}
                                filas={3}
                                error={errores.descripcion}
                                deshabilitado={guardando || sinCompetencias}
                                onChange={(evento) => {
                                    setDescripcion(
                                        evento.target.value.toUpperCase()
                                    );
                                    limpiarErrorCampo("descripcion");
                                }}
                            />
                        </div>
                    </div>

                    {competenciaId && (
                        <div className={styles.panelOrden}>
                            <strong>Orden actual en la competencia seleccionada:</strong>{" "}
                            {factoresCompetenciaSeleccionada.length === 0 ? (
                                <span>
                                    Sin factores cargados aún (orden sugerido: 1).
                                </span>
                            ) : (
                                <span>
                                    {factoresCompetenciaSeleccionada
                                        .map(
                                            (f) =>
                                                `${f.nroOrden ?? "-"}. ${f.nombre}`
                                        )
                                        .join(" | ")}{" "}
                                    — Siguiente disponible:{" "}
                                    <strong>{ordenSugerido}</strong>
                                </span>
                            )}
                        </div>
                    )}

                    {errores.general && (
                        <div className={styles.errorFormulario} role="alert">
                            <svg
                                width="14"
                                height="14"
                                viewBox="0 0 20 20"
                                aria-hidden="true"
                            >
                                <circle
                                    cx="10"
                                    cy="10"
                                    r="9"
                                    fill="currentColor"
                                />
                                <path
                                    d="M10 5.5v5"
                                    stroke="white"
                                    strokeWidth="2"
                                    strokeLinecap="round"
                                />
                                <circle cx="10" cy="14" r="1" fill="white" />
                            </svg>
                            <span>{errores.general}</span>
                        </div>
                    )}

                    <div className={styles.botonesFormulario}>
                        <button
                            type="button"
                            onClick={cancelarAlta}
                            disabled={guardando}
                        >
                            Cancelar
                        </button>

                        <button
                            type="submit"
                            className={styles.botonPrincipal}
                            disabled={guardando || sinCompetencias}
                        >
                            {guardando ? "Guardando..." : "Aceptar"}
                        </button>
                    </div>
                </form>

                {/* LISTADO INFORMATIVO DE FACTORES ACTIVOS */}

                <section className={styles.resultados}>
                    <h2>
                        {competenciaId
                            ? "Factores activos de la competencia seleccionada"
                            : "Factores activos registrados"}
                    </h2>

                    {cargandoDatos ? (
                        <p className={styles.mensaje}>Cargando factores...</p>
                    ) : errorCarga ? (
                        <p className={styles.mensaje} role="alert">
                            {errorCarga}
                        </p>
                    ) : factoresMostrados.length === 0 ? (
                        <p className={styles.mensaje}>
                            {competenciaId
                                ? "La competencia seleccionada todavía no posee factores activos."
                                : "No hay factores activos registrados."}
                        </p>
                    ) : (
                        <table className={styles.tabla}>
                            <thead>
                                <tr>
                                    <th>Competencia</th>
                                    <th>Orden</th>
                                    <th>Código</th>
                                    <th>Nombre</th>
                                    <th>Descripción</th>
                                </tr>
                            </thead>
                            <tbody>
                                {factoresMostrados.map((item) => (
                                    <tr key={item.id}>
                                        <td>{item.competenciaNombre}</td>
                                        <td>{item.nroOrden ?? "-"}</td>
                                        <td>{item.codigo}</td>
                                        <td>{item.nombre}</td>
                                        <td>{item.descripcion || "-"}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </section>
            </main>

            {/* MODAL DE ÉXITO (CU017 - PASOS 3 A 5.A) */}

            <VentanaModal
                abierta={factorCreado !== null}
                tipo="exito"
                mensaje={
                    factorCreado
                        ? `El factor ${factorCreado.nombre} se ha creado correctamente. ¿Desea cargar otro?`
                        : ""
                }
                onCerrar={finalizarAlta}
                botones={[
                    {
                        texto: "SI",
                        onClick: cargarOtroFactor,
                        principal: true
                    },
                    {
                        texto: "NO",
                        onClick: finalizarAlta
                    }
                ]}
            />

            {/* MODAL DE ERROR (CU017 - PASOS 2.B / 2.C / SERVIDOR) */}

            <VentanaModal
                abierta={ventanaError !== null}
                tipo="error"
                mensaje={ventanaError || ""}
                onCerrar={() => setVentanaError(null)}
            />
        </div>
    );
}
