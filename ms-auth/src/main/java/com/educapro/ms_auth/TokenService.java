package com.educapro.ms_auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;

/** Emite los tokens JWT (HS256) de los usuarios. Los demas microservicios solo los validan. */
@Component
public class TokenService {

    @Value("${jwt.secret:EducaProClaveSecretaSuperSeguraParaJWT2026DSY1104!}")
    private String secret;

    @Value("${jwt.expiration-ms:86400000}")
    private long expirationMs;

    public String generarToken(Credencial u) {
        return Jwts.builder()
                .subject(u.getEmail())
                .claim("idUsuario", u.getIdUsuario())
                .claim("nombre", u.getNombre() + " " + u.getApellido())
                .claim("rol", u.getRol())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
