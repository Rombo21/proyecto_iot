# Modelo de Datos y Contrato de API (App ↔ AWS ↔ NodeMCU)

Este documento consolida el modelo relacional sugerido en el PDF (págs. 7–8) junto con las columnas adicionales necesarias para cumplir todas las reglas de negocio (roles por departamento, asociación sensor-usuario, eventos manuales sin sensor físico y sincronización de barrera).

---

## 1. Modelo de Base de Datos (AWS - MySQL / PostgreSQL)

### `DEPARTAMENTOS`
| Columna | Tipo sugerido | Notas |
| --- | --- | --- |
| `id_departamento` | INT PK AI | Identificador del departamento |
| `numero` | VARCHAR(20) | Ej. `"402"` |
| `torre` | VARCHAR(50) | Ej. `"Torre A"` |
| `otros_datos` | VARCHAR(255) | Condominio, piso, etc. |

### `USUARIOS`
> **Ajuste respecto al PDF:** El PDF exige 1 administrador por departamento y operadores múltiples, pero omitía `id_departamento` y `rol` en su esquema opcional. Deben incluirse explícitamente.

| Columna | Tipo sugerido | Notas |
| --- | --- | --- |
| `id_usuario` | INT PK AI | Identificador del usuario |
| `id_departamento` | INT FK → `DEPARTAMENTOS` | Departamento al que pertenece |
| `nombre` | VARCHAR(100) | Nombre completo |
| `email` | VARCHAR(120) UNIQUE | Credencial de login |
| `password_hash` | VARCHAR(255) | Hash de contraseña (bcrypt/sha256 en backend) |
| `rol` | ENUM(`'ADMIN'`, `'OPERADOR'`) | Regla: exactamente 1 `'ADMIN'` por `id_departamento` |
| `estado` | ENUM(`'ACTIVO'`, `'INACTIVO'`, `'BLOQUEADO'`) | Solo `'ACTIVO'` puede iniciar sesión |
| `otros_datos` | VARCHAR(255) | Teléfono, RUT, etc. |

### `SENSORES`
> **Ajuste respecto al PDF:** Se agrega `id_usuario (FK)` porque cada usuario puede tener uno o más sensores asociados (pág. 3).

| Columna | Tipo sugerido | Notas |
| --- | --- | --- |
| `id_sensor` | INT PK AI | Identificador interno |
| `codigo_sensor` | VARCHAR(64) UNIQUE | UID / MAC de la tarjeta o llavero RFID |
| `estado` | ENUM(`'ACTIVO'`, `'INACTIVO'`, `'PERDIDO'`, `'BLOQUEADO'`) | Solo `'ACTIVO'` abre automáticamente |
| `id_departamento` | INT FK → `DEPARTAMENTOS` | Departamento dueño |
| `id_usuario` | INT FK NULLABLE → `USUARIOS` | Residente asignado |
| `tipo` | ENUM(`'LLAVERO'`, `'TARJETA'`) | Tipo físico del RFID |
| `fecha_alta` | DATETIME | Fecha de registro |
| `fecha_baja` | DATETIME NULL | Fecha de desactivación/baja |

### `EVENTOS_ACCESO`
> **Ajuste respecto al PDF:** `id_sensor` debe permitir `NULL` para eventos manuales desde la App (`APERTURA_MANUAL (APP)` / `CIERRE_MANUAL (APP)`).

| Columna | Tipo sugerido | Notas |
| --- | --- | --- |
| `id_evento` | INT PK AI | Identificador del evento |
| `id_departamento` | INT FK → `DEPARTAMENTOS` | Facilita filtrado por departamento |
| `id_sensor` | INT FK NULL → `SENSORES` | NULL cuando la acción viene de la App |
| `id_usuario` | INT FK NULL → `USUARIOS` | Usuario asociado o que ejecutó la acción |
| `tipo_evento` | ENUM(`'ACCESO_VALIDO'`, `'ACCESO_RECHAZADO'`, `'APERTURA_MANUAL (APP)'`, `'CIERRE_MANUAL (APP)'`) | Tipo de evento |
| `fecha_hora` | DATETIME | Timestamp del servidor |
| `resultado` | ENUM(`'PERMITIDO'`, `'DENEGADO'`) | Resultado final |

### `ESTADO_BARRERA` (o cola de comandos para NodeMCU)
Permite sincronizar el estado actual (`ABIERTA` / `CERRADA`) y los comandos remotos pendientes enviados desde la App hacia el NodeMCU:
- `id_estado` / `id_departamento`
- `estado_actual`: `'ABIERTA'` | `'CERRADA'`
- `comando_pendiente`: `'NINGUNO'` | `'ABRIR'` | `'CERRAR'` | `'PERMITIR'` | `'DENEGAR'`
- `actualizado_en`: DATETIME

---

## 2. Contrato de Endpoints REST Propuesto (App Android ↔ AWS)

> Ajustar las rutas o campos exactos en cuanto el backend en EC2 esté definido.

### Autenticación
- `POST /api/auth/login`
  - Body: `{ "email": "...", "password": "..." }`
  - Response: `{ "token": "...", "usuario": { "id_usuario", "nombre", "email", "rol", "estado", "id_departamento", "departamento": { "numero", "torre" } } }`

### Barrera y Tiempo Real
- `GET /api/departamentos/{idDepartamento}/barrera/estado`
  - Response: `{ "estado": "ABIERTA" | "CERRADA", "actualizado_en": "..." }`
- `POST /api/departamentos/{idDepartamento}/barrera/accion`
  - Body: `{ "id_usuario": 1, "accion": "ABRIR" | "CERRAR" | "PERMITIR" | "DENEGAR", "id_evento_relacionado": null }`
  - Efecto: actualiza comando/estado para NodeMCU y registra evento en `EVENTOS_ACCESO`.
- `GET /api/departamentos/{idDepartamento}/eventos?limit=50&resultado=PERMITIDO|DENEGADO`
  - Response: lista ordenada cronológicamente (más reciente primero) con nombre de usuario, código/tipo de sensor, `tipo_evento`, `resultado` y `fecha_hora`.

### Sensores (Solo `ADMIN`)
- `GET /api/departamentos/{idDepartamento}/sensores`
- `POST /api/sensores`
  - Body: `{ "codigo_sensor", "tipo", "estado", "id_departamento", "id_usuario" }`
- `PATCH /api/sensores/{idSensor}/estado`
  - Body: `{ "estado": "ACTIVO" | "INACTIVO" | "PERDIDO" | "BLOQUEADO" }`

### Usuarios (Solo `ADMIN`)
- `GET /api/departamentos/{idDepartamento}/usuarios`
- `POST /api/usuarios`
- `PUT /api/usuarios/{idUsuario}`
- `DELETE /api/usuarios/{idUsuario}`

---

## 3. Contrato NodeMCU V3 ↔ AWS
- `POST /api/iot/validar-rfid`
  - Body desde NodeMCU: `{ "codigo_sensor": "A1B2C3D4" }`
  - Response hacia NodeMCU: `{ "permitido": true|false, "mensaje": "...", "duracion_apertura_seg": 10 }`
  - Efecto en backend: registra inmediatamente `ACCESO_VALIDO` o `ACCESO_RECHAZADO` en `EVENTOS_ACCESO` para que la App lo muestre en el próximo ciclo de polling/socket.
- `GET /api/iot/comando-barrera` (cada ~1s desde NodeMCU)
  - Response: `{ "comando": "NINGUNO" | "ABRIR" | "CERRAR" | "PERMITIR" | "DENEGAR" }`
  - Efecto: el NodeMCU ejecuta aro LED verde/rojo + servo motor y confirma/resetea comando.
