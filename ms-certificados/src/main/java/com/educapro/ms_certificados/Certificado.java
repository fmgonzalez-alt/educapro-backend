package com.educapro.ms_certificados;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "certificados")
@Data
public class Certificado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_certificado")
    private Long idCertificado;

    @Column(name = "codigo_verificacion", nullable = false, unique = true)
    private String codigoVerificacion;

    @Column(name = "id_inscripcion", nullable = false)
    private Long idInscripcion;

    @Column(name = "fecha_emision", insertable = false, updatable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "id_estado")
    private Integer idEstado;
}