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
    void actualizarSinSerAdminNoCambiaElRol() {
        Usuario existente = nuevo("ESTUDIANTE"); existente.setIdUsuario(5L); existente.setIdEstado(1);
        when(repository.findById(5L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        Usuario datos = nuevo("ADMIN"); datos.setPassword(null);
        Usuario r = service.actualizar(5L, datos, false).orElseThrow();
        assertEquals("ESTUDIANTE", r.getRol());
    }

    @Test
    void crearComoAdminValidaRol() {
        assertThrows(IllegalArgumentException.class, () -> service.crearComoAdmin(nuevo("SUPERUSER")));
    }

    @Test
    void listarDocentesSoloDevuelveLosActivos() {
        Usuario activo = nuevo("DOCENTE"); activo.setIdEstado(1);
        Usuario inactivo = nuevo("DOCENTE"); inactivo.setIdEstado(0);
        when(repository.findByRol("DOCENTE")).thenReturn(java.util.List.of(activo, inactivo));
        assertEquals(1, service.listarDocentesActivos().size());
    }
}
