package com.educapro.ms_asistencia;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AsistenciaServiceTest {

    @Mock private AsistenciaRepository repository;
    @Mock private MatriculaClient matriculaClient;
    @InjectMocks private AsistenciaService service;

    private void matricula(int estado) {
        when(matriculaClient.obtener(10L)).thenReturn(new MatriculaClient.MatriculaInfo(10L, 2L, 1L, estado));
    }

    private Asistencia clase(LocalDate fecha) {
        Asistencia a = new Asistencia(); a.setIdInscripcion(10L); a.setFecha(fecha); a.setPresente(true);
        return a;
    }

    @Test
    void primeraAsistenciaPasaLaMatriculaAEnCurso() {
        matricula(1);
        when(repository.save(any(Asistencia.class))).thenAnswer(i -> i.getArgument(0));
        service.registrar(clase(LocalDate.now()));
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.EN_CURSO);
    }

    @Test
    void siYaEstaEnCursoNoCambiaElEstado() {
        matricula(2);
        when(repository.save(any(Asistencia.class))).thenAnswer(i -> i.getArgument(0));
        service.registrar(clase(LocalDate.now().minusDays(1)));
        verify(matriculaClient, never()).cambiarEstado(anyLong(), anyInt());
    }

    @Test
    void noSeRegistraAsistenciaEnFechaFutura() {
        matricula(2);
        assertThrows(IllegalArgumentException.class, () -> service.registrar(clase(LocalDate.now().plusDays(2))));
    }

    @Test
    void noSeRegistraDosVecesElMismoDia() {
        matricula(2);
        LocalDate hoy = LocalDate.now();
        when(repository.existsByIdInscripcionAndFecha(10L, hoy)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.registrar(clase(hoy)));
    }

    @Test
    void matriculaAnuladaNoAdmiteAsistencia() {
        matricula(6);
        assertThrows(IllegalStateException.class, () -> service.registrar(clase(LocalDate.now())));
    }

    @Test
    void resumenCalculaPorcentaje() {
        Asistencia a = clase(LocalDate.now()); Asistencia b = clase(LocalDate.now().minusDays(1)); b.setPresente(false);
        when(repository.findByIdInscripcion(10L)).thenReturn(List.of(a, b));
        assertEquals(50.0, service.resumen(10L).get("porcentajeAsistencia"));
    }
}
