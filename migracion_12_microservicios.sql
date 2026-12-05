-- =====================================================================
-- EducaPro - Migracion a 12 microservicios (se puede ejecutar varias veces)
-- Crea las tablas de ms-pagos, ms-devoluciones y ms-recuperaciones y copia
-- en ellas los datos que ya existian en la tabla inscripciones.
-- =====================================================================
USE educapro_db;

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

-- Un pago por cada matricula que aun no tenga pago registrado
INSERT INTO pagos (id_inscripcion, id_estudiante, monto, metodo_pago, cuotas, valor_cuota, estado, monto_reembolsado, fecha_pago, fecha_confirmacion)
SELECT i.id_inscripcion, i.id_estudiante, IFNULL(i.monto_pagado, 0), i.metodo_pago,
       IFNULL(CAST(NULLIF(REGEXP_SUBSTR(IFNULL(i.metodo_pago, ''), '[0-9]+'), '') AS UNSIGNED), 1),
       ROUND(IFNULL(i.monto_pagado, 0) / IFNULL(CAST(NULLIF(REGEXP_SUBSTR(IFNULL(i.metodo_pago, ''), '[0-9]+'), '') AS UNSIGNED), 1), 0),
       CASE
         WHEN i.id_estado = 6 AND IFNULL(i.monto_reembolsado, 0) > 0 THEN 'REEMBOLSADO'
         WHEN i.id_estado = 6 THEN 'ANULADO'
         WHEN i.metodo_pago LIKE 'Efectivo%' THEN 'PENDIENTE'
         ELSE 'PAGADO'
       END,
       IFNULL(i.monto_reembolsado, 0), i.fecha_inscripcion,
       CASE WHEN i.metodo_pago LIKE 'Efectivo%' THEN NULL ELSE i.fecha_inscripcion END
FROM inscripciones i
WHERE NOT EXISTS (SELECT 1 FROM pagos p WHERE p.id_inscripcion = i.id_inscripcion);

-- Una devolucion por cada matricula anulada
INSERT INTO devoluciones (id_inscripcion, id_estudiante, monto_pagado, porcentaje, monto_reembolsado, motivo, fecha_devolucion)
SELECT i.id_inscripcion, i.id_estudiante, i.monto_pagado,
       CASE WHEN IFNULL(i.monto_pagado, 0) = 0 THEN 0 ELSE ROUND(IFNULL(i.monto_reembolsado, 0) * 100 / i.monto_pagado) END,
       IFNULL(i.monto_reembolsado, 0), IFNULL(i.motivo_anulacion, 'Sin motivo registrado'), IFNULL(i.fecha_anulacion, NOW())
FROM inscripciones i
WHERE i.id_estado = 6 AND NOT EXISTS (SELECT 1 FROM devoluciones d WHERE d.id_inscripcion = i.id_inscripcion);

-- Una solicitud PENDIENTE por cada recuperacion que estaba marcada en la matricula
INSERT INTO recuperaciones (id_inscripcion, id_estudiante, motivo, estado, fecha_solicitud)
SELECT i.id_inscripcion, i.id_estudiante, IFNULL(i.motivo_recuperacion, 'Sin motivo registrado'), 'PENDIENTE',
       IFNULL(i.fecha_solicitud_recuperacion, NOW())
FROM inscripciones i
WHERE i.recuperacion_solicitada = TRUE
  AND NOT EXISTS (SELECT 1 FROM recuperaciones r WHERE r.id_inscripcion = i.id_inscripcion AND r.estado = 'PENDIENTE');

SELECT 'Migracion lista' AS resultado,
       (SELECT COUNT(*) FROM pagos) AS pagos,
       (SELECT COUNT(*) FROM devoluciones) AS devoluciones,
       (SELECT COUNT(*) FROM recuperaciones) AS recuperaciones;
