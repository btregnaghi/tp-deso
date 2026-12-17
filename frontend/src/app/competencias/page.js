"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";

import CampoFormulario from "../../components/CampoFormulario";
import VentanaModal from "../../components/VentanaModal";

import styles from "./competencias.module.css";
import { fetchApi } from "../../lib/auth";

const TIPOS_COMPETENCIA = [
    { valor: "TECNICA", etiqueta: "Técnica" },
    { valor: "ACTITUDINAL", etiqueta: "Actitudinal" }
];

const ERRORES_INICIALES = {
    codigo: "",
    nombre: "",
    descripcion: "",
    tipo: "",
    general: ""
};

/**
 * Emite una suave alerta auditiva mediante Web Audio API sin bloquear el flujo
 * si el navegador no tiene soporte o permisos de audio.
 */
function emitirAlertaAuditiva() {
    try {
        const AudioCtx =
            window.AudioContext || window.webkitAudioContext;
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

export default function AltaCompetenciaPage() {
    const router = useRouter();
    const codigoInputRef = useRef(null);

    // ==========================================
    // ESTADO DEL FORMULARIO (CU013)
    // ==========================================

    const [codigo, setCodigo] = useState("");
    const [nombre, setNombre] = useState("");
    const [descripcion, setDescripcion] = useState("");
    const [tipo, setTipo] = useState("");

    const [errores, setErrores] = useState(ERRORES_INICIALES);
    const [guardando, setGuardando] = useState(false);

    // ==========================================
    // MODALES DE RESPUESTA
    // ==========================================

    const [competenciaCreada, setCompetenciaCreada] = useState(null);
    const [ventanaError, setVentanaError] = useState(null);

    // ==========================================
    // LISTADO DE COMPETENCIAS ACTIVAS
    // ==========================================

    const [competencias, setCompetencias] = useState([]);
    const [cargandoListado, setCargandoListado] = useState(true);
    const [errorListado, setErrorListado] = useState("");

    async function recargarCompetencias() {
        try {
            const respuesta = await fetchApi("/api/competencias/detalle", {
                cache: "no-store"
            });
            if (!respuesta.ok) {
                throw new Error(
                    "No se pudo conectar con el servidor backend (http://localhost:8080)."
                );
            }
            const datos = await respuesta.json();
            if (Array.isArray(datos)) {
                setCompetencias(datos);
                setErrorListado("");
            }
        } catch (error) {
            setErrorListado(
                error.message ||
                    "No se pudo conectar con el servidor backend (http://localhost:8080)."
            );
        } finally {
            setCargandoListado(false);
        }
    }

    useEffect(() => {
        let activo = true;

        async function cargarInicial() {
            try {
                const respuesta = await fetchApi("/api/competencias/detalle", {
                    cache: "no-store"
                });
                if (!respuesta.ok) {
                    throw new Error(
                        "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                    );
                }
                const datos = await respuesta.json();
                if (activo && Array.isArray(datos)) {
                    setCompetencias(datos);
                    setErrorListado("");
                }
            } catch (error) {
                if (activo) {
                    setErrorListado(
                        error.message ||
                            "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                    );
                }
            } finally {
                if (activo) {
                    setCargandoListado(false);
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
    // LIMPIEZA Y VALIDACIONES (CU013 - 2.A)
    // ==========================================

    function limpiarErrorCampo(campo) {
        setErrores((anteriores) => ({
            ...anteriores,
            [campo]: "",
            general: ""
        }));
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

        if (!tipo) {
            nuevosErrores.tipo = "El tipo de competencia es obligatorio.";
            omisiones.push("Tipo");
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
    // ENVÍO DEL FORMULARIO (CU013 - PASOS 2 Y 3)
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
            const respuesta = await fetchApi("/api/competencias", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    codigo: codigo.trim().toUpperCase(),
                    nombre: nombre.trim().toUpperCase(),
                    descripcion: descripcion.trim().toUpperCase(),
                    tipo
                })
            });

            if (!respuesta.ok) {
                const cuerpoError = await respuesta
                    .json()
                    .catch(() => ({}));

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
                        : "No se pudo registrar la competencia.");
                setVentanaError(mensajeError);
                return;
            }

            const creada = await respuesta.json();
            setCompetenciaCreada(creada);
            await recargarCompetencias();
        } catch {
            emitirAlertaAuditiva();
            setVentanaError(
                "No se pudo conectar con el servidor para registrar la competencia."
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
        setTipo("");
        setErrores(ERRORES_INICIALES);
    }

    function cargarOtraCompetencia() {
        setCompetenciaCreada(null);
        limpiarFormulario();
        setTimeout(() => {
            codigoInputRef.current?.focus();
        }, 0);
    }

    function finalizarAlta() {
        setCompetenciaCreada(null);
        router.push("/consultor");
    }

    function cancelarAlta() {
        if (guardando) {
            return;
        }
        router.push("/consultor");
    }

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
                    <span className={styles.consultor}>Consultor</span>
                </nav>
            </header>

            {/* CONTENIDO PRINCIPAL */}

            <main className={styles.contenido}>
                <h1>Dar de alta competencia</h1>
                <p className={styles.subtitulo}>
                    Complete todos los datos requeridos. Los campos literales se
                    registran siempre en mayúsculas.
                </p>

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
                            placeholder="EJ: COMP09"
                            obligatorio={true}
                            maxLength={50}
                            error={errores.codigo}
                            deshabilitado={guardando}
                            onChange={(evento) => {
                                setCodigo(evento.target.value.toUpperCase());
                                limpiarErrorCampo("codigo");
                            }}
                        />

                        <CampoFormulario
                            id="nombre"
                            etiqueta="Nombre"
                            valor={nombre}
                            placeholder="EJ: ARQUITECTURA DE SOFTWARE"
                            obligatorio={true}
                            maxLength={100}
                            error={errores.nombre}
                            deshabilitado={guardando}
                            onChange={(evento) => {
                                setNombre(evento.target.value.toUpperCase());
                                limpiarErrorCampo("nombre");
                            }}
                        />

                        <CampoFormulario
                            id="tipo"
                            etiqueta="Tipo de competencia"
                            tipo="select"
                            valor={tipo}
                            placeholder="Seleccione un tipo"
                            obligatorio={true}
                            opciones={TIPOS_COMPETENCIA}
                            error={errores.tipo}
                            deshabilitado={guardando}
                            onChange={(evento) => {
                                setTipo(evento.target.value);
                                limpiarErrorCampo("tipo");
                            }}
                        />

                        <div className={styles.campoCompleto}>
                            <CampoFormulario
                                id="descripcion"
                                etiqueta="Descripción"
                                tipo="textarea"
                                valor={descripcion}
                                placeholder="INGRESE UNA DESCRIPCIÓN DE LA COMPETENCIA"
                                obligatorio={true}
                                maxLength={255}
                                filas={3}
                                error={errores.descripcion}
                                deshabilitado={guardando}
                                onChange={(evento) => {
                                    setDescripcion(
                                        evento.target.value.toUpperCase()
                                    );
                                    limpiarErrorCampo("descripcion");
                                }}
                            />
                        </div>
                    </div>

                    {errores.general && (
                        <div
                            className={styles.errorFormulario}
                            role="alert"
                        >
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
                                <circle
                                    cx="10"
                                    cy="14"
                                    r="1"
                                    fill="white"
                                />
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
                            disabled={guardando}
                        >
                            {guardando ? "Guardando..." : "Aceptar"}
                        </button>
                    </div>
                </form>

                {/* LISTADO INFORMATIVO DE COMPETENCIAS ACTIVAS */}

                <section className={styles.resultados}>
                    <h2>Competencias activas registradas</h2>

                    {cargandoListado ? (
                        <p className={styles.mensaje}>
                            Cargando competencias...
                        </p>
                    ) : errorListado ? (
                        <p className={styles.mensaje} role="alert">
                            {errorListado}
                        </p>
                    ) : competencias.length === 0 ? (
                        <p className={styles.mensaje}>
                            No hay competencias activas registradas.
                        </p>
                    ) : (
                        <table className={styles.tabla}>
                            <thead>
                                <tr>
                                    <th>Código</th>
                                    <th>Nombre</th>
                                    <th>Tipo</th>
                                    <th>Descripción</th>
                                </tr>
                            </thead>
                            <tbody>
                                {competencias.map((item) => (
                                    <tr key={item.id}>
                                        <td>{item.codigo}</td>
                                        <td>{item.nombre}</td>
                                        <td>
                                            {item.tipo === "TECNICA"
                                                ? "Técnica"
                                                : "Actitudinal"}
                                        </td>
                                        <td>{item.descripcion || "-"}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </section>
            </main>

            {/* MODAL DE ÉXITO (CU013 - PASOS 3 A 5.A) */}

            <VentanaModal
                abierta={competenciaCreada !== null}
                tipo="exito"
                mensaje={
                    competenciaCreada
                        ? `La competencia ${competenciaCreada.nombre} se ha creado correctamente. ¿Desea cargar otra?`
                        : ""
                }
                onCerrar={finalizarAlta}
                botones={[
                    {
                        texto: "SI",
                        onClick: cargarOtraCompetencia,
                        principal: true
                    },
                    {
                        texto: "NO",
                        onClick: finalizarAlta
                    }
                ]}
            />

            {/* MODAL DE ERROR (CU013 - PASO 2.B / SERVIDOR) */}

            <VentanaModal
                abierta={ventanaError !== null}
                tipo="error"
                mensaje={ventanaError || ""}
                onCerrar={() => setVentanaError(null)}
            />
        </div>
    );
}
