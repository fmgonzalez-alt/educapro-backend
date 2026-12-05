package com.educapro.ms_calificaciones;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "calificaciones")
@Data
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_calificacion")
    private Long idCalificacion;

    @Column(name = "id_inscripcion", nullable = false)
    private Long idInscripcion;

    @Column(name = "nota_1", precision = 3, scale = 1)
    private BigDecimal nota1;

    @Column(name = "nota_2", precision = 3, scale = 1)
    private BigDecimal nota2;

    @Column(name = "nota_3", precision = 3, scale = 1)
    private BigDecimal nota3;

    @Column(name = "promedio_final", precision = 3, scale = 1)
    private BigDecimal promedioFinal;

    @Column(name = "id_estado")
    private Integer idEstado;
}