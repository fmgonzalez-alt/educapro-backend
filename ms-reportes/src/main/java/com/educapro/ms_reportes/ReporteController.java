package com.educapro.ms_reportes;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes", description = "Reporte de ventas y rendimiento academico (ADMIN)")
public class ReporteController {

    @Autowired private ReporteService service;

    @GetMapping
    @Operation(summary = "Ventas, ingresos, reembolsos, pagos pendientes, aprobacion, desercion y asistencia (filtro opcional por fechas)")
    public Map<String, Object> resumen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return service.resumen(desde, hasta);
    }
}
