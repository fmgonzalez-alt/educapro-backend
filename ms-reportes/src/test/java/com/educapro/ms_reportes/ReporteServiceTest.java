package com.educapro.ms_reportes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock private DatosClient datos;
    @InjectMocks private ReporteService service;

    private DatosClient.Venta venta(long id, long curso, int estado, String pagado, String reembolso, String metodo) {
        return new DatosClient.Venta(id, LocalDateTime.of(2026, 11, 10, 10, 0), 100 + id, curso, metodo,
                new BigDecimal(pagado), new BigDecimal(reembolso), estado);
    }

    @Test
    void calculaIngresosNetosAprobacionDesercionYPagosPendientes() {
        when(datos.ventas()).thenReturn(List.of(
                venta(1, 1, ReporteService.APROBADO, "250000", "0", "Débito"),
                venta(2, 1, ReporteService.REPROBADO, "250000", "0", "Crédito 3 cuotas"),
                venta(3, 2, ReporteService.ANULADO, "220000", "220000", "Débito"),
                venta(4, 2, ReporteService.CERTIFICADO, "220000", "0", "Efectivo")));
        when(datos.notas()).thenReturn(List.of(new DatosClient.Nota(1L, new BigDecimal("5.0")), new DatosClient.Nota(2L, new BigDecimal("3.0"))));
        when(datos.clases()).thenReturn(List.of(new DatosClient.Clase(1L, true), new DatosClient.Clase(2L, false)));
        when(datos.pagos()).thenReturn(List.of(new DatosClient.PagoInfo(4L, "PENDIENTE", new BigDecimal("220000"))));

        Map<String, Object> r = service.resumen(null, null);

        assertEquals(4L, r.get("totalMatriculas"));
        assertEquals(1L, r.get("matriculasAnuladas"));
        assertEquals(0, new BigDecimal("720000").compareTo((BigDecimal) r.get("ingresosNetos")));
        assertEquals(66.7, r.get("tasaAprobacion"));   // 2 aprobados (incluye certificado) de 3 finalizados
        assertEquals(25.0, r.get("tasaDesercion"));    // 1 anulada de 4
        assertEquals(new BigDecimal("4.0"), r.get("promedioNotas"));
        assertEquals(50.0, r.get("porcentajeAsistencia"));
        assertEquals(1, r.get("pagosPendientes"));
        assertEquals(2, ((List<?>) r.get("porCurso")).size());
        assertEquals(4, ((List<?>) r.get("ventas")).size());
    }

    @Test
    void filtraPorRangoDeFechas() {
        when(datos.ventas()).thenReturn(List.of(venta(1, 1, 1, "250000", "0", "Débito")));
        when(datos.notas()).thenReturn(List.of());
        when(datos.clases()).thenReturn(List.of());
        when(datos.pagos()).thenReturn(List.of());
        Map<String, Object> r = service.resumen(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals(0L, r.get("totalMatriculas"));
    }

    @Test
    void rechazaRangoInvertido() {
        assertThrows(IllegalArgumentException.class,
                () -> service.resumen(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
    }
}
