package com.educapro.ms_pagos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pagos")
@Tag(name = "Pagos", description = "Pagos de matriculas: tarjeta, credito en cuotas, efectivo en sucursal")
public class PagoController {

    @Autowired private PagoService service;

    @GetMapping
    @Operation(summary = "Listar todos los pagos (ADMIN)")
    public List<Pago> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Pagos del usuario autenticado")
    public List<Pago> mis(Authentication auth) { return service.deEstudiante((Long) auth.getDetails()); }

    @GetMapping("/inscripcion/{idInscripcion}")
    @Operation(summary = "Pago de una matricula (personal, propietario u otro microservicio)")
    public ResponseEntity<Pago> deInscripcion(@PathVariable Long idInscripcion, Authentication auth) {
        return service.deInscripcion(idInscripcion).map(p -> {
            boolean staff = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                    || a.getAuthority().equals("ROLE_DOCENTE") || a.getAuthority().equals("ROLE_SERVICIO"));
            if (!staff && !p.getIdEstudiante().equals(auth.getDetails())) throw new AccessDeniedException("Sin permisos");
            return ResponseEntity.ok(p);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/confirmar")
    @Operation(summary = "Confirmar pago en efectivo recibido en sucursal (ADMIN)")
    public Pago confirmar(@PathVariable Long id) { return service.confirmar(id); }

    // ============ Rutas internas: solo otros microservicios (rol SERVICIO) ============
    @PostMapping("/interno")
    @Operation(summary = "[Interno] Registrar el pago de una matricula (ms-matriculas)")
    public ResponseEntity<Pago> registrar(@RequestBody Pago pago) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(pago));
    }

    @PutMapping("/interno/inscripcion/{idInscripcion}/anulacion")
    @Operation(summary = "[Interno] Cerrar el pago de una matricula anulada (ms-devoluciones)")
    public Pago cerrar(@PathVariable Long idInscripcion, @RequestBody Map<String, Object> body) {
        Object monto = body.get("montoReembolsado");
        return service.cerrarPorAnulacion(idInscripcion, monto == null ? null : new BigDecimal(monto.toString()));
    }
}
