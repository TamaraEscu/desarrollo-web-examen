-- =========================================================================
-- Script 01: Preparacion de base de datos MySQL 8+ para Albumes y Laminas
-- Ejecutar antes de levantar la aplicacion con perfil por defecto (MySQL).
-- Nota: Hibernate (ddl-auto=update) mantiene sincronizado este mismo esquema.
-- =========================================================================

CREATE DATABASE IF NOT EXISTS albumes_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE albumes_db;

CREATE TABLE IF NOT EXISTS albumes (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    nombre            VARCHAR(100) NOT NULL,
    descripcion       VARCHAR(255) NULL,
    editorial         VARCHAR(80)  NULL,
    imagen_url        VARCHAR(500) NULL,
    fecha_lanzamiento DATE         NOT NULL,
    total_laminas     INT          NOT NULL,
    creado_en         DATETIME(6)  NOT NULL,
    actualizado_en    DATETIME(6)  NOT NULL,
    CONSTRAINT pk_albumes PRIMARY KEY (id),
    CONSTRAINT uk_album_nombre UNIQUE (nombre),
    CONSTRAINT chk_album_total_laminas CHECK (total_laminas >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS laminas (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    numero         INT          NOT NULL,
    nombre         VARCHAR(120) NOT NULL,
    tipo           VARCHAR(30)  NOT NULL,
    foto_url       VARCHAR(500) NULL,
    cantidad       INT          NOT NULL,
    album_id       BIGINT       NOT NULL,
    creado_en      DATETIME(6)  NOT NULL,
    actualizado_en DATETIME(6)  NOT NULL,
    CONSTRAINT pk_laminas PRIMARY KEY (id),
    CONSTRAINT uk_lamina_album_numero UNIQUE (album_id, numero),
    CONSTRAINT fk_lamina_album FOREIGN KEY (album_id) REFERENCES albumes (id),
    CONSTRAINT chk_lamina_numero CHECK (numero >= 1),
    CONSTRAINT chk_lamina_cantidad CHECK (cantidad >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sin claves foráneas para preservar la trazabilidad tras un borrado.
CREATE TABLE IF NOT EXISTS auditoria (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entidad VARCHAR(12) NOT NULL,
    registro_id BIGINT NOT NULL,
    album_id BIGINT NOT NULL,
    operacion VARCHAR(12) NOT NULL,
    anterior TEXT,
    nuevo TEXT,
    fecha DATETIME(6) NOT NULL,
    INDEX idx_auditoria_album (album_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
