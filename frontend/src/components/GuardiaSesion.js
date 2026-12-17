"use client";

import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";

import { obtenerSesion } from "../lib/auth";

// Inicio y login son públicos, /cuestionario del candidato y el resto del consultor.
function tipoRequerido(ruta) {
    if (ruta === "/" || ruta.startsWith("/login")) {
        return null;
    }
    return ruta.startsWith("/cuestionario") ? "CANDIDATO" : "CONSULTOR";
}

// CU001: sin la sesión que pide la ruta, redirige al login correspondiente.
export default function GuardiaSesion({ children }) {

    const ruta = usePathname();
    const router = useRouter();
    const [rutaPermitida, setRutaPermitida] = useState(null);

    useEffect(() => {
        const tipo = tipoRequerido(ruta);
        const sesion = obtenerSesion();

        if (!tipo || (sesion && sesion.tipoAcceso === tipo)) {
            setRutaPermitida(ruta);
            return;
        }
        router.replace(tipo === "CANDIDATO" ? "/login/candidato" : "/login/consultor");
    }, [ruta, router]);

    // Comparar con la ruta actual evita mostrar la página nueva antes de validarla.
    return rutaPermitida === ruta ? children : null;
}
