package com.educapro.ms_calificaciones;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CalificacionServiceTest {

    @Mock private CalificacionRepository repository;
    @Mock private MatriculaClient matriculaClient;
    @InjectMocks private CalificacionService service;

    private void matricula(int estado) {
        when(matriculaClient.obtener(10L)).thenReturn(new MatriculaClient.MatriculaInfo(10L, 2L, 1L, estado));
    }

    private Calificacion notas(String n1, String n2, String n3) {
        Calificacion c = new Calificacion();
        c.setIdInscripcion(10L);
        c.setNota1(new BigDecimal(n1)); c.setNota2(new BigDecimal(n2)); c.setNota3(new BigDecimal(n3));
        return c;
    }

    @Test
    void promedioAprobadoInformaEstadoAprobado() {
        matricula(2);
        when(repository.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));
        Calificacion r = service.registrar(notas("5.0", "6.0", "4.0"));
        assertEquals(new BigDecimal("5.0"), r.getPromedioFinal());
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.APROBADO);
    }

    @Test
    void promedioBajo4MarcaReprobado() {
        matricula(2);
        when(repository.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));
        Calificacion r = service.registrar(notas("3.0", "3.5", "3.9"));
        assertEquals(MatriculaClient.REPROBADO, r.getIdEstado());
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.REPROBADO);
    }

    @Test
    void notaFueraDeRangoEsRechazada() {
        matricula(2);
        assertThrows(IllegalArgumentException.class, () -> service.registrar(notas("8.0", "5.0", "5.0")));
    }

    @Test
    void matriculaAnuladaNoAdmiteNotas() {
        matricula(6);
        assertThrows(IllegalStateException.class, () -> service.registrar(notas("5.0", "5.0", "5.0")));
    }

    @Test
    void noPermiteRegistrarNotasDosVeces() {
        matricula(2);
        when(repository.existsByIdInscripcion(10L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.registrar(notas("5.0", "5.0", "5.0")));
    }

    @Test
    void unCertificadoNoCambiaDeEstadoAlEditarNotas() {
        matricula(5);
        Calificacion c = notas("6.0", "6.0", "6.0"); c.setIdCalificacion(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        when(repository.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));
        service.actualizar(1L, notas("2.0", "2.0", "2.0"));
        verify(matriculaClient, never()).cambiarEstado(anyLong(), anyInt());
    }

    @Test
    void eliminarNotasDevuelveLaMatriculaAEnCurso() {
        matricula(3);
        Calificacion c = notas("6.0", "6.0", "6.0"); c.setIdCalificacion(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        assertTrue(service.eliminar(1L));
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.EN_CURSO);
        verify(repository).deleteById(1L);
    }

    @Test
    void misNotasSinMatriculasDevuelveListaVacia() {
        when(matriculaClient.idsDeEstudiante(2L)).thenReturn(List.of());
        assertTrue(service.deEstudiante(2L).isEmpty());
    }
}
