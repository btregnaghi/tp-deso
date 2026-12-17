"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";

import CampoFormulario from "../../components/CampoFormulario";
import VentanaModal from "../../components/VentanaModal";

import styles from "./puestos.module.css";
import { fetchApi } from "../../lib/auth";

const ERRORES_INICIALES = {
    codigo: "",
    nombre: "",
    idEmpresa: "",
    descripcion: "",
    general: ""
};

function crearCaracteristicaVacia(clave) {
    return {
        clave,
        idCompetencia: "",
        ponderacionRequerida: "",
        errorCompetencia: "",
        errorPonderacion: ""
    };
}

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

export default function AltaPuestoPage() {
    const router = useRouter();
    const codigoInputRef = useRef(null);
    const siguienteClaveRef = useRef(2);

    // ==========================================
    // ESTADO DEL FORMULARIO (CU009)
    // ==========================================

    const [codigo, setCodigo] = useState("");
    const [nombre, setNombre] = useState("");
    const [idEmpresa, setIdEmpresa] = useState("");
    const [descripcion, setDescripcion] = useState("");
    const [caracteristicas, setCaracteristicas] = useState(() => [
        crearCaracteristicaVacia(1)
    ]);

    const [errores, setErrores] = useState(ERRORES_INICIALES);
    const [guardando, setGuardando] = useState(false);

    // ==========================================
    // MODALES DE RESPUESTA
    // ==========================================

    const [puestoCreado, setPuestoCreado] = useState(null);
    const [ventanaError, setVentanaError] = useState(null);

    // ==========================================
    // DATOS DE REFERENCIA (EMPRESAS, COMPETENCIAS, PUESTOS)
    // ==========================================

    const [empresas, setEmpresas] = useState([]);
    const [competencias, setCompetencias] = useState([]);
    const [puestos, setPuestos] = useState([]);
    const [cargandoDatos, setCargandoDatos] = useState(true);
    const [errorCarga, setErrorCarga] = useState("");

    async function recargarPuestos() {
        try {
            const respuesta = await fetchApi("/api/puestos/detalle", {
                cache: "no-store"
            });
            if (!respuesta.ok) {
                throw new Error(
                    "No se pudo conectar con el servidor backend (http://localhost:8080)."
                );
            }
            const datos = await respuesta.json();
            if (Array.isArray(datos)) {
                setPuestos(datos);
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
                const [respEmpresas, respCompetencias, respPuestos] =
                    await Promise.all([
                        fetchApi("/api/puestos/empresas", { cache: "no-store" }),
                        fetchApi("/api/competencias/select", { cache: "no-store" }),
                        fetchApi("/api/puestos/detalle", { cache: "no-store" })
                    ]);

                if (!respEmpresas.ok || !respCompetencias.ok || !respPuestos.ok) {
                    throw new Error(
                        "No se pudo conectar con el servidor backend (http://localhost:8080). Verificá que Spring Boot y PostgreSQL estén levantados."
                    );
                }

                const [datosEmpresas, datosCompetencias, datosPuestos] =
                    await Promise.all([
                        respEmpresas.json(),
                        respCompetencias.json(),
                        respPuestos.json()
                    ]);

                if (activo) {
                    setEmpresas(Array.isArray(datosEmpresas) ? datosEmpresas : []);
                    setCompetencias(
                        Array.isArray(datosCompetencias) ? datosCompetencias : []
                    );
                    setPuestos(Array.isArray(datosPuestos) ? datosPuestos : []);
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
        return () => {
            activo = false;
        };
    }, []);

    // ==========================================
    // GESTIÓN DE CARACTERÍSTICAS DEL PUESTO
    // ==========================================

    function agregarCaracteristica() {
        const claveNueva = siguienteClaveRef.current;
        siguienteClaveRef.current += 1;

        setCaracteristicas((anteriores) => [
            ...anteriores,
            crearCaracteristicaVacia(claveNueva)
        ]);
        setErrores((anteriores) => ({
            ...anteriores,
            general: ""
        }));
    }

    function quitarCaracteristica(clave) {
        setCaracteristicas((anteriores) =>
            anteriores.filter((item) => item.clave !== clave)
        );
        setErrores((anteriores) => ({
            ...anteriores,
            general: ""
        }));
    }

    function actualizarCaracteristica(clave, campo, valor) {
        setCaracteristicas((anteriores) =>
            anteriores.map((item) => {
                if (item.clave !== clave) {
                    return item;
                }
                const actualizado = {
                    ...item,
                    [campo]: valor
                };
                if (campo === "idCompetencia") {
                    actualizado.errorCompetencia = "";
                }
                if (campo === "ponderacionRequerida") {
                    actualizado.errorPonderacion = "";
                }
                return actualizado;
            })
        );
        setErrores((anteriores) => ({
            ...anteriores,
            general: ""
        }));
    }

    // ==========================================
    // MANEJO DE CAMPOS (LITERALES EN MAYÚSCULAS)
    // ==========================================

    function manejarCambioLiteral(setter, campo, valor) {
        setter(valor.toUpperCase());
        setErrores((anteriores) => ({
            ...anteriores,
            [campo]: "",
            general: ""
        }));
    }

    function manejarCambioSelect(setter, campo, valor) {
        setter(valor);
        setErrores((anteriores) => ({
            ...anteriores,
            [campo]: "",
            general: ""
        }));
    }

    // ==========================================
    // VALIDACIÓN FRONTEND DE TODOS LOS CAMPOS (PASO 2.A)
    // ==========================================

    function validarFormulario() {
        const nuevosErrores = {
            ...ERRORES_INICIALES
        };
        const omisiones = [];

        const codigoLimpio = codigo.trim();
        const nombreLimpio = nombre.trim();
        const descripcionLimpia = descripcion.trim();

        if (!codigoLimpio) {
            nuevosErrores.codigo = "El código es obligatorio.";
            omisiones.push("Código");
        } else if (codigoLimpio.length > 50) {
            nuevosErrores.codigo = "El código no puede superar los 50 caracteres.";
        }

        if (!nombreLimpio) {
            nuevosErrores.nombre = "El nombre del puesto es obligatorio.";
            omisiones.push("Nombre del Puesto");
        } else if (nombreLimpio.length > 100) {
            nuevosErrores.nombre =
                "El nombre del puesto no puede superar los 100 caracteres.";
        }

        if (!idEmpresa) {
            nuevosErrores.idEmpresa = "La empresa es obligatoria.";
            omisiones.push("Empresa");
        }

        if (!descripcionLimpia) {
            nuevosErrores.descripcion = "La descripción es obligatoria.";
            omisiones.push("Descripción");
        } else if (descripcionLimpia.length > 255) {
            nuevosErrores.descripcion =
                "La descripción no puede superar los 255 caracteres.";
        }

        const detallesCaracteristicas = [];
        const competenciasSeleccionadas = new Map();
        const filasValidadas = caracteristicas.map((item, indice) => {
            const numeroFila = indice + 1;
            let errorCompetencia = "";
            let errorPonderacion = "";

            if (!item.idCompetencia) {
                errorCompetencia = "Seleccione una competencia.";
                omisiones.push(`Competencia (fila ${numeroFila})`);
            } else {
                const cantidadPrevia = competenciasSeleccionadas.get(item.idCompetencia) || 0;
                competenciasSeleccionadas.set(item.idCompetencia, cantidadPrevia + 1);
            }

            const valorPonderacionTexto = String(item.ponderacionRequerida ?? "").trim();
            if (valorPonderacionTexto === "") {
                errorPonderacion = "Ingrese una ponderación entre 0 y 10.";
                omisiones.push(`Ponderación (fila ${numeroFila})`);
            } else {
                const numero = Number(valorPonderacionTexto);
                if (!Number.isInteger(numero) || numero < 0 || numero > 10) {
                    errorPonderacion = "La ponderación debe ser un entero entre 0 y 10.";
                    detallesCaracteristicas.push(
                        `La ponderación de la fila ${numeroFila} debe estar entre 0 y 10.`
                    );
                }
            }

            return {
                ...item,
                errorCompetencia,
                errorPonderacion
            };
        });

        let tieneDuplicadas = false;
        const filasConDuplicados = filasValidadas.map((item) => {
            if (
                item.idCompetencia &&
                (competenciasSeleccionadas.get(item.idCompetencia) || 0) > 1
            ) {
                tieneDuplicadas = true;
                return {
                    ...item,
                    errorCompetencia:
                        item.errorCompetencia ||
                        "Cada competencia puede existir una sola vez por puesto."
                };
            }
            return item;
        });

        if (caracteristicas.length === 0) {
            omisiones.push("Características del Puesto");
        }

        if (tieneDuplicadas) {
            detallesCaracteristicas.push(
                "Cada competencia puede existir una sola vez para cada puesto."
            );
        }

        const mensajesGeneral = [];
        if (omisiones.length > 0) {
            mensajesGeneral.push(
                `Debe completar los siguientes campos obligatorios: ${omisiones.join(", ")}.`
            );
        }
        mensajesGeneral.push(...detallesCaracteristicas);

        nuevosErrores.general = mensajesGeneral.join(" ");

        setCaracteristicas(filasConDuplicados);
        setErrores(nuevosErrores);

        const hayErrorCampo =
            Boolean(nuevosErrores.codigo) ||
            Boolean(nuevosErrores.nombre) ||
            Boolean(nuevosErrores.idEmpresa) ||
            Boolean(nuevosErrores.descripcion) ||
            Boolean(nuevosErrores.general) ||
            filasConDuplicados.some(
                (item) => Boolean(item.errorCompetencia) || Boolean(item.errorPonderacion)
            );

        return !hayErrorCampo;
    }

    // ==========================================
    // ENVÍO DEL FORMULARIO (CU009 - PASOS 2 A 5)
    // ==========================================

    async function manejarSubmit(evento) {
        evento.preventDefault();

        if (!validarFormulario()) {
            emitirAlertaAuditiva();
            return;
        }

        setGuardando(true);
        setErrores((anteriores) => ({
            ...anteriores,
            general: ""
        }));

        try {
            const respuesta = await fetchApi("/api/puestos", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    codigo: codigo.trim().toUpperCase(),
                    nombre: nombre.trim().toUpperCase(),
                    descripcion: descripcion.trim().toUpperCase(),
                    idEmpresa: Number(idEmpresa),
                    caracteristicas: caracteristicas.map((item) => ({
                        idCompetencia: Number(item.idCompetencia),
                        ponderacionRequerida: Number(item.ponderacionRequerida)
                    }))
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
                        : "No se pudo registrar el puesto.");
                setVentanaError(mensajeError);
                return;
            }

            const creado = await respuesta.json();
            setPuestoCreado(creado);
            await recargarPuestos();
        } catch {
            emitirAlertaAuditiva();
            setVentanaError(
                "No se pudo conectar con el servidor para registrar el puesto."
            );
        } finally {
            setGuardando(false);
        }
    }

    // ==========================================
    // ACCIONES POST-REGISTRO Y CANCELACIÓN
    // ==========================================

    function limpiarFormulario() {
        const nuevaClave = siguienteClaveRef.current;
        siguienteClaveRef.current += 1;

        setCodigo("");
        setNombre("");
        setIdEmpresa("");
        setDescripcion("");
        setCaracteristicas([crearCaracteristicaVacia(nuevaClave)]);
        setErrores(ERRORES_INICIALES);
    }

    function cargarOtroPuesto() {
        setPuestoCreado(null);
        limpiarFormulario();
        setTimeout(() => {
            codigoInputRef.current?.focus();
        }, 0);
    }

    function finalizarAlta() {
        setPuestoCreado(null);
        router.push("/consultor");
    }

    function cancelarAlta() {
        if (guardando) {
            return;
        }
        router.push("/consultor");
    }

    const sinDatosPrevios =
        !cargandoDatos &&
        !errorCarga &&
        (empresas.length === 0 || competencias.length === 0);

    const opcionesEmpresas = empresas.map((emp) => ({
        valor: String(emp.id),
        etiqueta: emp.nombre
    }));

    const competenciasEnUso = new Set(
        caracteristicas
            .map((item) => item.idCompetencia)
            .filter((valor) => Boolean(valor))
    );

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
                    <Link href="/puestos">Puestos</Link>
                    <Link href="/competencias">Competencias</Link>
                    <Link href="/factores">Factores</Link>
                    <span className={styles.consultor}>Consultor</span>
                </nav>
            </header>

            {/* CONTENIDO PRINCIPAL */}

            <main className={styles.contenido}>
                <h1>Dar de alta puesto</h1>
                <p className={styles.subtitulo}>
                    Complete todos los datos requeridos y asocie al menos una competencia
                    con su ponderación (0 a 10). Los campos literales se registran siempre
                    en mayúsculas.
                </p>

                {sinDatosPrevios && (
                    <div className={styles.avisoPrecondicion} role="alert">
                        <span>
                            {empresas.length === 0
                                ? "No existen empresas cargadas en el sistema."
                                : "No existen competencias activas registradas. Debe crear al menos una competencia antes de dar de alta un puesto."}
                        </span>
                        {competencias.length === 0 && (
                            <Link href="/competencias" className={styles.enlaceAlta}>
                                Ir a Dar de alta competencia
                            </Link>
                        )}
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
                            placeholder="EJ: ARQ01"
                            obligatorio
                            maxLength={50}
                            deshabilitado={guardando}
                            error={errores.codigo}
                            onChange={(e) =>
                                manejarCambioLiteral(
                                    setCodigo,
                                    "codigo",
                                    e.target.value
                                )
                            }
                        />

                        <CampoFormulario
                            id="nombre"
                            etiqueta="Nombre del Puesto"
                            valor={nombre}
                            placeholder="EJ: ARQUITECTO DE SOFTWARE"
                            obligatorio
                            maxLength={100}
                            deshabilitado={guardando}
                            error={errores.nombre}
                            onChange={(e) =>
                                manejarCambioLiteral(
                                    setNombre,
                                    "nombre",
                                    e.target.value
                                )
                            }
                        />

                        <div className={styles.campoCompleto}>
                            <CampoFormulario
                                id="idEmpresa"
                                etiqueta="Empresa"
                                tipo="select"
                                valor={idEmpresa}
                                placeholder="Seleccione una empresa"
                                obligatorio
                                deshabilitado={guardando || empresas.length === 0}
                                opciones={opcionesEmpresas}
                                error={errores.idEmpresa}
                                onChange={(e) =>
                                    manejarCambioSelect(
                                        setIdEmpresa,
                                        "idEmpresa",
                                        e.target.value
                                    )
                                }
                            />
                        </div>

                        <div className={styles.campoCompleto}>
                            <CampoFormulario
                                id="descripcion"
                                etiqueta="Descripción"
                                tipo="textarea"
                                valor={descripcion}
                                placeholder="INGRESE UNA DESCRIPCIÓN DEL PUESTO LABORAL"
                                obligatorio
                                maxLength={255}
                                filas={3}
                                deshabilitado={guardando}
                                error={errores.descripcion}
                                onChange={(e) =>
                                    manejarCambioLiteral(
                                        setDescripcion,
                                        "descripcion",
                                        e.target.value
                                    )
                                }
                            />
                        </div>
                    </div>

                    {/* CARACTERÍSTICAS DEL PUESTO (COMPETENCIAS Y PONDERACIÓN 0 A 10) */}

                    <section className={styles.seccionCaracteristicas}>
                        <div className={styles.encabezadoCaracteristicas}>
                            <div>
                                <div className={styles.tituloCaracteristicas}>
                                    Características del Puesto (*)
                                </div>
                                <p className={styles.ayudaCaracteristicas}>
                                    Cada competencia puede asociarse una sola vez por puesto.
                                    Las ponderaciones admitidas van de 0 a 10.
                                </p>
                            </div>

                            <button
                                type="button"
                                className={styles.botonSecundario}
                                onClick={agregarCaracteristica}
                                disabled={guardando || competencias.length === 0}
                            >
                                + Agregar competencia
                            </button>
                        </div>

                        {caracteristicas.length === 0 ? (
                            <p className={styles.mensaje}>
                                No hay competencias agregadas. Haga clic en &quot;+ Agregar
                                competencia&quot; para asociar al menos una.
                            </p>
                        ) : (
                            <div className={styles.listaCaracteristicas}>
                                {caracteristicas.map((item, indice) => {
                                    const opcionesCompetencia = competencias.map((comp) => {
                                        const valorComp = String(comp.id);
                                        const yaUsadaEnOtraFila =
                                            valorComp !== item.idCompetencia &&
                                            competenciasEnUso.has(valorComp);
                                        return {
                                            valor: valorComp,
                                            etiqueta: yaUsadaEnOtraFila
                                                ? `${comp.nombre} (Ya asignada)`
                                                : comp.nombre
                                        };
                                    });

                                    return (
                                        <div
                                            key={item.clave}
                                            className={styles.filaCaracteristica}
                                        >
                                            <CampoFormulario
                                                id={`competencia-${item.clave}`}
                                                etiqueta={`Competencia ${indice + 1}`}
                                                tipo="select"
                                                valor={item.idCompetencia}
                                                placeholder="Seleccione una competencia"
                                                obligatorio
                                                deshabilitado={
                                                    guardando || competencias.length === 0
                                                }
                                                opciones={opcionesCompetencia}
                                                error={item.errorCompetencia}
                                                onChange={(e) =>
                                                    actualizarCaracteristica(
                                                        item.clave,
                                                        "idCompetencia",
                                                        e.target.value
                                                    )
                                                }
                                            />

                                            <CampoFormulario
                                                id={`ponderacion-${item.clave}`}
                                                etiqueta="Ponderación (0 a 10)"
                                                tipo="number"
                                                valor={item.ponderacionRequerida}
                                                placeholder="Ej: 8"
                                                obligatorio
                                                min={0}
                                                max={10}
                                                step={1}
                                                deshabilitado={guardando}
                                                error={item.errorPonderacion}
                                                onChange={(e) =>
                                                    actualizarCaracteristica(
                                                        item.clave,
                                                        "ponderacionRequerida",
                                                        e.target.value
                                                    )
                                                }
                                            />

                                            <div className={styles.accionQuitar}>
                                                <button
                                                    type="button"
                                                    className={styles.botonQuitar}
                                                    onClick={() =>
                                                        quitarCaracteristica(item.clave)
                                                    }
                                                    disabled={guardando}
                                                >
                                                    Quitar
                                                </button>
                                            </div>
                                        </div>
                                    );
                                })}
                            </div>
                        )}
                    </section>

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
                            disabled={guardando || sinDatosPrevios}
                        >
                            {guardando ? "Guardando..." : "Aceptar"}
                        </button>
                    </div>
                </form>

                {/* LISTADO INFORMATIVO DE PUESTOS REGISTRADOS */}

                <section className={styles.resultados}>
                    <h2>Puestos registrados</h2>

                    {cargandoDatos ? (
                        <p className={styles.mensaje}>Cargando puestos...</p>
                    ) : errorCarga ? (
                        <p className={styles.mensaje} role="alert">
                            {errorCarga}
                        </p>
                    ) : puestos.length === 0 ? (
                        <p className={styles.mensaje}>
                            No hay puestos registrados.
                        </p>
                    ) : (
                        <table className={styles.tabla}>
                            <thead>
                                <tr>
                                    <th>Código</th>
                                    <th>Nombre</th>
                                    <th>Empresa</th>
                                    <th>Descripción</th>
                                    <th>Competencias y ponderación</th>
                                </tr>
                            </thead>
                            <tbody>
                                {puestos.map((item) => (
                                    <tr key={item.id}>
                                        <td>{item.codigo}</td>
                                        <td>{item.nombre}</td>
                                        <td>{item.empresa}</td>
                                        <td>{item.descripcion || "-"}</td>
                                        <td>
                                            {Array.isArray(item.competencias) &&
                                            item.competencias.length > 0 ? (
                                                <ul className={styles.listaChips}>
                                                    {item.competencias.map((comp) => (
                                                        <li
                                                            key={`${item.id}-${comp.id}`}
                                                            className={
                                                                styles.chipCompetencia
                                                            }
                                                        >
                                                            {comp.nombre}:{" "}
                                                            {comp.ponderacion}
                                                        </li>
                                                    ))}
                                                </ul>
                                            ) : (
                                                "-"
                                            )}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </section>
            </main>

            {/* MODAL DE ÉXITO (CU009 - PASOS 3 A 5.A) */}

            <VentanaModal
                abierta={puestoCreado !== null}
                tipo="exito"
                mensaje={
                    puestoCreado
                        ? `El puesto ${puestoCreado.nombre} se ha creado correctamente ¿Desea cargar otro?`
                        : ""
                }
                onCerrar={finalizarAlta}
                botones={[
                    {
                        texto: "SI",
                        onClick: cargarOtroPuesto,
                        principal: true
                    },
                    {
                        texto: "NO",
                        onClick: finalizarAlta
                    }
                ]}
            />

            {/* MODAL DE ERROR (CU009 - PASO 2.B / SERVIDOR) */}

            <VentanaModal
                abierta={ventanaError !== null}
                tipo="error"
                mensaje={ventanaError || ""}
                onCerrar={() => setVentanaError(null)}
            />
        </div>
    );
}
