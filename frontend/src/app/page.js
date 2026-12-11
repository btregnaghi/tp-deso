import Link from "next/link";
import styles from "./page.module.css";

export default function Home() {
  return (
    <div className={styles.pagina}>
      <header className={styles.encabezado}>
        <div className={styles.logo}>
          Capit@l Humano
          <span>Gestión de evaluaciones</span>
        </div>

        <nav className={styles.navegacion}>
          <Link href="/">Inicio</Link>
          <Link href="/competencias">Competencias</Link>
          <Link href="/preguntas">Preguntas</Link>
          <Link href="/evaluaciones">Evaluaciones</Link>
          <span className={styles.consultor}>Consultor</span>
        </nav>
      </header>

      <main className={styles.contenido}>
        <section className={styles.bienvenida}>
          <h1>Sistema de Evaluación de Perfiles</h1>
          <p>
            Plataforma de gestión de competencias, factores, preguntas y
            evaluaciones de candidatos para puestos vacantes.
          </p>
        </section>

        <section className={styles.tarjetas}>
          <Link href="/competencias" className={styles.tarjeta}>
            <span className={styles.codigoCu}>CU 013</span>
            <h2>Dar de alta competencia</h2>
            <p>
              Registre nuevas competencias técnicas y actitudinales en el
              sistema.
            </p>
          </Link>

          <Link href="/preguntas" className={styles.tarjeta}>
            <span className={styles.codigoCu}>CU 020 / CU 023</span>
            <h2>Gestionar preguntas</h2>
            <p>
              Busque preguntas por competencia, factor o nombre y realice bajas
              lógicas con auditoría.
            </p>
          </Link>

          <Link href="/evaluaciones" className={styles.tarjeta}>
            <span className={styles.codigoCu}>CU 025</span>
            <h2>Evaluar candidatos</h2>
            <p>
              Seleccione candidatos, valide cuestionarios vigentes y asigne la
              función laboral.
            </p>
          </Link>
        </section>
      </main>
    </div>
  );
}
