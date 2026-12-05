package com.educapro.ms_pagos;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pago de una matricula.
 * Estados: PAGADO (tarjeta, debito, credito, transferencia), PENDIENTE (efectivo en sucursal),
 * REEMBOLSADO (se devolvio dinero) y ANULADO (se anulo sin haber pagado).
 */
@Entity
@Table(name = "pagos")
@Data
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long idPago;

    @Column(name = "id_inscripcion", nullable = false)
    private Long idInscripcion;

    @Column(name = "id_estudiante", nullable = false)
    private Long idEstudiante;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "metodo_pago", length = 30)
    private String metodoPago;

    private Integer cuotas;

    @Column(name = "valor_cuota", precision = 10, scale = 2)
    private BigDecimal valorCuota;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "monto_reembolsado", precision = 10, scale = 2)
    private BigDecimal montoReembolsado;

    @Column(name = "fecha_pago", insertable = false, updatable = false)
    private LocalDateTime fechaPago;

    @Column(name = "fecha_confirmacion")
    private LocalDateTime fechaConfirmacion;
}
