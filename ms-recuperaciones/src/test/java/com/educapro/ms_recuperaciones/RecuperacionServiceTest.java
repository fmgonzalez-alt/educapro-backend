package com.educapro.ms_recuperaciones;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecuperacionServiceTest {

    @Mock private RecuperacionRepository repository;
    @Mock private MatriculaClient matriculaClient;
    @InjectMocks private RecuperacionService service;

    private void matricula(int estado) {
        when(matriculaClient.obtener(10L)).thenReturn(new MatriculaClient.MatriculaInfo(10L, 2L, 1L, estado));
    }

    private Recuperacion guardada(String estado) {
        Recuperacion r = new Recuperacion(); r.setIdRecuperacion(1L); r.setIdInscripcion(10L); r.setIdEstudiante(2L); r.setEstado(estado);
        return r;
    }

    @Test
    void reprobadoPuedeSolicitarRecuperacion() {
        matricula(4);
        when(repository.save(any(Recuperacion.class))).thenAnswer(i -> i.getArgument(0));
        Recuperacion r = service.solicitar(10L, "Estuve enfermo", 2L, false);
        assertEquals(RecuperacionService.PENDIENTE, r.getEstado());
        verify(matriculaClient).marcarRecuperacion(10L, true, "Estuve enfermo");
    }

    @Test
    void soloUnCursoReprobadoAdmiteRecuperacion() {
        matricula(3);
        assertThrows(IllegalStateException.class, () -> service.solicitar(10L, "x", 2L, false));
    }

    @Test
    void noSePuedeSolicitarDosVeces() {
        matricula(4);
        when(repository.existsByIdInscripcionAndEstado(10L, RecuperacionService.PENDIENTE)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.solicitar(10L, "x", 2L, false));
    }

    @Test
    void unEstudianteNoSolicitaPorOtro() {
        matricula(4);
        assertThrows(AccessDeniedException.class, () -> service.solicitar(10L, "x", 99L, false));
    }

    @Test
    void aprobarVuelveLaMatriculaAEnCurso() {
        when(repository.findById(1L)).thenReturn(Optional.of(guardada(RecuperacionService.PENDIENTE)));
        when(repository.save(any(Recuperacion.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(RecuperacionService.APROBADA, service.aprobar(1L, null).getEstado());
        verify(matriculaClient).cambiarEstado(10L, MatriculaClient.EN_CURSO);
    }

    @Test
    void rechazarExigeObservacionYCierraLaSolicitud() {
        assertThrows(IllegalArgumentException.class, () -> service.rechazar(1L, ""));
        when(repository.findById(1L)).thenReturn(Optional.of(guardada(RecuperacionService.PENDIENTE)));
        when(repository.save(any(Recuperacion.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(RecuperacionService.RECHAZADA, service.rechazar(1L, "Inasistencia mayor al 25%").getEstado());
        verify(matriculaClient).marcarRecuperacion(10L, false, null);
    }

    @Test
    void unaSolicitudResueltaNoSeVuelveAResolver() {
        when(repository.findById(1L)).thenReturn(Optional.of(guardada(RecuperacionService.APROBADA)));
        assertThrows(IllegalStateException.class, () -> service.aprobar(1L, null));
    }
}
