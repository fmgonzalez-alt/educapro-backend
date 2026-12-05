package com.educapro.ms_usuarios;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    List<Usuario> findByRol(String rol);
    boolean existsByEmail(String email);
    boolean existsByRut(String rut);
}
