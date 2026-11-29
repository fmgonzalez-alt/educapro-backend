package com.educapro.ms_usuarios;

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
class UsuarioServiceTest {

    @Mock private UsuarioRepository repository;
    @Spy private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @InjectMocks private UsuarioService service;

    private Usuario nuevo(String rol) {
        Usuario u = new Usuario();
        u.setRut("12.345.678-9"); u.setNombre("Ana"); u.setApellido("Perez");
        u.setEmail("ana@educapro.cl"); u.setPassword("secreto1"); u.setRol(rol);
        return u;
    }

    @Test
    void registroPublicoForzaRolEstudianteYHasheaPassword() {
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario creado = service.registrar(nuevo("ADMIN")); // intento de escalar privilegios
        assertEquals("ESTUDIANTE", creado.getRol());
        assertTrue(creado.getPassword().startsWith("$2"));
        assertNotEquals("secreto1", creado.getPassword());
    }

    @Test
    void registroConEmailDuplicadoLanzaConflicto() {
        when(repository.existsByEmail("ana@educapro.cl")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.registrar(nuevo(null)));
    }

    @Test
    void registroConPasswordCortaEsRechazado() {
        Usuario u = nuevo(null); u.setPassword("123");
        assertThrows(IllegalArgumentException.class, () -> service.registrar(u));
    }

    @Test
    void loginCorrectoConBcrypt() {
        Usuario u = nuevo("DOCENTE"); u.setIdEstado(1);
        u.setPassword(passwordEncoder.encode("secreto1"));
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "secreto1").isPresent());
        assertTrue(service.login("ana@educapro.cl", "otra").isEmpty());
    }

    @Test
    void loginMigraPasswordAntiguaEnTextoPlanoABcrypt() {
        Usuario u = nuevo("ESTUDIANTE"); u.setIdEstado(1); u.setPassword("plano123");
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "plano123").isPresent());
        assertTrue(u.getPassword().startsWith("$2"));
        verify(repository).save(u);
    }

    @Test
    void usuarioInactivoNoPuedeIniciarSesion() {
        Usuario u = nuevo("ESTUDIANTE"); u.setIdEstado(2); u.setPassword(passwordEncoder.encode("secreto1"));
        when(repository.findByEmail("ana@educapro.cl")).thenReturn(Optional.of(u));
        assertTrue(service.login("ana@educapro.cl", "secreto1").isEmpty());
    }

    @Test
    void crearComoAdminValidaRol() {
        assertThrows(IllegalArgumentException.class, () -> service.crearComoAdmin(nuevo("SUPERUSER")));
    }
}
