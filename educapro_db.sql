-- =====================================================================
-- EducaPro - Script de base de datos (MySQL 8) - Version Examen (EFT)
-- Instalacion NUEVA: crea la base, las tablas y carga los datos del caso.
-- Si ya tienes la base creada, ejecuta en su lugar: migracion_12_microservicios.sql
-- Todos los microservicios usan la misma instancia MySQL, pero cada uno
-- es dueno SOLO de sus tablas (indicado en cada bloque).
-- =====================================================================
CREATE DATABASE IF NOT EXISTS educapro_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE educapro_db;

-- ---------- ms-usuarios (ms-auth solo lee email, password, rol y estado) ----------
CREATE TABLE IF NOT EXISTS usuarios (
  id_usuario     BIGINT AUTO_INCREMENT PRIMARY KEY,
  rut            VARCHAR(15)  NOT NULL UNIQUE,
  nombre         VARCHAR(100) NOT NULL,
  apellido       VARCHAR(100) NOT NULL,
  email          VARCHAR(120) NOT NULL UNIQUE,
  password       VARCHAR(255) NOT NULL,           -- hash BCrypt
  rol            VARCHAR(20)  NOT NULL,           -- ADMIN | DOCENTE | ESTUDIANTE
  id_estado      INT NOT NULL DEFAULT 1,          -- 1 activo, 0 inactivo
  fecha_creacion DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ---------- ms-cursos ----------
CREATE TABLE IF NOT EXISTS cursos (
  id_curso       BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo         VARCHAR(20)  NOT NULL UNIQUE,
  nombre         VARCHAR(150) NOT NULL,
  descripcion    TEXT,
  area           VARCHAR(50),
  duracion_horas INT,
  precio         DECIMAL(10,2) NOT NULL,
  cupo_maximo    INT NOT NULL,
  id_docente     BIGINT,
  id_estado      INT NOT NULL DEFAULT 1           -- 1 activo, 0 inactivo
);

-- ---------- ms-matriculas ----------
CREATE TABLE IF NOT EXISTS estados_academicos (
  id_estado   INT PRIMARY KEY,
  codigo      VARCHAR(10) NOT NULL,
  nombre      VARCHAR(30) NOT NULL,
  descripcion VARCHAR(150)
);

CREATE TABLE IF NOT EXISTS inscripciones (
  id_inscripcion    BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_estudiante     BIGINT NOT NULL,
  id_curso          BIGINT NOT NULL,
  fecha_inscripcion DATETIME DEFAULT CURRENT_TIMESTAMP,
  monto_pagado      DECIMAL(10,2) DEFAULT 0,
  metodo_pago       VARCHAR(30),
  id_estado         INT NOT NULL DEFAULT 1,       -- ver estados_academicos
  monto_reembolsado DECIMAL(10,2) DEFAULT 0,
  motivo_anulacion  VARCHAR(255),
  fecha_anulacion   DATETIME,
  recuperacion_solicitada      BOOLEAN DEFAULT FALSE,
  motivo_recuperacion          VARCHAR(255),
  fecha_solicitud_recuperacion DATETIME
);

-- ---------- ms-calificaciones ----------
CREATE TABLE IF NOT EXISTS calificaciones (
  id_calificacion BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion  BIGINT NOT NULL,
  nota_1 DECIMAL(3,1), nota_2 DECIMAL(3,1), nota_3 DECIMAL(3,1),
  promedio_final DECIMAL(3,1),
  id_estado INT
);

-- ---------- ms-asistencia ----------
CREATE TABLE IF NOT EXISTS asistencia (
  id_asistencia  BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion BIGINT NOT NULL,
  fecha          DATE NOT NULL,
  presente       BOOLEAN NOT NULL DEFAULT TRUE
);

-- ---------- ms-certificados ----------
CREATE TABLE IF NOT EXISTS certificados (
  id_certificado      BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo_verificacion VARCHAR(255) NOT NULL UNIQUE,
  id_inscripcion      BIGINT NOT NULL,
  fecha_emision       DATETIME DEFAULT CURRENT_TIMESTAMP,
  id_estado           INT
);

-- ---------- ms-pagos ----------
CREATE TABLE IF NOT EXISTS pagos (
  id_pago            BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion     BIGINT NOT NULL,
  id_estudiante      BIGINT NOT NULL,
  monto              DECIMAL(10,2) NOT NULL,
  metodo_pago        VARCHAR(30),
  cuotas             INT DEFAULT 1,
  valor_cuota        DECIMAL(10,2),
  estado             VARCHAR(20) NOT NULL,        -- PAGADO | PENDIENTE | REEMBOLSADO | ANULADO
  monto_reembolsado  DECIMAL(10,2) DEFAULT 0,
  fecha_pago         DATETIME DEFAULT CURRENT_TIMESTAMP,
  fecha_confirmacion DATETIME
);

-- ---------- ms-devoluciones ----------
CREATE TABLE IF NOT EXISTS devoluciones (
  id_devolucion     BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion    BIGINT NOT NULL,
  id_estudiante     BIGINT NOT NULL,
  monto_pagado      DECIMAL(10,2),
  porcentaje        INT,                          -- 100, 50 o 0
  monto_reembolsado DECIMAL(10,2),
  motivo            VARCHAR(255) NOT NULL,
  fecha_devolucion  DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ---------- ms-recuperaciones ----------
CREATE TABLE IF NOT EXISTS recuperaciones (
  id_recuperacion  BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_inscripcion   BIGINT NOT NULL,
  id_estudiante    BIGINT NOT NULL,
  motivo           VARCHAR(255) NOT NULL,
  estado           VARCHAR(20) NOT NULL,          -- PENDIENTE | APROBADA | RECHAZADA
  observacion      VARCHAR(255),
  fecha_solicitud  DATETIME DEFAULT CURRENT_TIMESTAMP,
  fecha_resolucion DATETIME
);

-- =====================================================================
-- DATOS INICIALES (del documento del caso EducaPro)
-- INSERT IGNORE: si el dato ya existe (mismo email / codigo) no se duplica.
-- Las contrasenas se cargan en texto plano y ms-auth las cifra con
-- BCrypt automaticamente en el PRIMER inicio de sesion de cada usuario.
-- =====================================================================
INSERT IGNORE INTO estados_academicos (id_estado, codigo, nombre, descripcion) VALUES
 (1, 'EST001', 'Matriculado', 'El estudiante esta inscrito en el curso.'),
 (2, 'EST002', 'En curso',    'El estudiante esta cursando el curso.'),
 (3, 'EST003', 'Aprobado',    'El estudiante ha aprobado el curso.'),
 (4, 'EST004', 'Reprobado',   'El estudiante ha reprobado el curso.'),
 (5, 'EST005', 'Certificado', 'El estudiante ha obtenido su certificado.'),
 (6, 'EST006', 'Anulado',     'Matricula anulada con devolucion del pago.');

INSERT IGNORE INTO usuarios (rut, nombre, apellido, email, password, rol, id_estado) VALUES
 ('11111111-1', 'Administrador', 'EducaPro',  'admin@educapro.cl',          'Admin2026',   'ADMIN',      1),
 ('12345678-5', 'Juan',          'López',     'jlopez@educapro.cl',     'Docente2026', 'DOCENTE',    1),
 ('13456789-9', 'María',         'González',  'mgonzalez@educapro.cl', 'Docente2026', 'DOCENTE',    1),
 ('14567890-0', 'Carlos',        'Soto',      'csoto@educapro.cl',    'Docente2026', 'DOCENTE',    1),
 ('15678901-1', 'Luis',          'Pérez',     'lperez@educapro.cl',     'Docente2026', 'DOCENTE',    1),
 ('16789012-1', 'Ana',           'Rodríguez', 'arodriguez@educapro.cl',  'Docente2026', 'DOCENTE',    1),
 ('19011022-2', 'Estudiante',    'Demo',      'estudiante@gmail.com',       'Alumno2026',  'ESTUDIANTE', 1);

INSERT IGNORE INTO cursos (codigo, nombre, descripcion, area, duracion_horas, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS001', 'Fundamentos de Programación', 'Lógica, algoritmos y primeros programas.', 'Tecnología', 40, 250000, 25, id_usuario, 1 FROM usuarios WHERE email = 'jlopez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, area, duracion_horas, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS002', 'Diseño Gráfico Digital', 'Herramientas de diseño, composición y color.', 'Diseño', 35, 220000, 20, id_usuario, 1 FROM usuarios WHERE email = 'mgonzalez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, area, duracion_horas, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS003', 'Marketing Digital', 'Redes sociales, SEO y campañas pagadas.', 'Marketing', 30, 200000, 25, id_usuario, 1 FROM usuarios WHERE email = 'csoto@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, area, duracion_horas, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS004', 'Electrónica Básica', 'Circuitos, mediciones y componentes.', 'Oficios Técnicos', 45, 280000, 15, id_usuario, 1 FROM usuarios WHERE email = 'lperez@educapro.cl';
INSERT IGNORE INTO cursos (codigo, nombre, descripcion, area, duracion_horas, precio, cupo_maximo, id_docente, id_estado)
SELECT 'CRS005', 'Gestión de Proyectos', 'Planificación, riesgos y control de proyectos.', 'Administración', 35, 230000, 20, id_usuario, 1 FROM usuarios WHERE email = 'arodriguez@educapro.cl';
