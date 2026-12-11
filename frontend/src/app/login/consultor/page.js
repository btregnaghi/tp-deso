"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import CampoFormulario from "../../../components/CampoFormulario";
import VentanaModal from "../../../components/VentanaModal";
import { guardarSesion } from "../../../lib/auth";

import styles from "../login.module.css";

export default function LoginConsultor() {

    const router = useRouter();

    // ==========================================
    // ESTADO DEL FORMULARIO
    // ==========================================

    const [usuario, setUsuario] = useState("");
    const [contrasena, setContrasena] = useState("");

    const [mostrarContrasena, setMostrarContrasena] =
        useState(false);

    const [errores, setErrores] = useState({});
    const [autenticando, setAutenticando] = useState(false);
    const [modalError, setModalError] = useState("");


    // ==========================================
    // MANEJO DE LOS CAMPOS
    // ==========================================

    function manejarUsuario(evento) {

        setUsuario(evento.target.value.toUpperCase());

        setErrores((anteriores) => ({
            ...anteriores,
            usuario: ""
        }));

    }

    function manejarContrasena(evento) {

        setContrasena(evento.target.value);

        setErrores((anteriores) => ({
            ...anteriores,
            contrasena: ""
        }));

    }


    // ==========================================
    // VALIDACIÓN DEL FORMULARIO
    // ==========================================

    function validarFormulario() {

        const nuevosErrores = {};

        if (!usuario.trim()) {

            nuevosErrores.usuario =
                "Debe ingresar el usuario.";

        }

        if (!contrasena.trim()) {

            nuevosErrores.contrasena =
                "Debe ingresar la contraseña.";

        }

        setErrores(nuevosErrores);

        return Object.keys(nuevosErrores).length === 0;

    }


    // ==========================================
    // SOLICITUD DE AUTENTICACIÓN (CU001)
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
                    tipoAcceso: "CONSULTOR",
                    usuario: usuario.trim().toUpperCase(),
                    contrasena
                })
            });

            if (!respuesta.ok) {

                const error = await respuesta
                    .json()
                    .catch(() => ({}));

                throw new Error(
                    error.mensaje ||
                    "El usuario o la contraseña no son válidos"
                );

            }

            const sesion = await respuesta.json();
            guardarSesion(sesion);
            router.push("/consultor");

        } catch (error) {

            setModalError(
                error.message ||
                "El usuario o la contraseña no son válidos"
            );

        } finally {

            setAutenticando(false);

        }

    }

    function cerrarModalYBlanquear() {
        setModalError("");
        setUsuario("");
        setContrasena("");
        setErrores({});
    }

    function completarUsuarioPrueba() {
        setUsuario("ADMIN");
        setContrasena("Admin2026");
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

                            <rect
                                x="3"
                                y="7"
                                width="18"
                                height="14"
                                rx="2"
                            />

                            <path d="M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />

                            <path d="M3 13h18" />

                            <path d="M10 13v2h4v-2" />

                        </svg>

                    </div>

                    <h1>Acceso del consultor</h1>

                    <p>
                        Ingrese sus credenciales para acceder al sistema.
                    </p>

                </section>

                {/* FORMULARIO DE AUTENTICACIÓN */}

                <form
                    className={styles.formulario}
                    onSubmit={manejarIngreso}
                    noValidate
                >

                    <CampoFormulario
                        id="usuario"
                        etiqueta="Usuario"
                        valor={usuario}
                        onChange={manejarUsuario}
                        placeholder="Ingrese su usuario"
                        obligatorio={true}
                        maxLength={15}
                        error={errores.usuario}
                    />

                    <CampoFormulario
                        id="contrasena"
                        etiqueta="Contraseña"
                        tipo={
                            mostrarContrasena
                                ? "text"
                                : "password"
                        }
                        valor={contrasena}
                        onChange={manejarContrasena}
                        placeholder="Ingrese su contraseña"
                        obligatorio={true}
                        maxLength={20}
                        error={errores.contrasena}
                    />

                    {/* VISIBILIDAD DE LA CONTRASEÑA */}

                    <label className={styles.mostrarContrasena}>

                        <input
                            type="checkbox"
                            checked={mostrarContrasena}
                            onChange={(evento) =>
                                setMostrarContrasena(
                                    evento.target.checked
                                )
                            }
                        />

                        Mostrar contraseña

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
                            {autenticando ? "Ingresando..." : "Aceptar"}
                        </button>

                    </div>

                    <p className={styles.camposObligatorios}>

                        (*) Campos obligatorios.

                    </p>

                </form>

                {/* AYUDA EN DESARROLLO */}

                {process.env.NODE_ENV === "development" && (

                    <section className={styles.accesoPrueba}>

                        <h2>Modo de desarrollo</h2>

                        <p>
                            Credenciales de prueba (LDAP): usuario{" "}
                            <strong>ADMIN</strong> / contraseña{" "}
                            <strong>Admin2026</strong>.
                        </p>

                        <button
                            type="button"
                            onClick={completarUsuarioPrueba}
                        >

                            Completar credenciales de prueba

                        </button>

                    </section>

                )}

            </main>

            {/* PIE DE PÁGINA */}

            <footer className={styles.piePagina}>

                Capit@l Humano — Gestión de evaluaciones de perfiles

            </footer>

            {/* ERROR DE AUTENTICACIÓN (CU001 5.A) */}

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
