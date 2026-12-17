
import { Geist, Geist_Mono } from "next/font/google";

import GuardiaSesion from "../components/GuardiaSesion";

import "./globals.css";


const geistSans = Geist({
    variable: "--font-geist-sans",
    subsets: ["latin"],
});


const geistMono = Geist_Mono({
    variable: "--font-geist-mono",
    subsets: ["latin"],
});


// ==========================================
// METADATOS DE LA APLICACIÓN
// ==========================================

export const metadata = {
    title: "Capit@l Humano",
    description: "Sistema de gestión de evaluaciones de perfiles",
};


// ==========================================
// ESTRUCTURA GENERAL DE LA APLICACIÓN
// ==========================================

export default function RootLayout({ children }) {

    return (

        <html lang="es">

            <body
                className={`${geistSans.variable} ${geistMono.variable}`}
            >

                <GuardiaSesion>{children}</GuardiaSesion>

            </body>

        </html>

    );
}
