# Contexto del Proyecto — ControlAccesoIoT

Sistema integral de **Control de Acceso IoT para Condominio** desarrollado para la asignatura **Aplicaciones Móviles para IoT (TI2042)** (INACAP Sede La Serena, Docente: Jorge Luis Cortés Gallardo, Evaluaciones Sumativas N°3 [35%] y N°4 [25%]).

## Resumen Ejecutivo
- **Objetivo:** Diseñar e implementar un sistema de control de acceso basado en **RFID**, microcontrolador **NodeMCU V3 (ESP8266)**, nube **AWS** (API + Base de Datos) y **Aplicación Móvil Android** que supervise y gestione accesos en tiempo real.
- **Restricción crítica de entrega:**
  - La entrega es **integral y obligatoria** (App Android + AWS + Prototipo NodeMCU V3 funcionando en conjunto; no se evalúan entregas parciales).
  - La App debe ejecutarse y entregarse funcionando en un **Smartphone físico real** (no en emulador).
  - Puntaje total: **130 puntos** (nota 4.0 con **77 puntos**, 60%).

## Arquitectura General del Sistema

```text
[App Android (Smartphone)] <---> [API REST en AWS (EC2)] <---> [Base de Datos en AWS]
                                          ^
                                          | (HTTP / Polling / MQTT)
                                          v
                           [NodeMCU V3 (ESP8266 + WiFi)]
                       (Lector RFID + Aro LED 12 + Servo Motor)
```

## Stack del Proyecto Android Actual
Configurado en Android Studio bajo `d:\Android\Proyectos\ControlAccesoIoT`:
- **Lenguaje:** Kotlin (`2.2.10`)
- **UI:** Jetpack Compose + Material 3 (`compose-bom: 2026.02.01`)
- **Package / Namespace:** `com.example.controlaccesoiot`
- **Gradle:** Kotlin DSL (`build.gradle.kts`) con Version Catalog (`gradle/libs.versions.toml`, AGP `9.4.1`)
- **SDK:** `minSdk = 24` (Android 7.0), `compileSdk = 37`, `targetSdk = 37`

## Documentos en esta carpeta
- [requerimientos.md](./requerimientos.md): Requerimientos funcionales, técnicos, de hardware y rúbrica completa (130 pts) extraídos de `Prueba_Aplicaciones_Moviles_Tercera_Cuarta_Evaluación.pdf`.
- [modelo-datos-y-api.md](./modelo-datos-y-api.md): Esquema relacional sugerido, normalizaciones necesarias y contrato de endpoints REST entre App, AWS y NodeMCU.
- [plan-implementacion.md](./plan-implementacion.md): Plan de implementación en 6 fases adaptado a **Kotlin + Jetpack Compose**, estructura de paquetes y checklist de pruebas en smartphone físico.
