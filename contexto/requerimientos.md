# Requerimientos y Rúbrica de Evaluación

Fuente: `Prueba_Aplicaciones_Moviles_Tercera_Cuarta_Evaluación.pdf` — *Aplicaciones Móviles para IoT (TI2042)*.

---

## 1. Objetivo General
Desarrollar un sistema de control de acceso para un condominio basado en tecnología RFID y componentes IoT que registre y valide las MAC/UID de dispositivos RFID (tarjetas y llaveros), gestionado mediante una aplicación móvil Android y una base de datos en la nube (AWS).

---

## 2. Reglas de Negocio y Roles

### Múltiples usuarios por departamento
- Un mismo departamento puede tener múltiples usuarios (varios residentes).
- Cada usuario puede tener uno o más sensores asociados (tarjetas y/o llaveros RFID).

### Rol `ADMIN` (Administrador de departamento)
- Debe existir **exactamente un usuario administrador por departamento**.
- Funciones exclusivas del administrador:
  - Registrar nuevos sensores asociados al departamento y a un usuario.
  - Activar / desactivar sensores y marcarlos como `PERDIDO` o `BLOQUEADO`.
  - Gestionar usuarios del mismo departamento (agregar, modificar, activar/desactivar, eliminar — requerido en la rúbrica).

### Rol `OPERADOR` (Residente)
- Los demás usuarios del departamento tienen rol de operador:
  - Pueden usar sus sensores RFID para ingresar.
  - Pueden visualizar el historial de accesos del departamento.
  - Pueden usar la app como **"llavero digital"** (apertura/cierre remoto y monitoreo/respuesta de accesos).
  - **No** pueden agregar, eliminar ni cambiar estados de sensores.
  - **No** pueden cambiar configuraciones del departamento ni administrar usuarios.

---

## 3. Requisitos Técnicos y Funcionales

### A. Gestión de Sensores (Solo Administrador)
- Pantalla dedicada de **"Gestión de Sensores"**.
- Campos para registrar nuevo sensor:
  - Código único del sensor (`MAC / UID RFID`).
  - Tipo (`Llavero` / `Tarjeta`).
  - Estado inicial (`ACTIVO`, `INACTIVO`, `PERDIDO`, `BLOQUEADO`).
  - Asociación al departamento y usuario.
- Cambio de estado en línea:
  - Permitir cambiar el estado de cada sensor (`ACTIVO`, `INACTIVO`, `PERDIDO`, `BLOQUEADO`).
  - El cambio debe reflejarse inmediatamente en la BD en AWS para que el NodeMCU considere el nuevo estado en la siguiente lectura.

### B. Control Manual de Barrera desde la App ("Llavero Digital")
- Botón **"Abrir barrera"** (levantar) y botón **"Cerrar barrera"** (bajar).
- Mostrar el estado actual de la barrera (**Abierta** / **Cerrada**).
- Enviar la acción al backend/API en AWS, el cual notifica/coordina al NodeMCU.
- Toda apertura o cierre manual desde la app debe quedar registrada como evento en `EVENTOS_ACCESO` (`APERTURA_MANUAL (APP)` / `CIERRE_MANUAL (APP)`).

### C. Validación de Acceso en Hardware (NodeMCU V3 + AWS)
- **Si el llavero o tarjeta RFID es válido (`ACTIVO`):**
  1. El aro LED de 12 LEDs se enciende en **color verde**.
  2. El servo motor levanta la barrera de acceso.
  3. Después de **10 segundos**, la barrera vuelve a bajar automáticamente.
  4. Se registra fecha y hora del acceso en AWS.
  5. La App Móvil visualiza inmediatamente el evento ocurrido.
- **Si el llavero o tarjeta RFID no tiene acceso (no existe, `INACTIVO`, `PERDIDO` o `BLOQUEADO`):**
  1. El aro LED de 12 LEDs se enciende en **color rojo**.
  2. La barrera permanece cerrada.
  3. Se registra fecha y hora del intento rechazado en AWS.
  4. La App Móvil visualiza inmediatamente el evento ocurrido.

### D. Gestión y Monitoreo en Tiempo Real desde la App
- Mostrar en tiempo real el estado de los accesos (**Válido** / **Fallido**).
- Identificar quién intenta ingresar y mostrar dos opciones de acción:
  - **Permitir Acceso:** al presionar el botón, el aro LED enciende en verde y el servo motor levanta la barrera.
  - **Denegar Acceso:** mantener el aro LED en rojo y no activar la barrera.

### E. Registro en la Nube (AWS)
- Crear instancia en AWS (EC2) con base de datos.
- Tabla para registrar MAC/UID de tarjetas y llaveros válidos y su estado.
- Tabla para registrar eventos de acceso (`PERMITIDO` / `DENEGADO`) con fecha, hora y dispositivo.
- APIs REST para insertar, actualizar y consultar datos desde la App y el NodeMCU.

### F. Gestión de Usuarios e Historial (Rúbrica pág. 9)
- **Usuarios (Administrador):** Agregar, modificar y eliminar usuarios del departamento.
- **Historial de Accesos:** Visualización clara y ordenada de los eventos registrados del departamento.

---

## 4. Materiales de Hardware Requeridos
- **NodeMCU V3 (ESP8266):** Microcontrolador principal con WiFi integrado.
- **Lector RFID (ej. RC522):** Lectura de tarjetas y llaveros.
- **Tarjetas y Llaveros RFID:** Dispositivos de identificación (UID/MAC).
- **Aro LED de 12 LEDs (WS2812 / NeoPixel):** Indicador visual (verde = permitido, rojo = denegado).
- **Servo Motor (ej. SG90 / MG90S):** Actuador de la barrera de acceso.

---

## 5. Rúbrica de Evaluación (130 Puntos Total)

| Criterio | Puntaje | Detalle clave |
| --- | ---: | --- |
| 1. Funcionamiento del Prototipo | 25 pts | Conexión funcional de dispositivos mostrando operación del sistema IoT. |
| 2. Diseño e Implementación Técnica | 25 pts | Configuración correcta del NodeMCU y componentes físicos (aro LED, servo, RFID) + integración con AWS. |
| 3. Funcionalidad del Sistema | 30 pts | Registro y validación de accesos en tiempo real + respuesta adecuada de aro LED y barrera. |
| 4. Desarrollo de la Aplicación Móvil | 50 pts | Diseño intuitivo y funcional, manejo de accesos e historial, registrar sensores, activar/desactivar sensores, agregar/modificar/eliminar usuarios. |
| **Total** | **130 pts** | Nota 4.0 con **77 pts (60%)**. Entrega **integral obligatoria** en **smartphone real**. |
