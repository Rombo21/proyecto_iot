# Plan de Implementación — App Android (Kotlin + Jetpack Compose)

Adaptación del plan de 6 fases al proyecto real creado en `d:\Android\Proyectos\ControlAccesoIoT` (**Kotlin + Jetpack Compose + Material 3**, paquete `com.example.controlaccesoiot`).

---

## Estructura de Paquetes Objetivo (`com.example.controlaccesoiot`)

```text
app/src/main/java/com/example/controlaccesoiot/
├── MainActivity.kt
├── data/
│   ├── local/
│   │   └── SessionManager.kt          # SharedPreferences: sesión, rol, id_departamento, baseUrl/token
│   ├── model/
│   │   ├── AuthModels.kt              # LoginRequest, LoginResponse
│   │   ├── Departamento.kt
│   │   ├── Usuario.kt                 # rol (ADMIN/OPERADOR), estado (ACTIVO/INACTIVO/BLOQUEADO)
│   │   ├── Sensor.kt                  # codigo_sensor, tipo, estado (ACTIVO/INACTIVO/PERDIDO/BLOQUEADO)
│   │   ├── EventoAcceso.kt            # tipo_evento, resultado, fecha_hora
│   │   └── BarreraModels.kt           # EstadoBarreraResponse, AccionBarreraRequest
│   ├── remote/
│   │   ├── ApiService.kt              # Interfaz Retrofit con endpoints REST
│   │   └── RetrofitClient.kt          # OkHttp + LoggingInterceptor + Gson
│   └── repository/
│       └── AccesoRepository.kt        # Capa intermedia limpia entre ViewModels y API
└── ui/
    ├── navigation/
    │   └── AppNavigation.kt           # NavHost + BottomBar condicional según rol
    ├── login/
    │   ├── LoginScreen.kt
    │   └── LoginViewModel.kt
    ├── home/                          # Llavero digital + monitor en tiempo real
    │   ├── HomeScreen.kt
    │   └── HomeViewModel.kt
    ├── history/                       # Historial de accesos (Admin y Operador)
    │   ├── HistoryScreen.kt
    │   └── HistoryViewModel.kt
    ├── sensors/                       # Gestión de sensores (Solo Admin)
    │   ├── SensorsScreen.kt
    │   └── SensorsViewModel.kt
    ├── users/                         # CRUD de usuarios (Solo Admin)
    │   ├── UsersScreen.kt
    │   └── UsersViewModel.kt
    └── theme/                         # Ya creado por Android Studio
```

---

## Configuración Previa (Preparación del Proyecto)
1. **Version Catalog (`gradle/libs.versions.toml`) y `app/build.gradle.kts`:**
   - Agregar `retrofit`, `converter-gson`, `okhttp-logging-interceptor`.
   - Agregar `androidx-navigation-compose`.
   - Agregar `androidx-lifecycle-viewmodel-compose` y `androidx-material-icons-extended`.
2. **`AndroidManifest.xml`:**
   - Permisos `INTERNET` y `ACCESS_NETWORK_STATE`.
   - `android:usesCleartextTraffic="true"` en `<application>` si la API en AWS EC2 usa `http://IP_PUBLICA:PUERTO` sin certificado SSL.

---

## Fases de Desarrollo

### Fase 1: Capa de Datos, Red y Sesión
- [x] Agregar dependencias en `libs.versions.toml` y `app/build.gradle.kts` y sincronizar Gradle.
- [x] Configurar permisos y `usesCleartextTraffic` en `AndroidManifest.xml`.
- [x] Crear modelos en `data/model/` alineados con el JSON del backend AWS.
- [x] Implementar `RetrofitClient` y `ApiService` (configurado contra `http://100.25.78.180:3000/api/`).
- [x] Implementar `SessionManager` (`SharedPreferences`) para persistir sesión, rol e `id_departamento`.
- [ ] Verificar conectividad real desde el **smartphone físico** hacia la instancia AWS.

### Fase 2: Autenticación y Control de Acceso por Roles
- [x] Implementar `LoginScreen` y `LoginViewModel` (email, contraseña, manejo de errores, validación y botón de prueba de conexión AWS).
- [x] Implementar `AppNavigation` con `NavigationBar` (Material 3):
  - Pestañas para **todos (`ADMIN` y `OPERADOR`)**: **Inicio (Barrera / Tiempo Real)** e **Historial**.
  - Pestañas **exclusivas para `ADMIN`**: **Sensores** y **Usuarios**.
- [x] Mostrar en cabecera el departamento (`torre` / `numero`), nombre de usuario, rol y botón de cerrar sesión.

### Fase 3: Control de Barrera ("Llavero Digital") y Monitoreo en Tiempo Real
- [x] Indicador visual claro del estado de la barrera (**Abierta** / **Cerrada**).
- [x] Botones **"Abrir barrera"** y **"Cerrar barrera"** conectados a `POST .../barrera/accion`, registrando `APERTURA_MANUAL (APP)` / `CIERRE_MANUAL (APP)`.
- [x] Polling periódico con Coroutines en `HomeViewModel` (cada 2 s mientras la pantalla está activa y en estado `STARTED`) para detectar en tiempo real intentos RFID (`ACCESO_VALIDO` / `ACCESO_RECHAZADO`).
- [x] Tarjeta de alerta en tiempo real mostrando **quién intenta ingresar**, código de sensor, estado (`Válido` / `Fallido`) y botones:
  - **"Permitir Acceso"** (envía `PERMITIR` → aro LED verde + servo sube barrera).
  - **"Denegar Acceso"** (envía `DENEGAR` → mantiene aro LED rojo + barrera cerrada).

### Fase 4: Gestión de Sensores (Solo Administrador)
- [x] Listado de tarjetas/llaveros del departamento mostrando `codigo_sensor` (UID/MAC), `tipo`, usuario asignado y badge de color por `estado` (`ACTIVO`, `INACTIVO`, `PERDIDO`, `BLOQUEADO`).
- [x] Diálogo/formulario para registrar nuevo sensor (UID/MAC, tipo `Tarjeta`/`Llavero`, usuario del departamento, estado inicial).
- [x] Switch rápido + selector de estado por fila (`ACTIVO`, `INACTIVO`, `PERDIDO`, `BLOQUEADO`) reflejándose de inmediato en AWS.

### Fase 5: Gestión de Usuarios (Solo Admin) e Historial de Accesos
- [x] **CRUD de Usuarios (`UsersScreen` - Solo `ADMIN`):**
  - Listar residentes del departamento diferenciando al `ADMIN` de los `OPERADOR`.
  - **Agregar** nuevo operador (validando regla de 1 solo administrador por departamento).
  - **Modificar** datos / estado (`ACTIVO`, `INACTIVO`, `BLOQUEADO`).
  - **Eliminar** usuario con diálogo de confirmación (impidiendo eliminar al administrador único).
- [x] **Historial de Accesos (`HistoryScreen` - `ADMIN` y `OPERADOR`):**
  - Lista cronológica (`LazyColumn`) con pull-to-refresh (`PullToRefreshBox`) y filtros (`Todos`, `PERMITIDO`, `DENEGADO`).
  - Mostrar usuario, dispositivo/sensor (o `"App - Llavero digital"`), tipo de evento, resultado y fecha/hora.

### Fase 6: Integración End-to-End y Pruebas en Smartphone Físico
> Firmware y guía de armado físico del prototipo disponibles en `nodemcu/` (`ControlAccesoIoT_NodeMCU.ino` y `nodemcu/README.md`).

- [ ] **Caso 1 — Tarjeta válida (`ACTIVO`):** RFID → AWS valida → Aro LED verde + servo sube barrera → baja automáticamente a los **10 segundos** → evento visible de inmediato en la App.
- [ ] **Caso 2 — Tarjeta inválida / `INACTIVO` / `PERDIDO` / `BLOQUEADO`:** RFID → AWS rechaza → Aro LED rojo + barrera cerrada → alerta inmediata en App con botones *Permitir* / *Denegar*.
- [ ] **Caso 3 — Bloqueo dinámico desde App:** Admin cambia sensor a `BLOQUEADO` → siguiente lectura RFID da LED rojo.
- [ ] **Caso 4 — Control manual desde App:** Operador/Admin pulsa *Abrir barrera* → NodeMCU enciende LED verde y abre barrera → aparece `APERTURA_MANUAL (APP)` en historial.
- [ ] **Caso 5 — Prueba fuera de red local:** App instalada en el **smartphone físico** usando datos móviles o WiFi externo apuntando a la IP pública de AWS.
