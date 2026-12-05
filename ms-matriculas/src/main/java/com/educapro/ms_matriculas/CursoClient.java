package com.educapro.ms_matriculas;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/** REST hacia ms-cursos: precio, cupo maximo y estado del curso antes de matricular. */
@Component
public class CursoClient {

    /** Datos del curso que necesita la logica de matricula. */
    public record CursoInfo(Long idCurso, String nombre, BigDecimal precio, Integer cupoMaximo, Integer idEstado) {}

    private final ClienteMicroservicio cliente;

    public CursoClient(@Value("${ms-cursos.url:http://localhost:8083}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de cursos", jwtUtil);
    }

    public CursoInfo obtenerCurso(Long idCurso) {
        Map<String, Object> c;
        try {
            c = cliente.get("/api/v1/cursos/{id}", idCurso);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El curso indicado no existe");
        }
        if (c == null) throw new IllegalArgumentException("El curso indicado no existe");
        return new CursoInfo(
                idCurso,
                (String) c.get("nombre"),
                c.get("precio") == null ? BigDecimal.ZERO : new BigDecimal(c.get("precio").toString()),
                c.get("cupoMaximo") == null ? 0 : ((Number) c.get("cupoMaximo")).intValue(),
                c.get("idEstado") == null ? 1 : ((Number) c.get("idEstado")).intValue());
    }
}
