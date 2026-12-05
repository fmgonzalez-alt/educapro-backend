package com.educapro.ms_pagos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock private PagoRepository repository;
    @InjectMocks private PagoService service;

    private Pago pago(String metodo) {
        Pago p = new Pago();
        p.setIdInscripcion(10L); p.setIdEstudiante(2L); p.setMonto(new BigDecimal("300000")); p.setMetodoPago(metodo);
        return p;
    }

    private Pago guardado(String estado) {
        Pago p = pago("Tarjeta"); p.setIdPago(1L); p.setEstado(estado);
        return p;
    }

    @Test
    void tarjetaQuedaPagado() {
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        Pago r = service.registrar(pago("Tarjeta"));
        assertEquals(PagoService.PAGADO, r.getEstado());
        assertEquals(1, r.getCuotas());
    }

    @Test
    void efectivoQuedaPendienteHastaPagarEnSucursal() {
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(PagoService.PENDIENTE, service.registrar(pago("Efectivo")).getEstado());
    }

    @Test
    void creditoCalculaElValorDeLaCuota() {
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        Pago r = service.registrar(pago("Crédito 6 cuotas"));
        assertEquals(6, r.getCuotas());
        assertEquals(new BigDecimal("50000"), r.getValorCuota());
    }

    @Test
    void creditoConMasDe12CuotasEsRechazado() {
        assertThrows(IllegalArgumentException.class, () -> service.registrar(pago("Crédito 24 cuotas")));
    }

    @Test
    void noSePagaDosVecesLaMismaMatricula() {
        when(repository.existsByIdInscripcionAndEstadoIn(eq(10L), any())).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.registrar(pago("Tarjeta")));
    }

    @Test
    void confirmarEfectivoPendiente() {
        Pago p = guardado(PagoService.PENDIENTE);
        when(repository.findById(1L)).thenReturn(Optional.of(p));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(PagoService.PAGADO, service.confirmar(1L).getEstado());
        assertNotNull(p.getFechaConfirmacion());
    }

    @Test
    void noSeConfirmaUnPagoYaPagado() {
        when(repository.findById(1L)).thenReturn(Optional.of(guardado(PagoService.PAGADO)));
        assertThrows(IllegalStateException.class, () -> service.confirmar(1L));
    }

    @Test
    void anularPagoPendienteNoDevuelveDinero() {
        Pago p = guardado(PagoService.PENDIENTE);
        when(repository.findFirstByIdInscripcionOrderByIdPagoDesc(10L)).thenReturn(Optional.of(p));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        service.cerrarPorAnulacion(10L, new BigDecimal("300000"));
        assertEquals(PagoService.ANULADO, p.getEstado());
        assertEquals(BigDecimal.ZERO, p.getMontoReembolsado());
    }

    @Test
    void anularPagoPagadoQuedaReembolsado() {
        Pago p = guardado(PagoService.PAGADO);
        when(repository.findFirstByIdInscripcionOrderByIdPagoDesc(10L)).thenReturn(Optional.of(p));
        when(repository.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        service.cerrarPorAnulacion(10L, new BigDecimal("150000"));
        assertEquals(PagoService.REEMBOLSADO, p.getEstado());
        assertEquals(new BigDecimal("150000"), p.getMontoReembolsado());
    }
}
