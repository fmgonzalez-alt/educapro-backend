package com.educapro.ms_reportes;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import com.educapro.ms_reportes.DatosClient.Clase;
import com.educapro.ms_reportes.DatosClient.Nota;
import com.educapro.ms_reportes.DatosClient.PagoInfo;
import com.educapro.ms_reportes.DatosClient.Venta;

/**
 * Reporte de ventas (matriculas) y rendimiento academico para el administrador.
 * Responde a la problematica del caso: "no puede generar reportes automaticos de rendimiento, desercion o eficiencia".
 */
@Service
public class ReporteService {

    public static final int APROBADO = 3, REPROBADO = 4, CERTIFICADO = 5, ANULADO = 6;
    private static final Map<Integer, String> NOMBRE_ESTADO = Map.of(
            1, "Matriculado", 2, "En curso", 3, "Aprobado", 4, "Reprobado", 5, "Certificado", 6, "Anulado");

    @Autowired private DatosClient datos;

    public Map<String, Object> resumen(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        List<Venta> ventas = datos.ventas().stream()
                .filter(v -> enPeriodo(v, desde, hasta))
                .sorted(Comparator.comparing(Venta::idInscripcion).reversed())
                .toList();
        Set<Long> ids = ventas.stream().map(Venta::idInscripcion).collect(Collectors.toSet());
        Map<Long, Nota> notaPorMatricula = datos.notas().stream().filter(n -> ids.contains(n.idInscripcion()))
                .collect(Collectors.toMap(Nota::idInscripcion, n -> n, (a, b) -> a));
        Map<Long, List<Clase>> clasesPorMatricula = datos.clases().stream().filter(c -> ids.contains(c.idInscripcion()))
                .collect(Collectors.groupingBy(Clase::idInscripcion));
        List<PagoInfo> pagos = datos.pagos().stream().filter(p -> ids.contains(p.idInscripcion())).toList();

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("desde", desde);
        r.put("hasta", hasta);
        r.putAll(indicadores(ventas, notaPorMatricula, clasesPorMatricula));

        List<PagoInfo> pendientes = pagos.stream().filter(p -> "PENDIENTE".equals(p.estado())).toList();
        r.put("pagosPendientes", pendientes.size());
        r.put("montoPendiente", pendientes.stream().map(PagoInfo::monto).reduce(BigDecimal.ZERO, BigDecimal::add));

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (int e = 1; e <= 6; e++) {
            final int estado = e;
            porEstado.put(NOMBRE_ESTADO.get(e), ventas.stream().filter(v -> Objects.equals(v.idEstado(), estado)).count());
        }
        r.put("porEstado", porEstado);

        Map<String, BigDecimal> porMetodo = new TreeMap<>();
        for (Venta v : ventas) porMetodo.merge(v.metodoPago() == null ? "No informado" : v.metodoPago(), neto(v), BigDecimal::add);
        r.put("porMetodoPago", porMetodo);

        List<Map<String, Object>> cursos = new ArrayList<>();
        ventas.stream().collect(Collectors.groupingBy(Venta::idCurso, TreeMap::new, Collectors.toList()))
                .forEach((idCurso, lista) -> {
                    Map<String, Object> c = new LinkedHashMap<>();
                    c.put("idCurso", idCurso);
                    c.putAll(indicadores(lista, notaPorMatricula, clasesPorMatricula));
                    cursos.add(c);
                });
        r.put("porCurso", cursos);

        Map<Long, String> estadoPago = pagos.stream()
                .collect(Collectors.toMap(PagoInfo::idInscripcion, PagoInfo::estado, (a, b) -> b));
        r.put("ventas", ventas.stream().map(v -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("idInscripcion", v.idInscripcion());
            fila.put("fecha", v.fecha());
            fila.put("idEstudiante", v.idEstudiante());
            fila.put("idCurso", v.idCurso());
            fila.put("metodoPago", v.metodoPago());
            fila.put("estadoPago", estadoPago.getOrDefault(v.idInscripcion(), "PAGADO"));
            fila.put("montoPagado", v.montoPagado());
            fila.put("montoReembolsado", v.montoReembolsado());
            fila.put("estado", NOMBRE_ESTADO.getOrDefault(v.idEstado(), "Desconocido"));
            return fila;
        }).toList());
        return r;
    }

    /** Indicadores comunes (globales o de un curso). */
    private Map<String, Object> indicadores(List<Venta> lista, Map<Long, Nota> notas, Map<Long, List<Clase>> clases) {
        long total = lista.size();
        long anuladas = contar(lista, ANULADO);
        long aprobados = contar(lista, APROBADO) + contar(lista, CERTIFICADO);
        long reprobados = contar(lista, REPROBADO);
        BigDecimal bruto = lista.stream().map(Venta::montoPagado).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal reembolsos = lista.stream().map(Venta::montoReembolsado).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BigDecimal> promedios = lista.stream().map(v -> notas.get(v.idInscripcion()))
                .filter(Objects::nonNull).map(Nota::promedioFinal).filter(Objects::nonNull).toList();
        List<Clase> todas = lista.stream().flatMap(v -> clases.getOrDefault(v.idInscripcion(), List.of()).stream()).toList();
        long presentes = todas.stream().filter(c -> Boolean.TRUE.equals(c.presente())).count();

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("totalMatriculas", total);
        r.put("matriculasVigentes", total - anuladas);
        r.put("matriculasAnuladas", anuladas);
        r.put("aprobados", aprobados);
        r.put("reprobados", reprobados);
        r.put("ingresosBrutos", bruto);
        r.put("totalReembolsado", reembolsos);
        r.put("ingresosNetos", bruto.subtract(reembolsos));
        r.put("tasaAprobacion", porcentaje(aprobados, aprobados + reprobados));
        r.put("tasaDesercion", porcentaje(anuladas, total));
        r.put("promedioNotas", promedios.isEmpty() ? null
                : promedios.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(promedios.size()), 1, RoundingMode.HALF_UP));
        r.put("porcentajeAsistencia", porcentaje(presentes, todas.size()));
        return r;
    }

    private boolean enPeriodo(Venta v, LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) return true;
        if (v.fecha() == null) return false;
        LocalDate f = v.fecha().toLocalDate();
        return (desde == null || !f.isBefore(desde)) && (hasta == null || !f.isAfter(hasta));
    }

    private long contar(List<Venta> lista, int estado) { return lista.stream().filter(v -> Objects.equals(v.idEstado(), estado)).count(); }

    private BigDecimal neto(Venta v) { return v.montoPagado().subtract(v.montoReembolsado()); }

    static double porcentaje(long parte, long total) { return total == 0 ? 0.0 : Math.round(parte * 1000.0 / total) / 10.0; }
}
