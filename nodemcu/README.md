# Hardware y Armado Físico — NodeMCU V3 (ESP8266)

Guía completa para armar el prototipo físico exigido en la rúbrica (`TI2042`), conectado en tiempo real a tu servidor AWS (`http://100.25.78.180:3000`) y a la App Android.

---

## 1. Lista de Materiales
1. **NodeMCU V3 (ESP8266 CH340)** — microcontrolador con WiFi integrado.
2. **Módulo Lector RFID RC522** + tarjetas y llaveros RFID (13.56 MHz).
3. **Aro LED de 12 LEDs RGB (WS2812B / NeoPixel)**.
4. **Servo Motor** (SG90 o MG90S) para simular la barrera del condominio.
5. **Protoboard** y cables jumper (Macho-Hembra y Macho-Macho).
6. **Recomendado (muy importante):**
   - **Fuente externa de 5V** (cargador 5V 2A o módulo MB102) para alimentar el **Servo Motor** y el **Aro LED**.
   - **1 resistencia de 330 Ω** (entre `D4` y el pin `DIN` del Aro LED para proteger los LEDs).

> [!WARNING] **Dos reglas críticas para no quemar ni reiniciar el hardware**
> 1. **El lector RFID RC522 funciona estrictamente a `3.3V`**. Nunca lo conectes a `5V` / `VU` / `VIN` o se dañará de forma permanente.
> 2. **Servo + Aro LED consumen picos de corriente.** Si los alimentas desde el regulador `3.3V` del NodeMCU, este se reiniciará al mover la barrera. Aliméntalos a `5V` desde una fuente externa (o desde el pin `VU` solo si tu USB entrega buena corriente) y **une siempre todos los `GND` en común** (GND fuente 5V + GND NodeMCU + GND Servo + GND Aro LED).

---

## 2. Tabla de Conexiones (Pinout Seguro)

Este mapeo deja libres `D3 (GPIO0)` y `D8 (GPIO15)` para evitar problemas de arranque (*boot fail*) en el ESP8266:

| Componente | Pin del Componente | Pin en NodeMCU V3 | GPIO ESP8266 | Voltaje / Nota |
| :--- | :--- | :--- | :--- | :--- |
| **RFID RC522** | `3.3V` | **`3V3`** | — | **Solo 3.3V** |
| **RFID RC522** | `GND` | **`GND`** | — | Tierra común |
| **RFID RC522** | `RST` | **`D0`** | GPIO16 | Reset |
| **RFID RC522** | `SDA (SS)` | **`D2`** | GPIO4 | Chip Select |
| **RFID RC522** | `SCK` | **`D5`** | GPIO14 | SPI Clock |
| **RFID RC522** | `MISO` | **`D6`** | GPIO12 | SPI MISO |
| **RFID RC522** | `MOSI` | **`D7`** | GPIO13 | SPI MOSI |
| **RFID RC522** | `IRQ` | *(Sin conectar)* | — | No se usa |
| **Aro LED 12** | `VCC / 5V` | Fuente `5V` (o `VU`) | — | 5V |
| **Aro LED 12** | `GND` | **`GND`** común | — | Tierra común |
| **Aro LED 12** | `DIN` | **`D4`** (vía 330 Ω) | GPIO2 | Señal de datos |
| **Servo Motor** | Rojo (`VCC`) | Fuente `5V` (o `VU`) | — | 5V |
| **Servo Motor** | Café/Negro (`GND`) | **`GND`** común | — | Tierra común |
| **Servo Motor** | Naranja/Amarillo (`SIG`) | **`D1`** | GPIO5 | Señal PWM |

### Esquema rápido de alimentación común
```text
[Fuente Externa 5V] (+) ---------> [VCC Servo] + [5V Aro LED]
                    (-) --+------> [GND Servo] + [GND Aro LED]
                          |
[USB PC] -> [NodeMCU V3] [GND] <--+ (¡GND unido en la protoboard!)
               |
             [3V3] --------------> [3.3V RC522]
```

---

## 3. Configuración en Arduino IDE

### Paso 1: Instalar soporte de placa ESP8266
1. Abre **Arduino IDE** → `File > Preferences` (`Archivo > Preferencias`).
2. En **Additional Boards Manager URLs**, agrega:
   ```text
   https://arduino.esp8266.com/stable/package_esp8266com_index.json
   ```
3. Ve a `Tools > Board > Boards Manager...`, busca **`esp8266`** e instala **`esp8266 by ESP8266 Community`**.
4. Selecciona la placa: **`Tools > Board > esp8266 > NodeMCU 1.0 (ESP-12E Module)`** (funciona igual para NodeMCU V3 CH340).
5. Si Windows no reconoce el puerto COM del NodeMCU V3, instala el driver **CH340 / CH341**.

### Paso 2: Instalar las 3 librerías necesarias
En `Sketch > Include Library > Manage Libraries...` (Gestor de Bibliotecas), instala:
1. **`MFRC522`** (by GithubCommunity)
2. **`Adafruit NeoPixel`** (by Adafruit)
3. **`ArduinoJson`** (by Benoit Blanchon — versión 7.x)

*(Las librerías `ESP8266WiFi`, `ESP8266HTTPClient`, `SPI` y `Servo` ya vienen incluidas con el paquete ESP8266).*

### Paso 3: Configurar WiFi y subir el sketch
1. Abre [ControlAccesoIoT_NodeMCU.ino](./ControlAccesoIoT_NodeMCU/ControlAccesoIoT_NodeMCU.ino).
2. Edita las líneas de tu red WiFi (importante: **NodeMCU V3 solo soporta WiFi 2.4 GHz**, no redes 5 GHz):
   ```cpp
   const char* WIFI_SSID     = "TU_WIFI_2_4GHZ";
   const char* WIFI_PASSWORD = "TU_PASSWORD";
   ```
3. Verifica que `API_BASE_URL` apunte a tu servidor AWS: `http://100.25.78.180:3000/api/iot`.
4. Conecta el NodeMCU por USB, selecciona el puerto `COMx` y presiona **Subir (`Upload`)**.
5. Abre el **Monitor Serie** (`Tools > Serial Monitor`) a **`115200 baud`**:
   - Verás `WiFi conectado. IP local NodeMCU: ...`
   - El aro LED quedará en **azul tenue** (en línea).

---

## 4. Cómo obtener el UID de tus tarjetas y registrarlas en la App
1. Con el Monitor Serie abierto a `115200 baud`, acerca una tarjeta o llavero al lector RC522.
2. En consola aparecerá:
   ```text
   [RFID] UID detectado: 93A14F02
   ```
   *(El primer intento dará LED rojo porque aún no está registrado en AWS, y ese intento rechazado aparecerá al instante en la App Android).*
3. Entra a la **App Android** como **Administrador** (`admin@condominio.cl` / `Admin123*`), ve a la pestaña **Sensores → `+`**, ingresa `93A14F02`, elige `TARJETA` o `LLAVERO`, estado `ACTIVO`, asigna un usuario y guarda.
4. Vuelve a pasar la misma tarjeta: ahora el Aro LED se pondrá **VERDE**, el servo abrirá la barrera y a los **10 segundos** volverá a bajar automáticamente.

---

## 5. Checklist de Pruebas End-to-End (Fase 6 de la Rúbrica)
- [ ] **Prueba 1 (Tarjeta válida `ACTIVO`):** Acercar tarjeta → Aro LED **verde** + Servo abre → baja solo a los **10 segundos** → evento aparece en **Inicio** e **Historial** de la App.
- [ ] **Prueba 2 (Tarjeta inválida / `INACTIVO` / `PERDIDO` / `BLOQUEADO`):** Acercar tarjeta → Aro LED **rojo** + barrera cerrada → aparece alerta inmediata en la App.
- [ ] **Prueba 3 (Control desde alerta en App):** Presionar **Permitir Acceso** (LED verde + abre barrera 10s) y luego probar **Denegar Acceso** (LED rojo + cerrada).
- [ ] **Prueba 4 (Bloqueo dinámico):** En la pestaña **Sensores**, desactivar o marcar como `BLOQUEADO` la tarjeta → volver a pasarla → ahora da LED **rojo**.
- [ ] **Prueba 5 (Llavero digital manual):** Presionar **Abrir barrera** y **Cerrar barrera** → el prototipo responde y queda `APERTURA_MANUAL (APP)` / `CIERRE_MANUAL (APP)` en el Historial.
- [ ] **Prueba 6 (Smartphone sin USB / red externa):** Probar la App en el **smartphone físico** usando datos móviles (4G/5G) contra `100.25.78.180:3000` mientras el NodeMCU está conectado a su WiFi 2.4 GHz.
