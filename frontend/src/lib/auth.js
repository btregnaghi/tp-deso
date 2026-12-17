"use client";

const CLAVE_SESION = "capital_humano_sesion";

export function guardarSesion(sesion) {
    if (typeof window === "undefined") {
        return;
    }
    window.sessionStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
}

export function obtenerSesion() {
    if (typeof window === "undefined") {
        return null;
    }
    const bruto = window.sessionStorage.getItem(CLAVE_SESION);
    if (!bruto) {
        return null;
    }
    try {
        return JSON.parse(bruto);
    } catch {
        window.sessionStorage.removeItem(CLAVE_SESION);
        return null;
    }
}

export function limpiarSesion() {
    if (typeof window === "undefined") {
        return;
    }
    window.sessionStorage.removeItem(CLAVE_SESION);
} 

export function obtenerHeadersAuth() {
    const sesion = obtenerSesion();
    if (!sesion || !sesion.token) {
        return {};
    }
    return {
        "X-Auth-Token": sesion.token
    };
}

// fetch con el token de la sesión; ante un 401 (sesión vencida) vuelve al inicio.
export async function fetchApi(url, opciones = {}) {
    const respuesta = await fetch(url, {
        ...opciones,
        headers: { ...opciones.headers, ...obtenerHeadersAuth() }
    });
    if (respuesta.status === 401) {
        limpiarSesion();
        window.location.href = "/";
    }
    return respuesta;
}

export async function cerrarSesionBackend() {
    const sesion = obtenerSesion();
    try {
        if (sesion && sesion.token) {
            await fetch("/api/auth/logout", {
                method: "POST",
                headers: {
                    "X-Auth-Token": sesion.token
                }
            });
        }
    } catch {
        // Ignorar fallos de red al cerrar sesión para limpiar igual el estado local.
    } finally {
        limpiarSesion();
    }
}
