package com.educapro.ms_recuperaciones;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Valida los tokens JWT emitidos por ms-auth (secreto compartido por configuracion).
 * Ademas genera un token corto con rol SERVICIO para las llamadas REST entre microservicios.
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret:EducaProClaveSecretaSuperSeguraParaJWT2026DSY1104!}")
    private String secret;

    @Value("${spring.application.name:ms-recuperaciones}")
    private String nombreServicio;

    private SecretKey getSigningKey() { return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); }

    public Claims extraerClaims(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
    }

    public boolean validarToken(String token) {
        try { extraerClaims(token); return true; } catch (Exception e) { return false; }
    }

    /** Token de 5 minutos que identifica a ESTE microservicio cuando llama a otro (rol SERVICIO). */
    public String tokenServicio() {
        return Jwts.builder()
                .subject(nombreServicio)
                .claim("idUsuario", 0)
                .claim("rol", "SERVICIO")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 5 * 60 * 1000))
                .signWith(getSigningKey())
                .compact();
    }
}
