# Gestión de Evaluaciones de Perfiles

Trabajo Práctico de Desarrollo de Software 2026 de la carrera Ingeniería en Sistemas de Información (UTN FRSF).

| Carpeta | Contenido |
|---|---|
| `api/` | Backend: Spring Boot 4 con API REST, Java 21, Spring Data JPA |
| `frontend/` | Frontend: Next.js 16 y React 19, con Tailwind |
| `api/src/main/resources/db/` | Scripts de la base de datos: `schema.sql` (tablas) y `seed.sql` (datos de prueba) |

## Requisitos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (para la base PostgreSQL)
- JDK 21 (Maven no hace falta instalarlo: se usa el wrapper `mvnw` del proyecto)
- Node.js 20.9 o superior

Los comandos de este README están pensados para la terminal integrada de VS Code (PowerShell) y se corren desde la raíz del repositorio, salvo que se indique otra carpeta.

## 1. Base de datos

### Crear el contenedor (solo la primera vez)

```powershell
docker run --name evaluaciones-db -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=evaluaciones -p 6432:5432 -v evaluaciones-data:/var/lib/postgresql/data -d postgres:17
```

La base queda en `localhost:6432`, con usuario `postgres`, contraseña `postgres` y base `evaluaciones`.

Las veces siguientes alcanza con abrir Docker Desktop y arrancar el contenedor:

```powershell
docker start evaluaciones-db
```

### Crear las tablas y cargar los datos de prueba (seed)

```powershell
docker cp api/src/main/resources/db/schema.sql evaluaciones-db:/tmp/schema.sql
docker cp api/src/main/resources/db/seed.sql evaluaciones-db:/tmp/seed.sql
docker exec evaluaciones-db psql -U postgres -d evaluaciones -v ON_ERROR_STOP=1 -f /tmp/schema.sql
docker exec evaluaciones-db psql -U postgres -d evaluaciones -v ON_ERROR_STOP=1 -f /tmp/seed.sql
```

- `schema.sql` borra y vuelve a crear todas las tablas, y crea la extensión `unaccent` que usan las búsquedas sin tildes.
- `seed.sql` vacía las tablas y carga los datos de prueba. Se puede correr las veces que haga falta para volver al estado inicial.

> Se copian los archivos al contenedor en lugar de usar `<` porque en PowerShell la redirección no funciona igual que en Bash y se pierden las tildes.

### Alternativa sin Docker (PostgreSQL instalado localmente)

Si ya tenés PostgreSQL instalado en Windows (por ejemplo en el puerto `5432`):

```powershell
$env:PGCLIENTENCODING="UTF8"
$env:PGPASSWORD="tu_contraseña_de_postgres"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h 127.0.0.1 -U postgres -p 5432 -c "CREATE DATABASE evaluaciones;"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h 127.0.0.1 -U postgres -d evaluaciones -p 5432 -v ON_ERROR_STOP=1 -f api/src/main/resources/db/schema.sql
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h 127.0.0.1 -U postgres -d evaluaciones -p 5432 -v ON_ERROR_STOP=1 -f api/src/main/resources/db/seed.sql
```

Luego, antes de levantar el backend, configurá la variable de entorno `DB_URL`:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/evaluaciones"
```

## 2. Backend

Desde la carpeta `api`:

```powershell
# Solo si usás PostgreSQL local en el puerto 5432 (sin Docker):
# $env:DB_URL="jdbc:postgresql://localhost:5432/evaluaciones"
$env:DB_USERNAME="postgres"; $env:DB_PASSWORD="postgres"
.\mvnw spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=America/Argentina/Buenos_Aires"
```

La API queda en `http://localhost:8080`.

- Las credenciales de la base se leen de `DB_USERNAME`, `DB_PASSWORD` y `DB_URL` (por defecto apuntan a `localhost:6432/evaluaciones`, usuario `postgres` y contraseña `postgres`).
- El parámetro `user.timezone` es necesario en Windows con la hora de Argentina: Java toma la zona `America/Buenos_Aires`, que PostgreSQL rechaza al conectarse, y el backend no arranca.

## 3. Frontend

Desde la carpeta `frontend`:

```powershell
npm install
npm run dev
```

`npm install` se corre solo la primera vez, o cuando cambian las dependencias. El frontend queda en `http://localhost:3000` y redirige todas las llamadas a `/api/...` hacia el backend en el puerto 8080, así que el backend tiene que estar corriendo.

| Página | Caso de uso |
|---|---|
| `http://localhost:3000` | Inicio / Selección de perfil |
| `http://localhost:3000/login/consultor` | CU001 Autenticar usuario (Consultor) |
| `http://localhost:3000/login/candidato` | CU001 Autenticar usuario (Candidato) |
| `http://localhost:3000/consultor` | Panel principal del consultor |
| `http://localhost:3000/candidatos/importar` | CU006 Importar candidatos |
| `http://localhost:3000/competencias` | CU013 Dar de alta competencia |
| `http://localhost:3000/factores` | CU017 Dar de alta factor |
| `http://localhost:3000/puestos` | CU009 Dar de alta puesto |
| `http://localhost:3000/evaluaciones` | CU025 Evaluar candidatos |
| `http://localhost:3000/cuestionario/{id}` | CU026 Completar cuestionario (se entra desde el login del candidato, botón "Completar cuestionario") |
| `http://localhost:3000/preguntas` | CU020 Gestionar preguntas / CU023 Dar de baja pregunta |
| `http://localhost:3000/opciones-respuesta` | CU024 Gestionar opciones de respuestas / CU029 Alta |

## 4. Tests

Desde la carpeta `api`:

```powershell
$env:DB_USERNAME="postgres"; $env:DB_PASSWORD="postgres"
.\mvnw test "-Duser.timezone=America/Argentina/Buenos_Aires"
```

Los tests unitarios de la capa de servicio usan JUnit y Mockito. El test de arranque de la aplicación (`ApiApplicationTests`) necesita la base levantada.

## 5. Endpoints por caso de uso

Salvo `/api/auth/**`, todos los endpoints piden el header `X-Auth-Token` con el token que devuelve el login; sin él responden 401. Los endpoints para responder un cuestionario (`/api/cuestionarios/{id}/iniciar`, `/bloques/**` y `/expirar`) son solo del candidato dueño de ese cuestionario (CU026); el resto son solo del consultor. Las sesiones se guardan en memoria, así que al reiniciar el backend hay que volver a iniciar sesión.

Para probar los ejemplos de esta sección desde PowerShell, primero iniciá sesión y guardá el header:

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"tipoAcceso":"CONSULTOR","usuario":"ADMIN","contrasena":"Admin2026"}'
$auth = @{ "X-Auth-Token" = $login.token }
```

Después, agregá `-Headers $auth` a cada `Invoke-RestMethod`, o `-H "X-Auth-Token: $($login.token)"` a cada `curl.exe`.

### CU001 Autenticar usuario

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Autentica un consultor (`tipoAcceso: "CONSULTOR"`) o candidato (`tipoAcceso: "CANDIDATO"`) y devuelve token y datos de sesión. |
| POST | `/api/auth/logout` | Invalida la sesión asociada al header `X-Auth-Token`. Devuelve 204. |
| GET | `/api/auth/sesion` | Verifica y devuelve los datos de la sesión activa para el header `X-Auth-Token`. |

### CU006 Importar candidatos

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/candidatos/importar` | Importa candidatos desde un archivo CSV (`multipart/form-data`, campo `archivo`) separado por `;` y devuelve creados, actualizados y eliminados. |

Archivo de ejemplo: `api/src/main/resources/db/candidatos.csv`. Con el seed recién cargado crea 2 candidatos (1017 y 1018), actualiza el email de 1001 y da de baja a 1008. Desde la raíz del repositorio:

```powershell
curl.exe -F "archivo=@api/src/main/resources/db/candidatos.csv" http://localhost:8080/api/candidatos/importar
```

### CU013 Dar de alta competencia

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/competencias/select` | Lista competencias activas ordenadas alfabéticamente por nombre |
| GET | `/api/competencias/detalle?codigo=&nombre=` | Lista competencias activas con código, nombre, descripción y tipo |
| POST | `/api/competencias` | Da de alta una competencia (normaliza literales a mayúsculas y valida unicidad). Body: `{"codigo":"COMP09","nombre":"ARQUITECTURA","descripcion":"PATRONES","tipo":"TECNICA"}`. Devuelve 201. |

Ejemplo en PowerShell (funciona en Windows PowerShell 5.1 y PowerShell 7):

```powershell
$body = @{ codigo = "COMP10"; nombre = "SEGURIDAD INFORMATICA"; descripcion = "BUENAS PRACTICAS OWASP"; tipo = "TECNICA" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/competencias" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

### CU017 Dar de alta factor

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/factores/select?idCompetencia=` | Lista factores activos ordenados alfabéticamente (opcionalmente filtrados por competencia) |
| GET | `/api/factores/detalle?idCompetencia=` | Lista factores activos con código, nombre, descripción, orden y competencia |
| POST | `/api/factores` | Da de alta un factor (normaliza literales a mayúsculas y valida unicidad de código, nombre y número de orden en la competencia). Body: `{"codigo":"COMP01-F03","nombre":"STREAMS","descripcion":"API STREAM","competenciaId":1,"nroOrden":3}`. Devuelve 201. |

Ejemplo en PowerShell:

```powershell
$body = @{ codigo = "COMP01-F03"; nombre = "STREAMS Y LAMBDAS"; descripcion = "API STREAM DE JAVA"; competenciaId = 1; nroOrden = 3 } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/factores" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

### CU009 Dar de alta puesto

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/puestos/empresas` | Lista empresas disponibles ordenadas alfabéticamente |
| GET | `/api/puestos/detalle` | Lista puestos registrados con empresa y competencias ponderadas |
| POST | `/api/puestos` | Da de alta un puesto con sus competencias requeridas (0 a 10), normalizando literales a mayúsculas y validando unicidad de código y nombre. Devuelve 201. |

Ejemplo en PowerShell:

```powershell
$body = @{
    codigo = "ARQ01"
    nombre = "ARQUITECTO DE SOFTWARE"
    descripcion = "DISEÑO DE SISTEMAS DISTRIBUIDOS"
    idEmpresa = 1
    caracteristicas = @(
        @{ idCompetencia = 1; ponderacionRequerida = 9 }
        @{ idCompetencia = 4; ponderacionRequerida = 7 }
    )
} | ConvertTo-Json -Depth 4
Invoke-RestMethod -Uri "http://localhost:8080/api/puestos" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

### CU020 Gestionar preguntas

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/preguntas?competencia=&factor=&nombre=` | Busca preguntas activas. Los tres filtros son opcionales y no distinguen tildes ni mayúsculas. |
| GET | `/api/competencias` | Competencias activas (para el filtro) |
| GET | `/api/factores` | Factores activos (para el filtro) |

### CU021 Dar de alta pregunta

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/opciones-respuesta` | Conjuntos de respuestas disponibles (para elegir las opciones de la pregunta) |
| POST | `/api/preguntas` | Da de alta una pregunta. Las opciones tienen que coincidir en texto y orden con las alternativas del conjunto elegido, y las ponderaciones tienen que sumar 10. Devuelve 201. |

Ejemplo con el conjunto 1 (Verdadero o falso) y el factor 3 (Lenguaje SQL) de la competencia 2:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/preguntas -ContentType "application/json; charset=utf-8" -Body '{"competenciaId":2,"factorId":3,"nombre":"SQL-VF-01","texto":"Un LEFT JOIN devuelve todas las filas de la tabla izquierda.","descripcion":"","tipo":"OPCION_SIMPLE","opcionRespuestaId":1,"opciones":[{"ordenVisualizacion":1,"texto":"Verdadero","ponderacion":10},{"ordenVisualizacion":2,"texto":"Falso","ponderacion":0}]}'
```

`tipo` acepta `OPCION_SIMPLE` u `OPCION_MULTIPLE`.

### CU022 Modificar pregunta

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/preguntas/{id}` | Datos actuales de la pregunta, para cargar el formulario |
| PUT | `/api/preguntas/{id}` | Modifica la pregunta. Body igual al del alta, sin `competenciaId` ni `factorId` (no se pueden cambiar). Mismas validaciones que el alta. Devuelve 200 con la pregunta modificada. |

### CU023 Dar de baja pregunta

| Método | Endpoint | Descripción |
|---|---|---|
| DELETE | `/api/preguntas/{id}` | Baja lógica de la pregunta y registro de auditoría. Devuelve 204. |

### CU024 Gestionar opciones de respuestas

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/opciones-respuesta?nombre=` | Busca conjuntos de respuestas con sus alternativas. El filtro es opcional. |
| GET | `/api/opciones-respuesta/{id}` | Detalle de un conjunto de respuestas |

### CU029 Dar de alta opción de respuesta

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/opciones-respuesta` | Da de alta un conjunto de respuestas con sus alternativas. Devuelve 201. |

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/opciones-respuesta -ContentType "application/json; charset=utf-8" -Body '{"nombre":"ACUERDO","descripcion":"Escala de acuerdo de tres alternativas","alternativas":[{"ordenVisualizacion":1,"descripcion":"De acuerdo"},{"ordenVisualizacion":2,"descripcion":"Neutral"},{"ordenVisualizacion":3,"descripcion":"En desacuerdo"}]}'
```

### CU025 Evaluar candidatos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/candidatos?apellido=&nombre=&nroCandidato=` | Busca candidatos no eliminados. Filtros opcionales. |
| POST | `/api/cuestionarios/validar-candidatos` | Indica qué candidatos tienen cuestionarios activos o en proceso. Body: `{"idsCandidatos": [9, 10, 13]}` |
| GET | `/api/puestos` | Puestos disponibles, ordenados por nombre |
| GET | `/api/puestos/{id}` o `/api/puestos/{codigo}` | Detalle de un puesto con sus competencias y ponderaciones |
| GET | `/api/evaluaciones/competencias-validas?idPuesto=` | Competencias del puesto que **no** se pueden evaluar. Lista vacía: todas son evaluables. |
| POST | `/api/evaluaciones` | Crea la evaluación y devuelve las claves de acceso. Body: `{"idPuesto": 1, "idsCandidatos": [13, 14]}`. Devuelve 201. |

Para probar los `POST` desde PowerShell hay que usar `curl.exe` (en PowerShell `curl` es otro comando):

```powershell
curl.exe -X POST localhost:8080/api/evaluaciones -H "Content-Type: application/json" -d '{\"idPuesto\":1,\"idsCandidatos\":[13,14]}'
```

### CU026 Completar cuestionario

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/cuestionarios/{id}/iniciar` | Inicia o retoma el cuestionario y registra el acceso (máximo 3). Devuelve `totalBloques`, `bloqueActual` (primer bloque sin responder), `duracionEnMinutos`, `estado` y `fechaInicio`. Si el tiempo o la vigencia vencieron, lo cierra y devuelve 409. |
| GET | `/api/cuestionarios/{id}/bloques/{numeroBloque}` | Preguntas del bloque con sus opciones en orden de visualización. Cada opción indica si ya fue elegida (`estaRespondida`). |
| POST | `/api/cuestionarios/{id}/bloques/{numeroBloque}/responder` | Guarda las respuestas del bloque. Body: `{ idItemPregunta: [idsItemOpcion] }`, por ejemplo `{"17":[57],"18":[61]}`. Al responder el último bloque el cuestionario pasa a COMPLETADO y el puntaje se calcula en segundo plano. Devuelve 200 sin body. |
| POST | `/api/cuestionarios/{id}/expirar` | Cierra el cuestionario como INCOMPLETO cuando se agota el tiempo (lo llama el temporizador del front). |

Para probarlo de punta a punta:

1. Crear una evaluación para un candidato libre desde `http://localhost:3000/evaluaciones` (CU025) y anotar su clave. Los cuestionarios del seed no tienen preguntas sorteadas, así que hay que usar uno creado por el CU025.
2. Ingresar en `http://localhost:3000/login/candidato` con el documento del candidato y esa clave.
3. Tocar "Completar cuestionario" y después "Comenzar".

La duración se configura en `evaluacion.duracion-en-minutos` (`application.properties`); para probar el cierre por tiempo se puede bajar a 1 y reiniciar el backend.

Ejemplo de respuesta de un bloque desde PowerShell (los ids salen del GET del bloque):

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/cuestionarios/{id}/bloques/1/responder -ContentType "application/json" -Body '{"17":[57],"18":[61]}'
```

### CU028 Emitir orden de mérito

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/empresas` | Empresas (para el filtro) |
| GET | `/api/orden-merito/puestos?idEmpresa=&nombrePuesto=&codigo=` | Busca puestos para emitir el orden de mérito. Filtros opcionales. |
| GET | `/api/orden-merito/puestos/{idPuesto}/evaluaciones` | Evaluaciones del puesto, para elegir una |
| GET | `/api/orden-merito/puestos/{idPuesto}?idEvaluacion=` | Orden de mérito del puesto: candidatos aprobados y no aprobados, ordenados por puntaje. "Emitido por" es el consultor logueado. Sin `idEvaluacion` toma todos los cuestionarios del puesto. Si no hay cuestionarios completados devuelve 409. |

Con el seed, los puestos DEV01 y ANA01 tienen evaluaciones cerradas con puntaje:

```powershell
Invoke-RestMethod http://localhost:8080/api/orden-merito/puestos/1 -Headers $auth
```

## 6. Datos de prueba

El `seed.sql` carga datos para probar los caminos principales y los de error de cada caso de uso.

**Competencias**

- Evaluables: Programación Java, Bases de datos, Trabajo en equipo y Comunicación.
- No evaluables: Liderazgo (sus factores tienen una sola pregunta activa), Redes (su factor no tiene preguntas) y Testing (su único factor está dado de baja).
- Dada de baja: COBOL.

**Puestos**

| Código | Puesto | Se puede evaluar |
|---|---|---|
| DEV01 | Desarrollador Java | Sí |
| ANA01 | Analista funcional | Sí |
| DBA01 | Administrador de bases de datos | Sí |
| LID01 | Líder de proyecto | No (Liderazgo) |
| QA01 | Tester QA | No (Testing) |
| SOP01 | Soporte técnico | No (Redes) |

**Candidatos**

- Con cuestionario vigente, que no se pueden volver a evaluar: Silva y Díaz (activo) y Acosta (en proceso).
- Eliminado, que no aparece en las búsquedas: Herrera.
- Libres para evaluar: Benítez, Castro, Sosa, Romero y los que ya completaron su cuestionario.
- Dos candidatos con apellido Gómez, para probar la búsqueda sin tildes (`gomez`).

**Consultores (CU001 - LDAP simulado)**

| Usuario | Contraseña |
|---|---|
| `ADMIN` | `Admin2026` |
| `GARCIA` | `Garcia2026` |
| `RUIZ` | `Ruiz2026` |

**Cuestionarios para ingresar como candidato**

| Candidato | Documento | Clave | Estado |
|---|---|---|---|
| Silva, Ana | PP 7812345 | `Hx7kPq2m` | Activo |
| Díaz, Federico | LE 12345678 | `Tz4wRb9n` | Activo |
| Acosta, Bruno | DNI 42999000 | `Mv3sJd8e` | En proceso |

Sirven para probar el login (CU001). Para completar un cuestionario (CU026) hay que crear uno nuevo con el CU025: ver la sección del CU026.

**Orden de mérito**

Hay una evaluación cerrada de DEV01 y otra de ANA01, con cuestionarios completados con puntaje, uno incompleto y uno sin contestar.

## 7. Patrones de diseño

Las rutas son relativas a `api/src/main/java/ar/edu/utn/frsf4/api/`.

| Patrón | Tipo | Dónde | Para qué |
|---|---|---|---|
| Strategy | Comportamiento | `service/auth/EstrategiaAutenticacion` y sus implementaciones `EstrategiaAutenticacionConsultor` y `EstrategiaAutenticacionCandidato`; `AutenticacionService` elige la estrategia según el tipo de acceso | CU001: autenticar consultor y candidato con reglas distintas detrás del mismo endpoint |
| Adapter | Estructural | `service/auth/LdapOrganizacionAdapter` implementa `ProveedorIdentidadLdap` | CU001: simula el directorio LDAP de la organización sobre la tabla `usuario_consultor` |
| Template Method | Comportamiento | `service/importacion/ImportadorArchivoTemplate` (flujo fijo: validar archivo, parsear, validar registros, procesar) y `service/ImportacionCandidatoService` (pasos concretos) | CU006: importar candidatos desde CSV |
| Observer | Comportamiento | `event/CuestionarioCompletadoEvent`, publicado por `CuestionarioService` y escuchado por `PuntajeAsyncService` (`@TransactionalEventListener` + `@Async`) | CU026: calcular el puntaje en segundo plano cuando se completa el cuestionario |
| Builder | Creacional | `model/builder/PuestoBuilder`, usado por `PuestoService` | CU009: construir el puesto con sus competencias y ponderaciones |

Además, el acceso a datos usa el patrón DAO: los repositorios de `repository/` (Spring Data JPA).

## 8. Diagramas UML (PlantUML)

Los diagramas de Diseño de Sistemas se encuentran en la carpeta `diagramas/`:

- `diagramas/diagrama_clases.puml` — Diagrama de clases por capas (Presentación, Servicios, DAOs, DTOs y Dominio)
- `diagramas/diagrama_despliegue.puml` — Diagrama de despliegue (Next.js, Spring Boot, PostgreSQL y LDAP)
- `diagramas/secuencia/CU020_gestionar_preguntas.puml` — Diagrama de secuencia CU 020
- `diagramas/secuencia/CU021_dar_de_alta_pregunta.puml` — Diagrama de secuencia CU 021
- `diagramas/secuencia/CU025_evaluar_candidatos.puml` — Diagrama de secuencia CU 025
- `diagramas/secuencia/CU026_completar_cuestionario.puml` — Diagrama de secuencia CU 026
- `diagramas/secuencia/CU028_emitir_orden_de_merito.puml` — Diagrama de secuencia CU 028
