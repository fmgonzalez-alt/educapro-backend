package com.educapro.ms_docentes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocenteServiceTest {

    @Mock private UsuarioClient usuarioClient;
    @Mock private CursoClient cursoClient;
    @InjectMocks private DocenteService service;

    private static final UsuarioClient.DocenteInfo LOPEZ = new UsuarioClient.DocenteInfo(7L, "Juan", "Lopez");

    private CursoClient.CursoInfo curso(long id, Long docente, int horas, int estado) {
        return new CursoClient.CursoInfo(id, "CRS00" + id, "Curso " + id, horas, docente, estado);
    }

    @Test
    void asignaCursoAUnDocenteConCargaDisponible() {
        when(usuarioClient.docentesActivos()).thenReturn(List.of(LOPEZ));
        when(cursoClient.curso(5L)).thenReturn(curso(5, null, 40, 1));
        when(cursoClient.cursos()).thenReturn(List.of(curso(1, 7L, 40, 1)));
        service.asignar(7L, 5L);
        verify(cursoClient).asignarDocente(5L, 7L);
    }

    @Test
    void noAsignaMasDeCuatroCursosActivos() {
        when(usuarioClient.docentesActivos()).thenReturn(List.of(LOPEZ));
        when(cursoClient.curso(5L)).thenReturn(curso(5, null, 10, 1));
        when(cursoClient.cursos()).thenReturn(List.of(curso(1, 7L, 10, 1), curso(2, 7L, 10, 1), curso(3, 7L, 10, 1), curso(4, 7L, 10, 1)));
        assertThrows(IllegalStateException.class, () -> service.asignar(7L, 5L));
        verify(cursoClient, never()).asignarDocente(any(), any());
    }

    @Test
    void noSuperaLas160Horas() {
        when(usuarioClient.docentesActivos()).thenReturn(List.of(LOPEZ));
        when(cursoClient.curso(5L)).thenReturn(curso(5, null, 60, 1));
        when(cursoClient.cursos()).thenReturn(List.of(curso(1, 7L, 120, 1)));
        assertThrows(IllegalStateException.class, () -> service.asignar(7L, 5L));
    }

    @Test
    void docenteInexistenteOInactivoEsRechazado() {
        when(usuarioClient.docentesActivos()).thenReturn(List.of(LOPEZ));
        assertThrows(IllegalArgumentException.class, () -> service.asignar(99L, 5L));
    }

    @Test
    void cargaAcademicaCuentaSoloCursosActivos() {
        when(usuarioClient.docentesActivos()).thenReturn(List.of(LOPEZ));
        when(cursoClient.cursos()).thenReturn(List.of(curso(1, 7L, 40, 1), curso(2, 7L, 30, 0)));
        Map<String, Object> fila = service.cargaAcademica().get(0);
        assertEquals(1, fila.get("totalCursos"));
        assertEquals(40, fila.get("totalHoras"));
        assertEquals(true, fila.get("disponible"));
    }

    @Test
    void quitarExigeQueElDocenteDicteElCurso() {
        when(cursoClient.curso(5L)).thenReturn(curso(5, 8L, 40, 1));
        assertThrows(IllegalStateException.class, () -> service.quitar(7L, 5L));
    }
}
