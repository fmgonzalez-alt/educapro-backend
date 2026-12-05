package com.educapro.ms_devoluciones;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DevolucionServiceTest {

    @Mock private DevolucionRepository repository;
    @Mock private MatriculaClient matriculaClient;
    @Mock private PagoClient pagoClient;
    @InjectMocks private DevolucionService service;

    private void matricula(int estado) {
        when(matriculaClient.obtener(10L)).thenReturn(new MatriculaClient.MatriculaInfo(10L, 2L, estado, new BigDecimal("200000")));
    }

    @Test
    void anularAntesDeEmpezarDevuelveElCienPorCiento() {
        matricula(1);
        when(pagoClient.estadoPago(10L)).thenReturn("PAGADO");
        when(repository.save(any(Devolucion.class))).thenAnswer(i -> i.getArgument(0));
        Devolucion d = service.solicitar(10L, "Cambio de trabajo", 2L, false);
        assertEquals(new BigDecimal("200000.00"), d.getMontoReembolsado());
        verify(matriculaClient).anular(10L, new BigDecimal("200000.00"), "Cambio de trabajo");
        verify(pagoClient).cerrarPorAnulacion(10L, new BigDecimal("200000.00"));
    }

    @Test
    void anularEnCursoDevuelveLaMitad() {
        matricula(2);
        when(pagoClient.estadoPago(10L)).thenReturn("PAGADO");
        when(repository.save(any(Devolucion.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(new BigDecimal("100000.00"), service.solicitar(10L, "Salud", 1L, true).getMontoReembolsado());
    }

    @Test
    void siElEfectivoNoSePagoNoHayReembolso() {
        matricula(1);
        when(pagoClient.estadoPago(10L)).thenReturn("PENDIENTE");
        when(repository.save(any(Devolucion.class))).thenAnswer(i -> i.getArgument(0));
        Devolucion d = service.solicitar(10L, "Ya no puedo", 2L, false);
        assertEquals(0, d.getPorcentaje());
        assertEquals(0, BigDecimal.ZERO.compareTo(d.getMontoReembolsado()));
    }

    @Test
    void noSePuedeAnularUnaMatriculaAprobada() {
        matricula(3);
        assertThrows(IllegalStateException.class, () -> service.solicitar(10L, "x", 1L, true));
        verify(matriculaClient, never()).anular(any(), any(), any());
    }

    @Test
    void noSeAnulaDosVeces() {
        matricula(6);
        assertThrows(IllegalStateException.class, () -> service.solicitar(10L, "x", 1L, true));
    }

    @Test
    void elEstudianteNoAnulaUnaMatriculaAjena() {
        matricula(1);
        assertThrows(AccessDeniedException.class, () -> service.solicitar(10L, "x", 99L, false));
    }

    @Test
    void elEstudianteNoAnulaUnCursoQueYaEmpezo() {
        matricula(2);
        assertThrows(IllegalStateException.class, () -> service.solicitar(10L, "x", 2L, false));
    }

    @Test
    void anularExigeMotivo() {
        assertThrows(IllegalArgumentException.class, () -> service.solicitar(10L, " ", 1L, true));
        verifyNoInteractions(matriculaClient);
    }
}
