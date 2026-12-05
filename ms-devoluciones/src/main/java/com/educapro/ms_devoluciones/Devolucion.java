package com.educapro.ms_devoluciones;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Devolucion (anulacion de una matricula con reembolso). */
@Entity
@Table(name = "devoluciones")
@Data
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_devolucion")
    private Long idDevolucion;

    @Column(name = "id_inscripcion", nullable = false)
    private Long idInscripcion;

    @Column(name = "id_estudiante", nullable = false)
    private Long idEstudiante;

    @Column(name = "monto_pagado", precision = 10, scale = 2)
    private BigDecimal montoPagado;

    /** 100 si la matricula aun no empezaba, 50 si ya estaba en curso, 0 si el pago estaba pendiente. */
    private Integer porcentaje;

    @Column(name = "monto_reembolsado", precision = 10, scale = 2)
    private BigDecimal montoReembolsado;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(name = "fecha_devolucion", insertable = false, updatable = false)
    private LocalDateTime fechaDevolucion;
}
