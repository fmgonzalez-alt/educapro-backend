package com.educapro.ms_matriculas;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Seguridad de ms-matriculas. Roles: ADMIN, DOCENTE, ESTUDIANTE (personas) y SERVICIO (otro microservicio).
 * Las rutas "/interno/" solo las puede llamar otro microservicio: el gateway no las publica.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                // /error publico: si no, un 403 (sin permisos) se convierte en 401 y el front cierra la sesion
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/inscripciones/cupos/**").permitAll()
                // Cambios de estado que piden otros microservicios (notas, asistencia, certificados, devoluciones, recuperaciones)
                .requestMatchers("/api/v1/inscripciones/interno/**").hasRole("SERVICIO")
                .requestMatchers(HttpMethod.GET, "/api/v1/inscripciones", "/api/v1/inscripciones/curso/**").hasAnyRole("ADMIN", "DOCENTE", "SERVICIO")
                .requestMatchers(HttpMethod.PUT, "/api/v1/inscripciones/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/inscripciones/**").hasRole("ADMIN")
                // Mis matriculas, detalle y matricularse: autenticado + validacion de propietario en el controlador
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
