package com.educapro.ms_matriculas;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Matricula de un estudiante en un curso (equivale a la "venta" del sistema).
 * Estados: 1 Matriculado, 2 En curso, 3 Aprobado, 4 Reprobado, 5 Certificado, 6 Anulado.
 */
@Entity
@Table(name = "inscripciones")
@Data
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inscripcion")
    private Long idInscripcion;

    @Column(name = "id_estudiante", nullable = false)
    private Long idEstudiante;

    @Column(name = "id_curso", nullable = false)
    private Long idCurso;

    @Column(name = "fecha_inscripcion", insertable = false, updatable = false)
    private LocalDateTime fechaInscripcion;

    // Sin valores por defecto: un PUT parcial (por ejemplo solo { idEstado }) no debe pisar los demas campos.
    // Los valores iniciales los fija crearInscripcion().

    /** Lo fija el backend con el precio vigente del curso (el cliente no lo decide). */
    @Column(name = "monto_pagado", precision = 10, scale = 2)
    private BigDecimal montoPagado;

    @Column(name = "metodo_pago", length = 30)
    private String metodoPago;

    @Column(name = "id_estado", nullable = false)
    private Integer idEstado;

    // ---- Anulacion / devolucion ----
    @Column(name = "monto_reembolsado", precision = 10, scale = 2)
    private BigDecimal montoReembolsado;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    // ---- Solicitud de recuperacion (estudiante Reprobado) ----
    @Column(name = "recuperacion_solicitada")
    private Boolean recuperacionSolicitada;

    @Column(name = "motivo_recuperacion", length = 255)
    private String motivoRecuperacion;

    @Column(name = "fecha_solicitud_recuperacion")
    private LocalDateTime fechaSolicitudRecuperacion;
}
