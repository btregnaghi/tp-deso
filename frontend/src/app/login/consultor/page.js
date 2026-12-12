
"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";

import Encabezado from "../../../components/Encabezado";
import CampoFormulario from "../../../components/CampoFormulario";
import VentanaModal from "../../../components/VentanaModal";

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

    const [modalAbierta, setModalAbierta] =
        useState(false);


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
    // SOLICITUD DE AUTENTICACIÓN
    // ==========================================

    function manejarIngreso(evento) {

        evento.preventDefault();

        if (!validarFormulario()) {

            return;

        }

        // CU001: pendiente de integración con el backend.

        setModalAbierta(true);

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
                        >
                            Cancelar
                        </button>

                        <button type="submit">
                            Aceptar
                        </button>

                    </div>

                    <p className={styles.camposObligatorios}>

                        (*) Campos obligatorios.

                    </p>

                </form>

                {/* ACCESO PROVISIONAL DE DESARROLLO */}

                {process.env.NODE_ENV === "development" && (

                    <section className={styles.accesoPrueba}>

                        <h2>Modo de desarrollo</h2>

                        <p>
                            Autenticación pendiente de implementación.
                        </p>

                        <button
                            type="button"
                            onClick={() => router.push("/consultor")}
                        >

                            Acceder al menú de prueba

                        </button>

                    </section>

                )}

            </main>

            {/* PIE DE PÁGINA */}

            <footer className={styles.piePagina}>

                Capit@l Humano — Gestión de evaluaciones de perfiles

            </footer>

            {/* MENSAJE DE AUTENTICACIÓN PENDIENTE */}

            <VentanaModal
                abierta={modalAbierta}
                tipo="advertencia"
                titulo="Autenticación pendiente"
                mensaje="El caso de uso CU001 - Autenticar usuario aún no ha sido implementado."
                onCerrar={() => setModalAbierta(false)}
            />

        </div>

    );
}
