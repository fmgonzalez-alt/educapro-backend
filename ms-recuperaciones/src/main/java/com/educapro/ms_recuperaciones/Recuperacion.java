package com.educapro.ms_recuperaciones;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/** Solicitud de recuperacion de un curso reprobado. Estados: PENDIENTE, APROBADA, RECHAZADA. */
@Entity
@Table(name = "recuperaciones")
@Data
public class Recuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recuperacion")
    private Long idRecuperacion;

    @Column(name = "id_inscripcion", nullable = false)
    private Long idInscripcion;

    @Column(name = "id_estudiante", nullable = false)
    private Long idEstudiante;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(length = 255)
    private String observacion;

    @Column(name = "fecha_solicitud", insertable = false, updatable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;
}
