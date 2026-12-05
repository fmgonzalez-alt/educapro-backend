package com.educapro.ms_calificaciones;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cliente REST generico para hablar con OTRO microservicio.
 * Envia un token JWT con rol SERVICIO y traduce las respuestas de error a excepciones de negocio.
 */
public class ClienteMicroservicio {

    private static final Pattern MENSAJE = Pattern.compile("\"mensaje\"\\s*:\\s*\"([^\"]*)\"");
    private static final ParameterizedTypeReference<Map<String, Object>> MAPA = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LISTA = new ParameterizedTypeReference<>() {};

    private final RestClient rest;
    private final JwtUtil jwtUtil;
    private final String nombre;

    public ClienteMicroservicio(String baseUrl, String nombre, JwtUtil jwtUtil) {
        this.rest = RestClient.create(baseUrl);
        this.nombre = nombre;
        this.jwtUtil = jwtUtil;
    }

    public Map<String, Object> get(String uri, Object... vars) {
        return ejecutar(() -> rest.get().uri(uri, vars).header("Authorization", bearer()).retrieve().body(MAPA));
    }

    public List<Map<String, Object>> getLista(String uri, Object... vars) {
        List<Map<String, Object>> r = ejecutar(() -> rest.get().uri(uri, vars).header("Authorization", bearer()).retrieve().body(LISTA));
        return r == null ? List.of() : r;
    }

    public Map<String, Object> post(String uri, Object body, Object... vars) {
        return ejecutar(() -> rest.post().uri(uri, vars).header("Authorization", bearer()).body(body).retrieve().body(MAPA));
    }

    public Map<String, Object> put(String uri, Object body, Object... vars) {
        return ejecutar(() -> rest.put().uri(uri, vars).header("Authorization", bearer()).body(body).retrieve().body(MAPA));
    }

    private String bearer() { return "Bearer " + jwtUtil.tokenServicio(); }

    private <T> T ejecutar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (RestClientResponseException e) {
            String msg = mensaje(e.getResponseBodyAsString());
            int status = e.getStatusCode().value();
            if (status == HttpStatus.NOT_FOUND.value()) throw new IllegalArgumentException(msg != null ? msg : "El recurso indicado no existe");
            if (status == HttpStatus.BAD_REQUEST.value()) throw new IllegalArgumentException(msg != null ? msg : "Datos invalidos");
            if (status == HttpStatus.CONFLICT.value()) throw new IllegalStateException(msg != null ? msg : "Operacion no permitida");
            if (status == HttpStatus.FORBIDDEN.value() || status == HttpStatus.UNAUTHORIZED.value()) throw new AccessDeniedException("Sin permisos");
            throw new ServicioNoDisponibleException("El servicio " + nombre + " respondio con error " + status);
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException("El servicio " + nombre + " no esta disponible, intente mas tarde");
        }
    }

    private static String mensaje(String cuerpo) {
        if (cuerpo == null) return null;
        Matcher m = MENSAJE.matcher(cuerpo);
        return m.find() ? m.group(1) : null;
    }
}
