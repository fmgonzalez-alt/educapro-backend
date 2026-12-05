package com.educapro.ms_docentes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** REST hacia ms-cursos: cursos del catalogo y asignacion del docente. */
@Component
public class CursoClient {

    public record CursoInfo(Long idCurso, String codigo, String nombre, Integer duracionHoras, Long idDocente, Integer idEstado) {
        public boolean activo() { return idEstado != null && idEstado == 1; }
    }

    private final ClienteMicroservicio cliente;

    public CursoClient(@Value("${ms-cursos.url:http://localhost:8083}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de cursos", jwtUtil);
    }

    public List<CursoInfo> cursos() {
        return cliente.getLista("/api/v1/cursos").stream().map(CursoClient::info).toList();
    }

    public CursoInfo curso(Long idCurso) {
        try {
            return info(cliente.get("/api/v1/cursos/{id}", idCurso));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El curso indicado no existe");
        }
    }

    public void asignarDocente(Long idCurso, Long idDocente) {
        Map<String, Object> body = new HashMap<>();
        body.put("idDocente", idDocente); // null = quitar docente
        cliente.put("/api/v1/cursos/interno/{id}/docente", body, idCurso);
    }

    private static CursoInfo info(Map<String, Object> c) {
        return new CursoInfo(
                ((Number) c.get("idCurso")).longValue(),
                (String) c.get("codigo"),
                (String) c.get("nombre"),
                c.get("duracionHoras") == null ? 0 : ((Number) c.get("duracionHoras")).intValue(),
                c.get("idDocente") == null ? null : ((Number) c.get("idDocente")).longValue(),
                c.get("idEstado") == null ? 1 : ((Number) c.get("idEstado")).intValue());
    }
}
