package com.educapro.ms_auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion y renovacion del token JWT")
public class AuthController {

    @Autowired private AuthService service;
    @Autowired private TokenService tokenService;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion y obtener token JWT (publico)")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        return service.login(credenciales.get("email"), credenciales.get("password"))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(respuestaSesion(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("mensaje", "Credenciales invalidas o usuario inactivo")));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el token JWT (requiere un token valido y vigente)")
    public ResponseEntity<?> refresh(Authentication auth) {
        return service.renovar((String) auth.getPrincipal())
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(respuestaSesion(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("mensaje", "Usuario no disponible")));
    }

    private Map<String, Object> respuestaSesion(Credencial u) {
        Map<String, Object> r = new HashMap<>();
        r.put("token", tokenService.generarToken(u));
        r.put("idUsuario", u.getIdUsuario());
        r.put("nombre", u.getNombre());
        r.put("apellido", u.getApellido());
        r.put("email", u.getEmail());
        r.put("rut", u.getRut());
        r.put("rol", u.getRol());
        return r;
    }
}
