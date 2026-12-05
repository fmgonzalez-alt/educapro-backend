package com.educapro.ms_docentes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** REST hacia ms-usuarios: docentes activos (id, nombre y apellido). */
@Component
public class UsuarioClient {

    public record DocenteInfo(Long idUsuario, String nombre, String apellido) {}

    private final ClienteMicroservicio cliente;

    public UsuarioClient(@Value("${ms-usuarios.url:http://localhost:8082}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de usuarios", jwtUtil);
    }

    public List<DocenteInfo> docentesActivos() {
        return cliente.getLista("/api/v1/usuarios/docentes").stream()
                .map(d -> new DocenteInfo(((Number) d.get("idUsuario")).longValue(), (String) d.get("nombre"), (String) d.get("apellido")))
                .toList();
    }
}
