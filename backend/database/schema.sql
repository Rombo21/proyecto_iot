-- Esquema de Base de Datos: ControlAccesoIoT
-- Compatible con MySQL 8.0+ / MariaDB

CREATE DATABASE IF NOT EXISTS control_acceso_iot
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE control_acceso_iot;

-- 1. DEPARTAMENTOS
CREATE TABLE IF NOT EXISTS DEPARTAMENTOS (
  id_departamento INT AUTO_INCREMENT PRIMARY KEY,
  numero VARCHAR(20) NOT NULL,
  torre VARCHAR(50) NOT NULL,
  otros_datos VARCHAR(255) NULL,
  creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. USUARIOS (1 ADMIN por departamento, múltiples OPERADOR, y SUPER_ADMIN global)
CREATE TABLE IF NOT EXISTS USUARIOS (
  id_usuario INT AUTO_INCREMENT PRIMARY KEY,
  id_departamento INT NULL,
  nombre VARCHAR(100) NOT NULL,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  rol ENUM('SUPER_ADMIN', 'ADMIN', 'OPERADOR') NOT NULL DEFAULT 'OPERADOR',
  estado ENUM('ACTIVO', 'INACTIVO', 'BLOQUEADO') NOT NULL DEFAULT 'ACTIVO',
  otros_datos VARCHAR(255) NULL,
  creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_usuarios_depto
    FOREIGN KEY (id_departamento) REFERENCES DEPARTAMENTOS(id_departamento)
    ON DELETE SET NULL
) ENGINE=InnoDB;

-- 3. SENSORES (Tarjetas y Llaveros RFID)
CREATE TABLE IF NOT EXISTS SENSORES (
  id_sensor INT AUTO_INCREMENT PRIMARY KEY,
  codigo_sensor VARCHAR(64) NOT NULL UNIQUE,
  estado ENUM('ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO') NOT NULL DEFAULT 'ACTIVO',
  id_departamento INT NOT NULL,
  id_usuario INT NULL,
  tipo ENUM('LLAVERO', 'TARJETA') NOT NULL DEFAULT 'TARJETA',
  fecha_alta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_baja DATETIME NULL,
  CONSTRAINT fk_sensores_depto
    FOREIGN KEY (id_departamento) REFERENCES DEPARTAMENTOS(id_departamento)
    ON DELETE CASCADE,
  CONSTRAINT fk_sensores_usuario
    FOREIGN KEY (id_usuario) REFERENCES USUARIOS(id_usuario)
    ON DELETE SET NULL
) ENGINE=InnoDB;

-- 4. EVENTOS_ACCESO (id_sensor permite NULL para aperturas/cierres manuales desde App)
CREATE TABLE IF NOT EXISTS EVENTOS_ACCESO (
  id_evento INT AUTO_INCREMENT PRIMARY KEY,
  id_departamento INT NOT NULL,
  id_sensor INT NULL,
  id_usuario INT NULL,
  tipo_evento ENUM(
    'ACCESO_VALIDO',
    'ACCESO_RECHAZADO',
    'APERTURA_MANUAL (APP)',
    'CIERRE_MANUAL (APP)'
  ) NOT NULL,
  fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  resultado ENUM('PERMITIDO', 'DENEGADO') NOT NULL,
  detalle VARCHAR(255) NULL,
  CONSTRAINT fk_eventos_depto
    FOREIGN KEY (id_departamento) REFERENCES DEPARTAMENTOS(id_departamento)
    ON DELETE CASCADE,
  CONSTRAINT fk_eventos_sensor
    FOREIGN KEY (id_sensor) REFERENCES SENSORES(id_sensor)
    ON DELETE SET NULL,
  CONSTRAINT fk_eventos_usuario
    FOREIGN KEY (id_usuario) REFERENCES USUARIOS(id_usuario)
    ON DELETE SET NULL,
  INDEX idx_eventos_depto_fecha (id_departamento, fecha_hora DESC)
) ENGINE=InnoDB;

-- 5. ESTADO_BARRERA (sincroniza App <-> AWS <-> NodeMCU)
CREATE TABLE IF NOT EXISTS ESTADO_BARRERA (
  id_departamento INT PRIMARY KEY,
  estado_actual ENUM('ABIERTA', 'CERRADA') NOT NULL DEFAULT 'CERRADA',
  comando_pendiente ENUM('NINGUNO', 'ABRIR', 'CERRAR', 'PERMITIR', 'DENEGAR') NOT NULL DEFAULT 'NINGUNO',
  actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_barrera_depto
    FOREIGN KEY (id_departamento) REFERENCES DEPARTAMENTOS(id_departamento)
    ON DELETE CASCADE
) ENGINE=InnoDB;

-- Datos iniciales de prueba (cambiar contraseñas en producción)
INSERT INTO DEPARTAMENTOS (id_departamento, numero, torre, otros_datos)
VALUES (1, '402', 'Torre A', 'Condominio Demo IoT')
ON DUPLICATE KEY UPDATE numero = VALUES(numero);

INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente)
VALUES (1, 'CERRADA', 'NINGUNO')
ON DUPLICATE KEY UPDATE estado_actual = VALUES(estado_actual);
