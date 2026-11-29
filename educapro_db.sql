-- EducaPro: script de base de datos (MySQL 8). Coherente con las entidades JPA de los 3 microservicios.
CREATE DATABASE IF NOT EXISTS educapro_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE educapro_db;

CREATE TABLE IF NOT EXISTS usuarios (
  id_usuario     BIGINT AUTO_INCREMENT PRIMARY KEY,
  rut            VARCHAR(15)  NOT NULL UNIQUE,
  nombre         VARCHAR(100) NOT NULL,
  apellido       VARCHAR(100) NOT NULL,
  email          VARCHAR(120) NOT NULL UNIQUE,
  password       VARCHAR(255) NOT NULL,           -- hash BCrypt (60 caracteres)
  rol            VARCHAR(20)  NOT NULL,           -- ADMIN | DOCENTE | ESTUDIANTE
  id_estado      INT NOT NULL DEFAULT 1,
  fecha_creacion DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cursos (
  id_curso    BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo      VARCHAR(20)  NOT NULL UNIQUE,
  nombre      VARCHAR(150) NOT NULL,
  descripcion TEXT,
  precio      DECIMAL(10,2) NOT NULL,
  cupo_maximo INT NOT NULL,
  id_docente  BIGINT,
  id_estado   INT NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS inscripciones (
  id_inscripcion    BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_estudiante     BIGINT NOT NULL,
  id_curso          BIGINT NOT NULL,
  fecha_inscripcion DATETIME DEFAULT CURRENT_TIMESTAMP,
  monto_pagado      DECIMAL(10,2) DEFAULT 0,
  id_estado         INT NOT NULL DEFAULT 1        -- 1 Matriculado, 2 En curso, 3 Aprobado, 4 Reprobado, 5 Certificado
);

CREATE TABLE IF NOT EXISTS calificaciones (
  id_calificacion BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion  BIGINT NOT NULL,
  nota_1 DECIMAL(3,1), nota_2 DECIMAL(3,1), nota_3 DECIMAL(3,1),
  promedio_final DECIMAL(3,1),
  id_estado INT
);

CREATE TABLE IF NOT EXISTS asistencia (
  id_asistencia  BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion BIGINT NOT NULL,
  fecha          DATE NOT NULL,
  presente       BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS certificados (
  id_certificado      BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo_verificacion VARCHAR(255) NOT NULL UNIQUE,
  id_inscripcion      BIGINT NOT NULL,
  fecha_emision       DATETIME DEFAULT CURRENT_TIMESTAMP,
  id_estado           INT
);

-- Si ya tenías la tabla usuarios con otra longitud, ejecuta solo esto:
-- ALTER TABLE usuarios MODIFY password VARCHAR(255) NOT NULL;

-- =====================================================================
-- DATOS INICIALES (seed) — catálogo del caso EducaPro
-- Contraseñas en texto plano a propósito: UsuarioService.login() las
-- valida y las reemplaza por su hash BCrypt en el primer inicio de sesión.
--   ADMIN       admin@educapro.cl       / Admin123!
--   DOCENTES    <correo>@educapro.cl    / Docente123!
--   ESTUDIANTE  estudiante@educapro.cl  / Estudiante123!
-- INSERT IGNORE: se puede ejecutar varias veces sin duplicar datos.
-- =====================================================================

INSERT IGNORE INTO usuarios (rut, nombre, apellido, email, password, rol, id_estado) VALUES
  ('11111111-1', 'Admin',  'EducaPro',  'admin@educapro.cl',       'Admin123!',      'ADMIN',      1),
  ('12345678-5', 'Juan',   'López',     'jlopez@educapro.cl',      'Docente123!',    'DOCENTE',    1),
  ('13456789-2', 'María',  'González',  'mgonzalez@educapro.cl',   'Docente123!',    'DOCENTE',    1),
  ('14567890-K', 'Carlos', 'Soto',      'csoto@educapro.cl',       'Docente123!',    'DOCENTE',    1),
  ('15678901-7', 'Luis',   'Pérez',     'lperez@educapro.cl',      'Docente123!',    'DOCENTE',    1),
  ('16789012-3', 'Ana',    'Rodríguez', 'arodriguez@educapro.cl',  'Docente123!',    'DOCENTE',    1),
  ('20123456-1', 'Camila', 'Muñoz',     'estudiante@educapro.cl',  'Estudiante123!', 'ESTUDIANTE', 1);

INSERT IGNORE INTO cursos (codigo, nombre, descripcion, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS001', 'Fundamentos de Programación', 'Tecnología | 40 horas | Prof. Juan López',        250000, 25, id_usuario, 1 FROM usuarios WHERE email = 'jlopez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS002', 'Diseño Gráfico Digital',      'Diseño | 35 horas | Prof. María González',        220000, 20, id_usuario, 1 FROM usuarios WHERE email = 'mgonzalez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS003', 'Marketing Digital',           'Marketing | 30 horas | Prof. Carlos Soto',        200000, 25, id_usuario, 1 FROM usuarios WHERE email = 'csoto@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS004', 'Electrónica Básica',          'Oficios Técnicos | 45 horas | Prof. Luis Pérez',  280000, 15, id_usuario, 1 FROM usuarios WHERE email = 'lperez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS005', 'Gestión de Proyectos',        'Administración | 35 horas | Prof. Ana Rodríguez', 230000, 20, id_usuario, 1 FROM usuarios WHERE email = 'arodriguez@educapro.cl';
