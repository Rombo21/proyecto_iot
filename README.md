# ControlAccesoIoT — Informe del Proyecto

Sistema integral de **Control de Acceso IoT para Condominio**, compuesto por una **Aplicación Móvil Android** (Kotlin + Jetpack Compose), un **Backend REST y Base de Datos en AWS EC2** (Node.js + MySQL + phpMyAdmin) y un **Prototipo Hardware IoT** basado en **NodeMCU V3 (ESP8266)** con lector RFID, aro LED y servo motor.

---

## 1. Identificación Académica

| Campo | Detalle |
| :--- | :--- |
| **Asignatura** | Aplicaciones Móviles para IoT (`TI2042`) |
| **Institución** | INACAP — Sede La Serena |
| **Docente** | Jorge Luis Cortés Gallardo |
| **Evaluaciones** | Sumativa N°3 (35%) y Sumativa N°4 (25%) — Entrega Integral (130 pts) |
| **Integrantes** | Benjamin Antipa, Alvaro Obregón, Emanuel Román |

---

## 2. Objetivo General y Alcance

Diseñar e implementar una solución IoT completa para gestionar el acceso de un condominio mediante tarjetas y llaveros **RFID (13.56 MHz)**, validando sus identificadores (`UID/MAC`) en tiempo real contra una base de datos alojada en **AWS**, con supervisión, control remoto de barrera y administración de usuarios y sensores desde una aplicación móvil Android ejecutada en un **smartphone físico**.

### Roles y Reglas de Negocio
- **Super Administrador (`SUPER_ADMIN`) — Administración General del Condominio:**
  - Crear y listar **Torres y Departamentos** (`DEPARTAMENTOS`).
  - Crear los administradores (`ADMIN`) de cada departamento y los operadores (`OPERADOR`), asignándoles **Torre y Departamento** al crear o editar.
  - Supervisar y gestionar sensores, usuarios, barrera e historial de cualquier departamento del condominio.
- **Múltiples usuarios por departamento:** cada departamento puede tener varios residentes y cada usuario puede tener uno o más sensores RFID asociados.
- **Administrador (`ADMIN`) — exactamente 1 por departamento:**
  - Registrar nuevos sensores RFID (UID/MAC, tipo `TARJETA`/`LLAVERO`, estado inicial y usuario asignado).
  - Activar, desactivar o marcar sensores como `PERDIDO` o `BLOQUEADO` con reflejo inmediato en AWS.
  - Administrar usuarios del departamento (agregar operadores, modificar datos/estado, eliminar operadores).
- **Operador (`OPERADOR`) — residentes del departamento:**
  - Usar sus sensores RFID físicos para ingresar.
  - Usar la app como **"Llavero Digital"** (abrir/cerrar barrera manualmente y responder intentos en tiempo real).
  - Consultar el historial de accesos del departamento.
  - Sin acceso a gestión de sensores ni administración de usuarios.

---

## 3. Arquitectura del Sistema

```mermaid
flowchart LR
    APP["App Android<br/>(Kotlin + Jetpack Compose)"] <-- "HTTP REST + JWT<br/>Puerto 3000" --> API["API REST Node.js + Express<br/>(AWS EC2 • PM2)"]
    API <-- "SQL (127.0.0.1:3306)" --> DB[("MySQL Server<br/>control_acceso_iot")]
    PMA["phpMyAdmin<br/>(Apache2 • Puerto 80)"] --> DB
    MCU["NodeMCU V3 (ESP8266)<br/>WiFi 2.4 GHz"] <-- "HTTP REST (/api/iot/*)<br/>Puerto 3000" --> API
    MCU --- RFID["Lector RFID RC522<br/>(SPI • 3.3V)"]
    MCU --- LED["Aro LED 12 WS2812B<br/>(Verde / Rojo)"]
    MCU --- SERVO["Servo Motor<br/>(Barrera 10s)"]
```

---

## 4. Estructura del Repositorio

```text
ControlAccesoIoT/
├── app/                          # Aplicación Android (Kotlin + Jetpack Compose + Material 3)
│   └── src/main/java/com/example/controlaccesoiot/
│       ├── MainActivity.kt
│       ├── data/
│       │   ├── local/            # SessionManager (SharedPreferences + rol + JWT)
│       │   ├── model/            # Modelos de dominio y DTOs de API
│       │   ├── remote/           # RetrofitClient, ApiService y logging HTTP
│       │   └── repository/       # AccesoRepository
│       └── ui/
│           ├── login/            # Autenticación y prueba de conexión AWS
│           ├── navigation/       # Navegación condicional por rol (ADMIN / OPERADOR)
│           ├── home/             # Llavero digital + monitor en tiempo real (polling 2s)
│           ├── history/          # Historial cronológico con filtros y PullToRefresh
│           ├── sensors/          # Gestión de sensores RFID (solo ADMIN)
│           └── users/            # CRUD de usuarios del departamento (solo ADMIN)
├── backend/                      # Servidor API REST + esquema MySQL + script Ubuntu
│   ├── database/schema.sql       # Creación de tablas y datos semilla
│   ├── src/                      # server.js, db.js, authMiddleware.js
│   ├── setup-aws-ubuntu.sh       # Instalador automatizado (MySQL, phpMyAdmin, Node 20, PM2)
│   └── README.md                 # Guía de despliegue en EC2
├── nodemcu/                      # Firmware y documentación del prototipo físico
│   ├── ControlAccesoIoT_NodeMCU/ControlAccesoIoT_NodeMCU.ino
│   └── README.md                 # Lista de materiales, pinout seguro y guía Arduino IDE
└── contexto/                     # Documentación de requerimientos, API y plan de fases
```

---

## 5. Diseño de Base de Datos (AWS MySQL)

El esquema implementado en [backend/database/schema.sql](./backend/database/schema.sql) normaliza las relaciones necesarias para soportar roles por departamento, trazabilidad de eventos manuales y sincronización de barrera:

| Tabla | Propósito | Campos clave |
| :--- | :--- | :--- |
| **`DEPARTAMENTOS`** | Unidades del condominio | `id_departamento`, `numero`, `torre`, `otros_datos` |
| **`USUARIOS`** | Residentes y rol por departamento | `id_usuario`, `id_departamento (FK)`, `nombre`, `email`, `password_hash`, `rol` (`ADMIN`/`OPERADOR`), `estado` (`ACTIVO`/`INACTIVO`/`BLOQUEADO`) |
| **`SENSORES`** | Tarjetas y llaveros RFID registrados | `id_sensor`, `codigo_sensor` (UID/MAC único), `estado` (`ACTIVO`/`INACTIVO`/`PERDIDO`/`BLOQUEADO`), `id_departamento (FK)`, `id_usuario (FK)`, `tipo` (`LLAVERO`/`TARJETA`) |
| **`EVENTOS_ACCESO`** | Auditoría de entradas y acciones app | `id_evento`, `id_departamento (FK)`, `id_sensor (FK NULL)`, `id_usuario (FK NULL)`, `tipo_evento`, `fecha_hora`, `resultado` (`PERMITIDO`/`DENEGADO`) |
| **`ESTADO_BARRERA`** | Estado y cola de comandos App ↔ IoT | `id_departamento (PK/FK)`, `estado_actual` (`ABIERTA`/`CERRADA`), `comando_pendiente` (`NINGUNO`/`ABRIR`/`CERRAR`/`PERMITIR`/`DENEGAR`) |

> Para visualizar y administrar gráficamente las tablas en el servidor se instaló **phpMyAdmin** bajo Apache2 en `http://100.25.78.180/phpmyadmin/`.

---

## 6. Backend API REST (AWS EC2)

Desplegado sobre **Ubuntu 24.04.5 LTS** (IP elástica `100.25.78.180`) con **Node.js 20 + Express + PM2** (`pm2-ubuntu.service` habilitado para reinicios):

| Grupo | Endpoint | Descripción |
| :--- | :--- | :--- |
| **Salud** | `GET /api/health` | Verifica disponibilidad de la API y conexión a MySQL |
| **Auth** | `POST /api/auth/login` | Autenticación con `bcryptjs` + emisión de token `JWT` |
| **Barrera** | `GET /api/departamentos/:id/barrera/estado` | Estado actual (`ABIERTA`/`CERRADA`) y comando pendiente |
| **Barrera** | `POST /api/departamentos/:id/barrera/accion` | Envía `ABRIR`, `CERRAR`, `PERMITIR` o `DENEGAR` y registra evento |
| **Eventos** | `GET /api/departamentos/:id/eventos` | Historial cronológico filtrable por `PERMITIDO` / `DENEGADO` |
| **Sensores** | `GET / POST / PATCH /api/sensores...` | Listado, registro y cambio de estado (solo `ADMIN`) |
| **Usuarios** | `GET / POST / PUT / DELETE /api/usuarios...` | CRUD de residentes respetando 1 `ADMIN` por depto (solo `ADMIN`) |
| **IoT** | `POST /api/iot/validar-rfid` | Valida UID desde NodeMCU, registra evento y responde color LED + 10s |
| **IoT** | `GET /api/iot/comando-barrera` | Entrega y limpia comandos remotos pendientes para el NodeMCU |
| **IoT** | `POST /api/iot/estado-barrera` | Sincroniza el cierre automático tras los 10 segundos |

---

## 7. Aplicación Móvil Android

Desarrollada en **Android Studio** con **Kotlin**, **Jetpack Compose**, **Material 3**, **Retrofit 2 + Gson**, **OkHttp Logging**, **Coroutines** y **Navigation Compose** (`minSdk 24`, `targetSdk 37`):

1. **Login y Verificación de Conectividad (`ui/login/`):** inicio de sesión validando estado `ACTIVO`, persistencia con `SessionManager` y botón de diagnóstico rápido hacia `/api/health`.
2. **Control por Roles (`ui/navigation/`):** la barra inferior muestra **Inicio** e **Historial** a todos los usuarios, y habilita **Sensores** y **Usuarios** exclusivamente cuando `rol == ADMIN`.
3. **Llavero Digital y Tiempo Real (`ui/home/`):** muestra estado de barrera (`ABIERTA`/`CERRADA`), botones **Abrir barrera** / **Cerrar barrera**, polling automático cada 2 segundos ligado al ciclo de vida (`repeatOnLifecycle(STARTED)`), tarjeta con último intento RFID y botones inmediatos **Permitir Acceso** / **Denegar Acceso**.
4. **Gestión de Sensores (`ui/sensors/`):** listado filtrable por estado, switch rápido de activación, menú para marcar `PERDIDO`/`BLOQUEADO` y formulario flotante de registro.
5. **Gestión de Usuarios (`ui/users/`) e Historial (`ui/history/`):** CRUD completo de operadores y listado cronológico con `PullToRefreshBox` y filtros.

---

## 8. Prototipo Hardware IoT (`nodemcu/`)

El firmware [ControlAccesoIoT_NodeMCU.ino](./nodemcu/ControlAccesoIoT_NodeMCU/ControlAccesoIoT_NodeMCU.ino) implementa una máquina de estados **no bloqueante (`millis()`)** para evitar que la espera de 10 segundos congele los comandos remotos de la app:

- **Lector RFID MFRC522 (`3.3V`):** `RST=D0`, `SDA=D2`, `SCK=D5`, `MISO=D6`, `MOSI=D7`.
- **Aro LED 12 WS2812B:** `DIN=D4` (azul tenue en espera, **verde** al permitir acceso, **rojo** al denegar).
- **Servo Motor (Barrera):** `SIG=D1` (se levanta en acceso permitido y baja automáticamente a los **10 segundos** notificando `"CERRADA"` a AWS).

Ver detalle completo de cableado, alimentación externa 5V y librerías en [nodemcu/README.md](./nodemcu/README.md).

---

## 9. Puesta en Marcha y Pruebas

### A. Compilar e instalar la App Android
1. Clonar este repositorio y abrir la carpeta raíz en **Android Studio**.
2. Esperar el **Gradle Sync** y compilar con `Build > Make Project` (`Ctrl + F9`).
3. Conectar un **smartphone físico** con *Depuración USB* activa y ejecutar `Run ▶`.
4. Cuentas semilla disponibles para pruebas:
   - **Super Administrador:** `superadmin@condominio.cl` / `SuperAdmin123*`
   - **Administrador (Torre A - Depto 402):** `admin@condominio.cl` / `Admin123*`
   - **Operador (Torre A - Depto 402):** `operador@condominio.cl` / `Operador123*`

### B. Cargar el firmware al NodeMCU V3
1. Seguir los pasos de [nodemcu/README.md](./nodemcu/README.md) para configurar placa ESP8266 y librerías (`MFRC522`, `Adafruit NeoPixel`, `ArduinoJson`).
2. Configurar `WIFI_SSID` y `WIFI_PASSWORD` (red **2.4 GHz**) y subir el sketch.
3. Verificar en el Monitor Serie (`115200 baud`) los UIDs leídos y probar la integración completa con el checklist de Fase 6 en [contexto/plan-implementacion.md](./contexto/plan-implementacion.md).

---

## 10. Análisis de Entornos OT y Acciones de Mejora

De acuerdo con los criterios de la asignatura (`3.1.4` y `4.1.3`), se evaluaron los entornos de despliegue y mejoras para llevar el prototipo hacia un estándar de industria OT/IoT:

1. **Seguridad y cifrado en tránsito (IT/OT):** actualmente la comunicación hacia EC2 usa HTTP en el puerto `3000` para facilitar la depuración académica; en producción se debe incorporar **HTTPS/TLS** con proxy inverso (Nginx + Let's Encrypt) y autenticación por **API Key / mTLS** en los endpoints del NodeMCU (`/api/iot/*`), siguiendo principios de segmentación OT/IT (IEC 62443).
2. **Protocolo de mensajería en tiempo real:** reemplazar el *polling* HTTP por un broker **MQTT sobre TLS** (ej. Mosquitto en EC2) + notificaciones push **Firebase Cloud Messaging (FCM)** reduce latencia y consumo de red/batería al escalar a múltiples portones o condominios.
3. **Confiabilidad eléctrica y física (OT):** separar la alimentación `5V` del servo motor y del aro LED respecto al regulador `3.3V` del ESP8266/RC522 evitando reinicios por picos de corriente, e incorporar un **sensor fin de carrera / ultrasónico** para confirmar cierre físico real de la barrera y evitar atrapamientos.
4. **Resiliencia ante cortes de red:** agregar una caché local de los últimos UIDs válidos en memoria flash (`LittleFS`) del NodeMCU para permitir contingencia controlada si se cae temporalmente la conexión WiFi con AWS.
