/*
 * ControlAccesoIoT - Firmware para NodeMCU V3 (ESP8266)
 * Asignatura: Aplicaciones Móviles para IoT (TI2042)
 *
 * Hardware conectado:
 *  - Lector RFID MFRC522 (SPI, 3.3V)
 *  - Aro LED 12 LEDs WS2812B / NeoPixel
 *  - Servo Motor SG90 / MG90S (barrera)
 *
 * Comunicación HTTP REST con servidor AWS EC2 (http://100.25.78.180:3000/api/iot/...)
 */

#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <Adafruit_NeoPixel.h>
#include <Servo.h>
#include <ArduinoJson.h>

// ==================== CONFIGURACIÓN WIFI Y SERVIDOR ====================
const char* WIFI_SSID     = "J3tbl4k";
const char* WIFI_PASSWORD = "qwerty123";

const char* API_BASE_URL  = "http://100.25.78.180:3000/api/iot";
const int   ID_DEPARTAMENTO = 1;

// ==================== PINES NODEMCU V3 (ESP8266) ====================
// Lector RFID MFRC522 (Alimentar estrictamente a 3.3V)
#define RFID_RST_PIN  D0  // GPIO16
#define RFID_SS_PIN   D2  // GPIO4
// Pines SPI fijos en NodeMCU V3: SCK=D5 (GPIO14), MISO=D6 (GPIO12), MOSI=D7 (GPIO13)

// Aro LED 12 LEDs (WS2812 / NeoPixel)
#define LED_PIN       D4  // GPIO2
#define LED_COUNT     12

// Servo Motor (Barrera)
#define SERVO_PIN     D1  // GPIO5

// ==================== PARÁMETROS DE OPERACIÓN ====================
// Ajusta estos ángulos según cómo montes físicamente el brazo de tu barrera
const int SERVO_ANGULO_CERRADO = 0;
const int SERVO_ANGULO_ABIERTO = 90;

// Si está en false, "Abrir barrera" manual desde la App mantiene abierta hasta pulsar "Cerrar barrera".
// Si lo pones en true, también se cerrará automáticamente tras 10 segundos.
const bool AUTO_CERRAR_EN_APERTURA_MANUAL = false;

const unsigned long TIEMPO_APERTURA_MS     = 10000UL; // 10 segundos requeridos por rúbrica
const unsigned long TIEMPO_LED_ROJO_MS     = 3000UL;
const unsigned long INTERVALO_POLLING_MS   = 1200UL;
const unsigned long DEBOUNCE_RFID_MS       = 2500UL;

// ==================== OBJETOS GLOBALES ====================
MFRC522 mfrc522(RFID_SS_PIN, RFID_RST_PIN);
Adafruit_NeoPixel aroLed(LED_COUNT, LED_PIN, NEO_GRB + NEO_KHZ800);
Servo barreraServo;
WiFiClient wifiClient;

// ==================== ESTADO NO BLOQUEANTE ====================
bool barreraAbierta = false;
bool autoCierreActivo = false;
unsigned long momentoAperturaMs = 0;
unsigned long duracionAperturaActualMs = TIEMPO_APERTURA_MS;

bool alertaRojaActiva = false;
unsigned long momentoAlertaRojaMs = 0;

unsigned long ultimoPollingMs = 0;
unsigned long ultimaLecturaRfidMs = 0;
String ultimoUidLeido = "";

// ==================== FUNCIONES DE HARDWARE ====================
void setAroColor(uint8_t r, uint8_t g, uint8_t b, uint8_t brillo = 80) {
  aroLed.setBrightness(brillo);
  for (int i = 0; i < LED_COUNT; i++) {
    aroLed.setPixelColor(i, aroLed.Color(r, g, b));
  }
  aroLed.show();
}

void setAroReposo() {
  // Azul tenue indicando sistema en línea y esperando lectura
  setAroColor(0, 30, 80, 35);
}

void setAroVerde() {
  setAroColor(0, 255, 0, 110);
}

void setAroRojo() {
  setAroColor(255, 0, 0, 120);
}

void moverBarrera(bool abrir) {
  barreraAbierta = abrir;
  barreraServo.write(abrir ? SERVO_ANGULO_ABIERTO : SERVO_ANGULO_CERRADO);
  Serial.println(abrir ? "[BARRERA] -> ABIERTA" : "[BARRERA] -> CERRADA");
}

void activarAccesoPermitido(unsigned long duracionMs, bool conAutoCierre) {
  alertaRojaActiva = false;
  setAroVerde();
  moverBarrera(true);
  autoCierreActivo = conAutoCierre;
  momentoAperturaMs = millis();
  duracionAperturaActualMs = duracionMs;
}

void activarAccesoDenegado() {
  autoCierreActivo = false;
  moverBarrera(false);
  setAroRojo();
  alertaRojaActiva = true;
  momentoAlertaRojaMs = millis();
}

void cerrarBarreraYReposo() {
  autoCierreActivo = false;
  alertaRojaActiva = false;
  moverBarrera(false);
  setAroReposo();
}

// ==================== COMUNICACIÓN CON AWS ====================
void escanearRedes24GHz() {
  Serial.println("[WIFI] Escaneando redes 2.4 GHz visibles...");
  int n = WiFi.scanNetworks();
  if (n <= 0) {
    Serial.println("[WIFI] No se detectó ninguna red 2.4 GHz.");
    return;
  }
  bool encontrada = false;
  for (int i = 0; i < n; i++) {
    String ssid = WiFi.SSID(i);
    if (ssid == WIFI_SSID) encontrada = true;
    Serial.printf("  - %s (RSSI: %d dBm, ch: %d, enc: %d)\n",
                  ssid.c_str(), WiFi.RSSI(i), WiFi.channel(i), (int)WiFi.encryptionType(i));
  }
  if (!encontrada) {
    Serial.printf("[ALERTA] La red '%s' NO aparece en 2.4 GHz! Revisa que el Hotspot esté en banda 2.4 GHz.\n", WIFI_SSID);
  }
  WiFi.scanDelete();
}

void conectarWiFi() {
  if (WiFi.status() == WL_CONNECTED) return;

  WiFi.persistent(false);
  WiFi.mode(WIFI_STA);
  WiFi.setSleepMode(WIFI_NONE_SLEEP);
  WiFi.setAutoReconnect(true);
  WiFi.disconnect();
  delay(200);

  escanearRedes24GHz();

  Serial.print("Conectando a WiFi ");
  Serial.println(WIFI_SSID);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  // Parpadeo ámbar suave mientras conecta (con timeout de diagnóstico cada 15s)
  bool toggle = false;
  int intentos = 0;
  while (WiFi.status() != WL_CONNECTED) {
    if (toggle) setAroColor(255, 140, 0, 25);
    else setAroColor(0, 0, 0, 0);
    toggle = !toggle;
    delay(400);
    Serial.print(".");
    intentos++;

    if (intentos % 25 == 0) {
      Serial.printf("\n[WIFI] Aún sin conectar (status=%d). Verifica contraseña '%s' y seguridad WPA2 (no WPA3).\n",
                    (int)WiFi.status(), WIFI_PASSWORD);
      if (intentos >= 50) {
        intentos = 0;
        WiFi.disconnect();
        delay(200);
        escanearRedes24GHz();
        WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
      }
    }
  }

  Serial.println();
  Serial.print("WiFi conectado. IP local NodeMCU: ");
  Serial.println(WiFi.localIP());
  setAroReposo();
}

void reportarEstadoBarrera(const char* estado) {
  if (WiFi.status() != WL_CONNECTED) return;

  HTTPClient http;
  String url = String(API_BASE_URL) + "/estado-barrera";
  http.begin(wifiClient, url);
  http.addHeader("Content-Type", "application/json");
  http.setTimeout(4000);

  JsonDocument doc;
  doc["id_departamento"] = ID_DEPARTAMENTO;
  doc["estado_actual"] = estado;

  String body;
  serializeJson(doc, body);

  int code = http.POST(body);
  Serial.printf("[IOT] POST /estado-barrera (%s) -> HTTP %d\n", estado, code);
  http.end();
}

void validarRfidEnAws(const String& uid) {
  if (WiFi.status() != WL_CONNECTED) {
    Serial.println("[ERROR] Sin conexión WiFi para validar RFID");
    activarAccesoDenegado();
    return;
  }

  HTTPClient http;
  String url = String(API_BASE_URL) + "/validar-rfid";
  http.begin(wifiClient, url);
  http.addHeader("Content-Type", "application/json");
  http.setTimeout(5000);

  JsonDocument reqDoc;
  reqDoc["codigo_sensor"] = uid;
  reqDoc["id_departamento"] = ID_DEPARTAMENTO;

  String body;
  serializeJson(reqDoc, body);

  Serial.print("[RFID] Enviando a AWS: ");
  Serial.println(body);

  int httpCode = http.POST(body);
  if (httpCode > 0) {
    String payload = http.getString();
    Serial.printf("[AWS] HTTP %d -> %s\n", httpCode, payload.c_str());

    JsonDocument resDoc;
    DeserializationError err = deserializeJson(resDoc, payload);
    if (!err && httpCode == 200) {
      bool permitido = resDoc["permitido"] | false;
      int duracionSeg = resDoc["duracion_apertura_seg"] | 10;
      const char* usuario = resDoc["usuario_nombre"] | "Desconocido";
      const char* motivo = resDoc["motivo"] | "";

      if (permitido) {
        Serial.printf("[ACCESO PERMITIDO] Usuario: %s\n", usuario);
        unsigned long durMs = (duracionSeg > 0 ? (unsigned long)duracionSeg : 10UL) * 1000UL;
        activarAccesoPermitido(durMs, true);
      } else {
        Serial.printf("[ACCESO DENEGADO] Motivo: %s\n", motivo);
        activarAccesoDenegado();
      }
    } else {
      Serial.println("[ERROR] Respuesta JSON inválida de AWS");
      activarAccesoDenegado();
    }
  } else {
    Serial.printf("[ERROR] Fallo HTTP validar-rfid: %s\n", http.errorToString(httpCode).c_str());
    activarAccesoDenegado();
  }

  http.end();
}

void consultarComandosDesdeApp() {
  if (WiFi.status() != WL_CONNECTED) return;

  HTTPClient http;
  String url = String(API_BASE_URL) + "/comando-barrera?id_departamento=" + String(ID_DEPARTAMENTO);
  http.begin(wifiClient, url);
  http.setTimeout(3500);

  int httpCode = http.GET();
  if (httpCode == 200) {
    String payload = http.getString();
    JsonDocument doc;
    if (deserializeJson(doc, payload) == DeserializationError::Ok) {
      String comando = doc["comando"] | "NINGUNO";
      int duracionSeg = doc["duracion_apertura_seg"] | 10;

      if (comando != "NINGUNO") {
        Serial.print("[APP -> NODEMCU] Comando recibido: ");
        Serial.println(comando);

        if (comando == "ABRIR") {
          unsigned long durMs = (duracionSeg > 0 ? (unsigned long)duracionSeg : 10UL) * 1000UL;
          activarAccesoPermitido(durMs, AUTO_CERRAR_EN_APERTURA_MANUAL);
        } else if (comando == "PERMITIR") {
          unsigned long durMs = (duracionSeg > 0 ? (unsigned long)duracionSeg : 10UL) * 1000UL;
          activarAccesoPermitido(durMs, true);
        } else if (comando == "CERRAR") {
          cerrarBarreraYReposo();
        } else if (comando == "DENEGAR") {
          activarAccesoDenegado();
        }
      }
    }
  }
  http.end();
}

String leerUidRfid() {
  if (!mfrc522.PICC_IsNewCardPresent() || !mfrc522.PICC_ReadCardSerial()) {
    return "";
  }

  String uid = "";
  for (byte i = 0; i < mfrc522.uid.size; i++) {
    if (mfrc522.uid.uidByte[i] < 0x10) uid += "0";
    uid += String(mfrc522.uid.uidByte[i], HEX);
  }
  uid.toUpperCase();

  mfrc522.PICC_HaltA();
  mfrc522.PCD_StopCrypto1();
  return uid;
}

// ==================== SETUP Y LOOP PRINCIPAL ====================
void setup() {
  Serial.begin(115200);
  delay(200);
  Serial.println("\n=== Iniciando ControlAccesoIoT NodeMCU V3 ===");

  // 1. Inicializar Aro LED
  aroLed.begin();
  aroLed.clear();
  aroLed.show();

  // 2. Inicializar Servo y hacer breve barrido de prueba al arrancar
  barreraServo.attach(SERVO_PIN, 500, 2400);
  barreraServo.write(45);
  delay(400);
  moverBarrera(false);
  delay(300);

  // 3. Inicializar SPI y Lector RFID MFRC522 con diagnóstico
  SPI.begin();
  mfrc522.PCD_Init();
  delay(50);
  mfrc522.PCD_SetAntennaGain(mfrc522.RxGain_max);

  byte rfidVersion = mfrc522.PCD_ReadRegister(MFRC522::VersionReg);
  Serial.printf("[RFID] VersionReg = 0x%02X ", rfidVersion);
  if (rfidVersion == 0x00 || rfidVersion == 0xFF) {
    Serial.println("(NO DETECTADO: revisa pines SPI D5/D6/D7/D2/D0 y alimentación 3.3V)");
  } else {
    Serial.println("(OK! MFRC522 detectado. Acerca una tarjeta/llavero para leer su UID)");
  }

  // 4. Conectar WiFi y sincronizar estado inicial con AWS
  conectarWiFi();
  reportarEstadoBarrera("CERRADA");
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    conectarWiFi();
  }

  unsigned long ahora = millis();

  // 1. Temporizador de cierre automático a los 10 segundos
  if (barreraAbierta && autoCierreActivo && (ahora - momentoAperturaMs >= duracionAperturaActualMs)) {
    Serial.println("[TIMER] 10s cumplidos -> Bajando barrera automáticamente");
    cerrarBarreraYReposo();
    reportarEstadoBarrera("CERRADA");
  }

  // 2. Temporizador para apagar alerta roja tras denegar acceso
  if (alertaRojaActiva && (ahora - momentoAlertaRojaMs >= TIEMPO_LED_ROJO_MS)) {
    alertaRojaActiva = false;
    if (!barreraAbierta) {
      setAroReposo();
    }
  }

  // 3. Lectura del lector RFID con debounce
  String uid = leerUidRfid();
  if (uid.length() > 0) {
    bool mismoUidReciente = (uid == ultimoUidLeido) && (ahora - ultimaLecturaRfidMs < DEBOUNCE_RFID_MS);
    if (!mismoUidReciente) {
      ultimoUidLeido = uid;
      ultimaLecturaRfidMs = ahora;
      Serial.print("[RFID] UID detectado: ");
      Serial.println(uid);
      validarRfidEnAws(uid);
    }
  }

  // 4. Polling de comandos remotos enviados desde la App Android
  if (ahora - ultimoPollingMs >= INTERVALO_POLLING_MS) {
    ultimoPollingMs = ahora;
    consultarComandosDesdeApp();
  }
}
