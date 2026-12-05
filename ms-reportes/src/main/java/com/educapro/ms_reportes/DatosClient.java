package com.educapro.ms_reportes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ms-reportes no tiene base de datos propia: reune por REST los datos de
 * ms-matriculas, ms-pagos, ms-calificaciones y ms-asistencia.
 */
@Component
public class DatosClient {

    public record Venta(Long idInscripcion, LocalDateTime fecha, Long idEstudiante, Long idCurso, String metodoPago,
                        BigDecimal montoPagado, BigDecimal montoReembolsado, Integer idEstado) {}
    public record Nota(Long idInscripcion, BigDecimal promedioFinal) {}
    public record Clase(Long idInscripcion, Boolean presente) {}
    public record PagoInfo(Long idInscripcion, String estado, BigDecimal monto) {}

    private final ClienteMicroservicio matriculas, pagos, calificaciones, asistencia;

    public DatosClient(@Value("${ms-matriculas.url:http://localhost:8085}") String urlMatriculas,
                       @Value("${ms-pagos.url:http://localhost:8086}") String urlPagos,
                       @Value("${ms-calificaciones.url:http://localhost:8088}") String urlCalificaciones,
                       @Value("${ms-asistencia.url:http://localhost:8089}") String urlAsistencia,
                       JwtUtil jwtUtil) {
        this.matriculas = new ClienteMicroservicio(urlMatriculas, "de matriculas", jwtUtil);
        this.pagos = new ClienteMicroservicio(urlPagos, "de pagos", jwtUtil);
        this.calificaciones = new ClienteMicroservicio(urlCalificaciones, "de calificaciones", jwtUtil);
        this.asistencia = new ClienteMicroservicio(urlAsistencia, "de asistencia", jwtUtil);
    }

    public List<Venta> ventas() {
        return matriculas.getLista("/api/v1/inscripciones").stream().map(m -> new Venta(
                largo(m.get("idInscripcion")),
                m.get("fechaInscripcion") == null ? null : LocalDateTime.parse(m.get("fechaInscripcion").toString()),
                largo(m.get("idEstudiante")),
                largo(m.get("idCurso")),
                (String) m.get("metodoPago"),
                decimal(m.get("montoPagado")),
                decimal(m.get("montoReembolsado")),
                m.get("idEstado") == null ? null : ((Number) m.get("idEstado")).intValue())).toList();
    }

    public List<Nota> notas() {
        return calificaciones.getLista("/api/v1/calificaciones").stream()
                .map(c -> new Nota(largo(c.get("idInscripcion")), c.get("promedioFinal") == null ? null : decimal(c.get("promedioFinal"))))
                .toList();
    }

    public List<Clase> clases() {
        return asistencia.getLista("/api/v1/asistencia").stream()
                .map(a -> new Clase(largo(a.get("idInscripcion")), (Boolean) a.get("presente"))).toList();
    }

    public List<PagoInfo> pagos() {
        return pagos.getLista("/api/v1/pagos").stream()
                .map(p -> new PagoInfo(largo(p.get("idInscripcion")), (String) p.get("estado"), decimal(p.get("monto")))).toList();
    }

    private static Long largo(Object v) { return v == null ? null : ((Number) v).longValue(); }

    private static BigDecimal decimal(Object v) { return v == null ? BigDecimal.ZERO : new BigDecimal(v.toString()); }

}
