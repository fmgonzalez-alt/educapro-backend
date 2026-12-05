package com.educapro.ms_auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private CredencialRepository repository;
    @Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @InjectMocks private AuthService service;

    private Credencial usuario(String password, int estado) {
        Credencial c = new Credencial();
        c.setIdUsuario(1L); c.setEmail("ana@educapro.cl"); c.setPassword(password); c.setRol("ESTUDIANTE"); c.setIdEstado(estado);
        return c;
    }

    @Test
    void loginCorrectoConBcrypt() {
        Credencial u = usuario(passwordEncoder.encode("clave123"), 1);
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "clave123").isPresent());
    }

    @Test
    void loginConClaveIncorrectaFalla() {
        Credencial u = usuario(passwordEncoder.encode("clave123"), 1);
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "otra").isEmpty());
    }

    @Test
    void loginMigraPasswordAntiguaEnTextoPlanoABcrypt() {
        Credencial c = usuario("clave123", 1);
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(c));
        assertTrue(service.login("ana@educapro.cl ", "clave123").isPresent());
        assertTrue(c.getPassword().startsWith("$2"));
        verify(repository).save(any(Credencial.class));
    }

    @Test
    void usuarioInactivoNoPuedeIniciarSesion() {
        Credencial u = usuario(passwordEncoder.encode("clave123"), 0);
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "clave123").isEmpty());
    }

    @Test
    void renovarRechazaUsuarioInactivo() {
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(usuario("x", 0)));
        assertTrue(service.renovar("ana@educapro.cl").isEmpty());
    }
}
