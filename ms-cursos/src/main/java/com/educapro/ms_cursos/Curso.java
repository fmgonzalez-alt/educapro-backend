package com.educapro.ms_cursos;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "cursos")
@Data
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_curso")
    private Long idCurso;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    /** Area academica: Tecnologia, Diseno, Marketing, Oficios Tecnicos, Administracion. */
    @Column(length = 50)
    private String area;

    @Column(name = "duracion_horas")
    private Integer duracionHoras;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "cupo_maximo", nullable = false)
    private Integer cupoMaximo;

    @Column(name = "id_docente")
    private Long idDocente;

    /** 1 = Activo (abierto a matricula), 0 = Inactivo. */
    @Column(name = "id_estado", nullable = false)
    private Integer idEstado = 1;
}