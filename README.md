# Presupuestos App

Aplicación personal de finanzas para llevar presupuestos por categoría, registrar
ingresos/gastos y armar metas de ahorro con aportes y retiros controlados. Nace de una
necesidad real (organizar gastos propios) y se construyó como ejercicio de arquitectura
de microservicios: tres servicios Spring Boot independientes, cada uno con su propia
base de datos, coordinados mediante JWT y llamadas HTTP directas — sin broker de
mensajes ni orquestador central.

## Arquitectura

```mermaid
graph TD
    FE["Frontend<br/>React + Vite"]

    subgraph Backend
        US["usuarios-service<br/>registro / login, emite el JWT"]
        PS["presupuestos-service<br/>Presupuestos + Metas de ahorro"]
        TS["transacciones-service<br/>Ingresos / Gastos"]
    end

    DB[("PostgreSQL<br/>una base por servicio")]

    FE -->|"POST /api/auth/login"| US
    FE -->|"JWT"| PS
    FE -->|"JWT"| TS
    PS -->|"JWT reenviado<br/>(lectura y escritura)"| TS

    US --> DB
    PS --> DB
    TS --> DB
```

`usuarios-service` es el único que emite JWT; `presupuestos-service` y
`transacciones-service` lo **validan localmente** (misma clave compartida, sin llamar de
vuelta a `usuarios-service` en cada request). La única comunicación servicio-a-servicio
es `presupuestos-service → transacciones-service`, reenviando tal cual el JWT del
usuario: se usa para calcular cuánto se gastó en una categoría (resumen de presupuesto),
cuánto se acumuló en una meta de ahorro, y para registrar el gasto que genera un retiro.

## Stack

- **Frontend:** React 19 + TypeScript + Vite + Tailwind CSS v4
- **Backend:** Java 17 + Spring Boot 3.3 (Spring Web, Spring Data JPA, Spring Security)
- **Autenticación:** JWT (jjwt), HS384, validado localmente en cada servicio
- **Base de datos:** PostgreSQL 16, una base lógica por servicio, migraciones con Flyway
- **Infraestructura:** Docker multi-stage builds + Docker Compose

## Funcionalidades principales

- Registro/login con JWT.
- Presupuestos por categoría con tres periodicidades: **mensual**, **quincenal** o
  **personalizado** (rango de fechas libre), con detección de solapamiento entre
  presupuestos de la misma categoría.
- Registro de transacciones (ingresos/gastos) y cálculo de gasto acumulado por
  presupuesto, con indicador visual de excedido.
- Metas de ahorro con nombre inmutable, barra de progreso (puede superar el 100%),
  aportes (ingresos comunes) y **retiros controlados** que validan que no se retire más
  de lo acumulado.
- Separación estricta entre transacciones comunes y las ligadas a una meta: no se puede
  editar/eliminar un aporte o retiro desde la pantalla general de transacciones.

## Cómo correrlo localmente

Requisitos: Docker, Node 20+, y (si vas a tocar el backend fuera de Docker) Java 17 y
Maven.

```bash
git clone https://github.com/ivanAg92/presupuestos-app.git
cd presupuestos-app

# 1. Variables de entorno del backend (Postgres, puertos, JWT_SECRET, CORS)
cp .env.example .env
# completar .env: DB_NAME, DB_USER, DB_PASSWORD, DB_PORT, PRESUPUESTOS_DB_NAME,
# TRANSACCIONES_DB_NAME, SERVER_PORT, PRESUPUESTOS_SERVER_PORT,
# TRANSACCIONES_SERVER_PORT, JWT_SECRET (largo y aleatorio), JWT_EXPIRATION_MS,
# CORS_ALLOWED_ORIGIN (ej. http://localhost:5173)

# 2. Levantar Postgres + los 3 microservicios
docker compose up -d --build

# 3. Variables de entorno del frontend (una URL por servicio)
cp frontend/.env.example frontend/.env
# completar con las URLs que elegiste en el paso 1, ej.:
#   VITE_USUARIOS_URL=http://localhost:8080
#   VITE_PRESUPUESTOS_URL=http://localhost:8081
#   VITE_TRANSACCIONES_URL=http://localhost:8082

# 4. Frontend
cd frontend
npm install
npm run dev
```

## Decisiones técnicas destacadas

- **JWT validado localmente en cada servicio.** `usuarios-service` es el único emisor;
  `presupuestos-service` y `transacciones-service` verifican la firma con el mismo
  secreto compartido, sin una llamada de validación por request — evita un punto único
  de fallo síncrono para algo que pasa en cada petición autenticada.
- **Degradación explícita en vez de fallo silencioso.** Cuando `presupuestos-service`
  necesita datos de `transacciones-service` para un resumen (gasto acumulado, saldo de
  una meta) y esa llamada falla, la respuesta sigue siendo 200 — pero con un campo
  `calculoDisponible: false` explícito y los montos en `null`, nunca en `0` silencioso.
  Para una escritura (un retiro), el criterio es el opuesto a propósito: si no se puede
  verificar el saldo, se rechaza (503) en vez de proceder a ciegas.
- **Flyway adoptado sobre una base ya poblada.** El esquema inicial se creó con Hibernate
  `ddl-auto=update`; migrar a Flyway sin perder los datos existentes se resolvió con
  `baseline-on-migrate` + una migración `V1` que describe ese esquema previo (marcada
  como ya aplicada en la base real, pero ejecutada de cero en una base nueva).
- **Pruebas del cliente HTTP interno con `MockRestServiceServer`.** La llamada de
  escritura entre servicios (crear el gasto de un retiro) distingue si la conexión nunca
  se estableció ("el retiro no se realizó") de un timeout de lectura ("resultado
  incierto, puede haberse aplicado igual") — comportamientos verificados con pruebas
  unitarias que simulan cada escenario de red, sin levantar el otro servicio real.
- **Sin valores por defecto para `DB_PASSWORD` ni `JWT_SECRET`.** Los tres servicios
  fallan al arrancar (`Could not resolve placeholder`) si falta alguna de las dos — a
  propósito: un *fail fast* explícito es preferible a que el servicio arranque en
  silencio con una contraseña o un secreto de JWT predecibles.

## Roadmap

- Despliegue en AWS.
- `origen=META` en `transacciones-service`: hoy la protección contra editar/eliminar un
  aporte o retiro desde la pantalla general de transacciones es solo de UI — falta la
  barrera real del lado del backend (deuda técnica ya documentada en el diseño).
- Idempotencia en retiros (ID de operación), para que un reintento tras un resultado
  incierto no pueda duplicar un retiro.
- Integrar Graphify (Graphify Labs) para generar un grafo de conocimiento del código
  —servicios, dependencias y llamadas entre ellos— consultable por agentes de IA como
  Claude Code.
