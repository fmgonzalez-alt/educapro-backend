package com.educapro.ms_matriculas;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatriculaServiceTest {

    @Mock private InscripcionRepository repository;
    @Mock private CursoClient cursoClient;
    @Mock private PagoClient pagoClient;
    @InjectMocks private MatriculaService service;

    private Inscripcion solicitud() {
        Inscripcion i = new Inscripcion();
        i.setIdEstudiante(2L); i.setIdCurso(1L); i.setMetodoPago("Crédito 3 cuotas");
        i.setMontoPagado(new BigDecimal("1")); // el cliente intenta fijar el precio
        return i;
    }

    private Inscripcion existente(int estado) {
        Inscripcion i = new Inscripcion();
        i.setIdInscripcion(10L); i.setIdEstudiante(2L); i.setIdCurso(1L); i.setIdEstado(estado);
        i.setMontoPagado(new BigDecimal("250000"));
        return i;
    }

    @Test
    void ventaCobraElPrecioDelCursoYRegistraElPago() {
        when(cursoClient.obtenerCurso(1L)).thenReturn(new CursoClient.CursoInfo(1L, "Excel", new BigDecimal("250000"), 20, 1));
        when(repository.save(any(Inscripcion.class))).thenAnswer(i -> { Inscripcion x = i.getArgument(0); x.setIdInscripcion(10L); return x; });
        when(pagoClient.registrarPago(any(Inscripcion.class))).thenReturn(Map.of("estado", "PAGADO"));
        Inscripcion r = service.matricular(solicitud());
        assertEquals(new BigDecimal("250000"), r.getMontoPagado());
        assertEquals(MatriculaService.MATRICULADO, r.getIdEstado());
        verify(pagoClient).registrarPago(r);
    }

    @Test
    void noPermiteMatriculaDuplicada() {
        when(repository.existsByIdEstudianteAndIdCursoAndIdEstadoNot(2L, 1L, MatriculaService.ANULADO)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.matricular(solicitud()));
        verifyNoInteractions(pagoClient);
    }

    @Test
    void ventaRechazadaSiNoHayCupos() {
        when(cursoClient.obtenerCurso(1L)).thenReturn(new CursoClient.CursoInfo(1L, "Excel", new BigDecimal("250000"), 2, 1));
        when(repository.countByIdCursoAndIdEstadoNot(1L, MatriculaService.ANULADO)).thenReturn(2L);
        assertThrows(IllegalStateException.class, () -> service.matricular(solicitud()));
    }

    @Test
    void ventaRechazadaSiElCursoEstaInactivo() {
        when(cursoClient.obtenerCurso(1L)).thenReturn(new CursoClient.CursoInfo(1L, "Excel", new BigDecimal("250000"), 20, 0));
        assertThrows(IllegalStateException.class, () -> service.matricular(solicitud()));
    }

    @Test
    void siFallaElPagoLaVentaNoSeConfirma() {
        when(cursoClient.obtenerCurso(1L)).thenReturn(new CursoClient.CursoInfo(1L, "Excel", new BigDecimal("250000"), 20, 1));
        when(repository.save(any(Inscripcion.class))).thenAnswer(i -> i.getArgument(0));
        when(pagoClient.registrarPago(any(Inscripcion.class))).thenThrow(new ServicioNoDisponibleException("sin pagos"));
        assertThrows(ServicioNoDisponibleException.class, () -> service.matricular(solicitud()));
    }

    @Test
    void cuposDisponibles() {
        when(cursoClient.obtenerCurso(1L)).thenReturn(new CursoClient.CursoInfo(1L, "Excel", new BigDecimal("250000"), 20, 1));
        when(repository.countByIdCursoAndIdEstadoNot(1L, MatriculaService.ANULADO)).thenReturn(5L);
        assertEquals(15L, service.cupos(1L).get("disponibles"));
    }

    @Test
    void cambiarSoloElEstadoNoBorraElMontoPagado() {
        Inscripcion i = existente(1);
        when(repository.findById(10L)).thenReturn(Optional.of(i));
        when(repository.save(any(Inscripcion.class))).thenAnswer(x -> x.getArgument(0));
        Inscripcion datos = new Inscripcion(); datos.setIdEstado(2);
        Inscripcion r = service.actualizar(10L, datos).orElseThrow();
        assertEquals(new BigDecimal("250000"), r.getMontoPagado());
        assertEquals(2, r.getIdEstado());
    }

    @Test
    void elEstadoAnuladoNoSePoneAMano() {
        when(repository.findById(10L)).thenReturn(Optional.of(existente(1)));
        Inscripcion datos = new Inscripcion(); datos.setIdEstado(6);
        assertThrows(IllegalArgumentException.class, () -> service.actualizar(10L, datos));
    }

    @Test
    void salirDeReprobadoCierraLaSolicitudDeRecuperacion() {
        Inscripcion i = existente(4); i.setRecuperacionSolicitada(true);
        when(repository.findById(10L)).thenReturn(Optional.of(i));
        when(repository.save(any(Inscripcion.class))).thenAnswer(x -> x.getArgument(0));
        service.cambiarEstadoInterno(10L, MatriculaService.EN_CURSO);
        assertFalse(i.getRecuperacionSolicitada());
    }

    @Test
    void anulacionInternaGuardaMontoYMotivo() {
        Inscripcion i = existente(1);
        when(repository.findById(10L)).thenReturn(Optional.of(i));
        when(repository.save(any(Inscripcion.class))).thenAnswer(x -> x.getArgument(0));
        service.registrarAnulacion(10L, new BigDecimal("250000"), "Cambio de horario");
        assertEquals(MatriculaService.ANULADO, i.getIdEstado());
        assertEquals("Cambio de horario", i.getMotivoAnulacion());
        assertThrows(IllegalStateException.class, () -> service.registrarAnulacion(10L, BigDecimal.ZERO, "otra vez"));
    }
}
