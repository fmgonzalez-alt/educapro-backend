package com.educapro.ms_auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;

/**
 * Credenciales de acceso. ms-auth solo lee la tabla usuarios para validar email + contrasena
 * (los datos personales y el CRUD los administra ms-usuarios).
 */
@Entity
@Table(name = "usuarios")
@Data
public class Credencial {

    @Id
    @Column(name = "id_usuario")
    private Long idUsuario;

    @Column(nullable = false)
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String rol;

    private String nombre;
    private String apellido;
    private String rut;

    @Column(name = "id_estado")
    private Integer idEstado;
}
