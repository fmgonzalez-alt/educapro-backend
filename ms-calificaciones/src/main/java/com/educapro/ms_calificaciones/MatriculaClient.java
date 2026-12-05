package com.educapro.ms_calificaciones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** REST hacia ms-matriculas: leer matriculas y pedir cambios de estado academico. */
@Component
public class MatriculaClient {

    public static final int MATRICULADO = 1, EN_CURSO = 2, APROBADO = 3, REPROBADO = 4, CERTIFICADO = 5, ANULADO = 6;

    /** Datos de la matricula que necesita este microservicio. */
    public record MatriculaInfo(Long idInscripcion, Long idEstudiante, Long idCurso, Integer idEstado) {
        public boolean tieneEstado(int estado) { return idEstado != null && idEstado == estado; }
    }

    private final ClienteMicroservicio cliente;

    public MatriculaClient(@Value("${ms-matriculas.url:http://localhost:8085}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de matriculas", jwtUtil);
    }

    public MatriculaInfo obtener(Long idInscripcion) {
        if (idInscripcion == null) throw new IllegalArgumentException("La inscripcion indicada no existe");
        Map<String, Object> m;
        try {
            m = cliente.get("/api/v1/inscripciones/{id}", idInscripcion);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La inscripcion indicada no existe");
        }
        if (m == null) throw new IllegalArgumentException("La inscripcion indicada no existe");
        return info(m);
    }

    /** Ids de las matriculas de un estudiante (para "mis notas", "mi asistencia", etc.). */
    public List<Long> idsDeEstudiante(Long idEstudiante) {
        return cliente.getLista("/api/v1/inscripciones/estudiante/{id}", idEstudiante).stream()
                .map(m -> ((Number) m.get("idInscripcion")).longValue()).toList();
    }

    public void cambiarEstado(Long idInscripcion, int estado) {
        cliente.put("/api/v1/inscripciones/interno/{id}/estado", Map.of("idEstado", estado), idInscripcion);
    }

    public void marcarRecuperacion(Long idInscripcion, boolean solicitada, String motivo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("solicitada", solicitada);
        body.put("motivo", motivo);
        cliente.put("/api/v1/inscripciones/interno/{id}/recuperacion", body, idInscripcion);
    }

    private static MatriculaInfo info(Map<String, Object> m) {
        return new MatriculaInfo(
                ((Number) m.get("idInscripcion")).longValue(),
                ((Number) m.get("idEstudiante")).longValue(),
                m.get("idCurso") == null ? null : ((Number) m.get("idCurso")).longValue(),
                m.get("idEstado") == null ? null : ((Number) m.get("idEstado")).intValue());
    }
}
