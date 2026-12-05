package com.educapro.ms_devoluciones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** REST hacia ms-matriculas: leer la matricula y dejarla anulada. */
@Component
public class MatriculaClient {

    public record MatriculaInfo(Long idInscripcion, Long idEstudiante, Integer idEstado, BigDecimal montoPagado) {}

    private final ClienteMicroservicio cliente;

    public MatriculaClient(@Value("${ms-matriculas.url:http://localhost:8085}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de matriculas", jwtUtil);
    }

    public MatriculaInfo obtener(Long idInscripcion) {
        Map<String, Object> m;
        try {
            m = cliente.get("/api/v1/inscripciones/{id}", idInscripcion);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La inscripcion indicada no existe");
        }
        if (m == null) throw new IllegalArgumentException("La inscripcion indicada no existe");
        return new MatriculaInfo(
                ((Number) m.get("idInscripcion")).longValue(),
                ((Number) m.get("idEstudiante")).longValue(),
                m.get("idEstado") == null ? null : ((Number) m.get("idEstado")).intValue(),
                m.get("montoPagado") == null ? BigDecimal.ZERO : new BigDecimal(m.get("montoPagado").toString()));
    }

    public void anular(Long idInscripcion, BigDecimal montoReembolsado, String motivo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("montoReembolsado", montoReembolsado);
        body.put("motivo", motivo);
        cliente.put("/api/v1/inscripciones/interno/{id}/anulacion", body, idInscripcion);
    }
}
