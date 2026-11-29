package com.educapro.ms_cursos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CursoServiceTest {

    @Mock private CursoRepository repository;
    @InjectMocks private CursoService service;

    private Curso curso(String codigo) {
        Curso c = new Curso();
        c.setCodigo(codigo); c.setNombre("Marketing Digital");
        c.setPrecio(new BigDecimal("200000")); c.setCupoMaximo(25);
        return c;
    }

    @Test
    void guardarAsignaEstadoPorDefecto() {
        when(repository.existsByCodigo("CRS006")).thenReturn(false);
        when(repository.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(1, service.guardar(curso("CRS006")).getIdEstado());
    }

    @Test
    void guardarRechazaCodigoDuplicado() {
        when(repository.existsByCodigo("CRS001")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.guardar(curso("CRS001")));
    }

    @Test
    void guardarRechazaPrecioInvalido() {
        Curso c = curso("CRS010"); c.setPrecio(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.guardar(c));
    }

    @Test
    void guardarRechazaCupoInvalido() {
        Curso c = curso("CRS010"); c.setCupoMaximo(0);
        assertThrows(IllegalArgumentException.class, () -> service.guardar(c));
    }

    @Test
    void eliminarDevuelveFalseSiNoExiste() {
        when(repository.existsById(99L)).thenReturn(false);
        assertFalse(service.eliminar(99L));
        verify(repository, never()).deleteById(any());
    }
}
