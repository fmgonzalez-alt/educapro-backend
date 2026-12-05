package com.educapro.ms_recuperaciones;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recuperaciones")
@Tag(name = "Recuperaciones", description = "Solicitudes de recuperacion de cursos reprobados")
public class RecuperacionController {

    @Autowired private RecuperacionService service;

    @GetMapping
    @Operation(summary = "Listar solicitudes (ADMIN/DOCENTE)")
    public List<Recuperacion> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Solicitudes del usuario autenticado")
    public List<Recuperacion> mis(Authentication auth) { return service.deEstudiante(Acceso.uid(auth)); }

    @PostMapping
    @Operation(summary = "Solicitar recuperacion de un curso reprobado (el propio estudiante o ADMIN)")
    public ResponseEntity<Recuperacion> solicitar(@RequestBody Map<String, Object> body, Authentication auth) {
        Object id = body.get("idInscripcion");
        Recuperacion r = service.solicitar(id instanceof Number n ? n.longValue() : null, (String) body.get("motivo"),
                Acceso.uid(auth), Acceso.tieneRol(auth, "ADMIN"));
        return ResponseEntity.status(HttpStatus.CREATED).body(r);
    }

    @PutMapping("/{id}/aprobar")
    @Operation(summary = "Aprobar: la matricula vuelve a En curso (ADMIN)")
    public Recuperacion aprobar(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        return service.aprobar(id, body == null ? null : body.get("observacion"));
    }

    @PutMapping("/{id}/rechazar")
    @Operation(summary = "Rechazar con observacion (ADMIN)")
    public Recuperacion rechazar(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.rechazar(id, body == null ? null : body.get("observacion"));
    }
}
