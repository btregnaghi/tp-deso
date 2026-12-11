"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import CampoFormulario from "../../../components/CampoFormulario";
import VentanaModal from "../../../components/VentanaModal";
import { guardarSesion } from "../../../lib/auth";

import styles from "../login.module.css";


// ==========================================
// TIPOS DE DOCUMENTO
// ==========================================

const tiposDocumento = [

    { valor: "DNI", etiqueta: "DNI" },
    { valor: "LE", etiqueta: "Libreta de Enrolamiento" },
    { valor: "LC", etiqueta: "Libreta Cívica" },
    { valor: "PP", etiqueta: "Pasaporte" }

];


export default function LoginCandidato() {

    const router = useRouter();


    // ==========================================
    // ESTADO DEL FORMULARIO
    // ==========================================

    const [tipoDocumento, setTipoDocumento] =
        useState("");

    const [numeroDocumento, setNumeroDocumento] =
        useState("");

    const [clave, setClave] = useState("");

    const [mostrarClave, setMostrarClave] =
        useState(false);

    const [errores, setErrores] = useState({});
    const [autenticando, setAutenticando] = useState(false);
    const [modalError, setModalError] = useState("");


    // ==========================================
    // MANEJO DE LOS CAMPOS
    // ==========================================

    function manejarTipoDocumento(evento) {

        setTipoDocumento(evento.target.value);

        setErrores((anteriores) => ({
            ...anteriores,
            tipoDocumento: ""
        }));

    }

    function manejarNumeroDocumento(evento) {

        setNumeroDocumento(
            evento.target.value.toUpperCase()
        );

        setErrores((anteriores) => ({
            ...anteriores,
            numeroDocumento: ""
        }));

    }

    function manejarClave(evento) {

        setClave(evento.target.value);

        setErrores((anteriores) => ({
            ...anteriores,
            clave: ""
        }));

    }


    // ==========================================
    // VALIDACIÓN DEL FORMULARIO
    // ==========================================

    function validarFormulario() {

        const nuevosErrores = {};

        if (!tipoDocumento) {

            nuevosErrores.tipoDocumento =
                "Debe seleccionar el tipo de documento.";

        }

        if (!numeroDocumento.trim()) {

            nuevosErrores.numeroDocumento =
                "Debe ingresar el número de documento.";

        }

        if (!clave.trim()) {

            nuevosErrores.clave =
                "Debe ingresar la clave de acceso.";

        }

        setErrores(nuevosErrores);

        return Object.keys(nuevosErrores).length === 0;

    }


    // ==========================================
    // SOLICITUD DE AUTENTICACIÓN (CU001 3.A)
    // ==========================================

    async function manejarIngreso(evento) {

        evento.preventDefault();

        if (autenticando || !validarFormulario()) {

            return;

        }

        setAutenticando(true);

        try {

            const respuesta = await fetch("/api/auth/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    tipoAcceso: "CANDIDATO",
                    tipoDocumento,
                    numeroDocumento: numeroDocumento.trim(),
                    clave
                })
            });

            if (!respuesta.ok) {

                const error = await respuesta
                    .json()
                    .catch(() => ({}));

                throw new Error(
                    error.mensaje ||
                    "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato"
                );

            }

            const sesion = await respuesta.json();
            guardarSesion(sesion);
            router.push("/cuestionario");

        } catch (error) {

            setModalError(
                error.message ||
                "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato"
            );

        } finally {

            setAutenticando(false);

        }

    }

    function cerrarModalYBlanquear() {
        setModalError("");
        setTipoDocumento("");
        setNumeroDocumento("");
        setClave("");
        setErrores({});
    }


    // ==========================================
    // INTERFAZ DEL LOGIN
    // ==========================================

    return (

        <div className={styles.pagina}>

            <Encabezado />

            <main className={styles.contenido}>

                {/* PRESENTACIÓN */}

                <section className={styles.presentacion}>

                    <div className={styles.icono}>

                        <svg
                            width="42"
                            height="42"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="1.5"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            aria-hidden="true"
                        >

                            <circle
                                cx="12"
                                cy="8"
                                r="4"
                            />

                            <path d="M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2" />

                        </svg>

                    </div>

                    <h1>Acceso del candidato</h1>

                    <p>
                        Ingrese sus datos para acceder
                        a la evaluación asignada.
                    </p>

                </section>


                {/* FORMULARIO DE AUTENTICACIÓN */}

                <form
                    className={styles.formulario}
                    onSubmit={manejarIngreso}
                    noValidate
                >

                    <CampoFormulario
                        id="tipoDocumento"
                        etiqueta="Tipo de documento"
                        tipo="select"
                        valor={tipoDocumento}
                        onChange={manejarTipoDocumento}
                        placeholder="Seleccione una opción"
                        opciones={tiposDocumento}
                        obligatorio={true}
                        error={errores.tipoDocumento}
                    />

                    <CampoFormulario
                        id="numeroDocumento"
                        etiqueta="Número de documento"
                        valor={numeroDocumento}
                        onChange={manejarNumeroDocumento}
                        placeholder="Ingrese su número de documento"
                        obligatorio={true}
                        error={errores.numeroDocumento}
                    />

                    <CampoFormulario
                        id="clave"
                        etiqueta="Clave"
                        tipo={
                            mostrarClave
                                ? "text"
                                : "password"
                        }
                        valor={clave}
                        onChange={manejarClave}
                        placeholder="Ingrese su clave de acceso"
                        obligatorio={true}
                        error={errores.clave}
                    />


                    {/* VISIBILIDAD DE LA CLAVE */}

                    <label className={styles.mostrarContrasena}>

                        <input
                            type="checkbox"
                            checked={mostrarClave}
                            onChange={(evento) =>
                                setMostrarClave(
                                    evento.target.checked
                                )
                            }
                        />

                        Mostrar clave

                    </label>


                    {/* BOTONES DEL FORMULARIO */}

                    <div className={styles.botones}>

                        <button
                            type="button"
                            onClick={() => router.push("/")}
                            disabled={autenticando}
                        >
                            Cancelar
                        </button>

                        <button
                            type="submit"
                            disabled={autenticando}
                        >
                            {autenticando ? "Verificando..." : "Aceptar"}
                        </button>

                    </div>

                    <p className={styles.camposObligatorios}>

                        (*) Campos obligatorios.

                    </p>

                </form>

            </main>


            {/* PIE DE PÁGINA */}

            <footer className={styles.piePagina}>

                Capit@l Humano — Gestión de evaluaciones de perfiles

            </footer>


            {/* ERROR DE AUTENTICACIÓN (CU001 3.A.2) */}

            <VentanaModal
                abierta={modalError !== ""}
                tipo="error"
                titulo="Error de autenticación"
                mensaje={modalError}
                onCerrar={cerrarModalYBlanquear}
            />

        </div>

    );
}
