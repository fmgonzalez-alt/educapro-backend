package com.educapro.ms_devoluciones;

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
@RequestMapping("/api/v1/devoluciones")
@Tag(name = "Devoluciones", description = "Anulacion de matriculas y reembolso")
public class DevolucionController {

    @Autowired private DevolucionService service;

    @GetMapping
    @Operation(summary = "Listar devoluciones (ADMIN)")
    public List<Devolucion> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Devoluciones del usuario autenticado")
    public List<Devolucion> mis(Authentication auth) { return service.deEstudiante((Long) auth.getDetails()); }

    @PostMapping
    @Operation(summary = "Anular una matricula: 100% si aun no empieza, 50% si esta en curso (ADMIN; el estudiante solo la suya y si aun no empieza)")
    public ResponseEntity<Devolucion> solicitar(@RequestBody Map<String, Object> body, Authentication auth) {
        Object id = body.get("idInscripcion");
        boolean esAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        Devolucion d = service.solicitar(id instanceof Number n ? n.longValue() : null, (String) body.get("motivo"),
                (Long) auth.getDetails(), esAdmin);
        return ResponseEntity.status(HttpStatus.CREATED).body(d);
    }
}
