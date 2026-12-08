package com.educapro.ms_certificados;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/certificados")
@Tag(name = "Certificados", description = "Emision y verificacion de certificados")
public class CertificadoController {

    @Autowired private CertificadoService service;

    @GetMapping
    @Operation(summary = "Listar certificados (ADMIN/DOCENTE)")
    public List<Certificado> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Certificados del usuario autenticado")
    public List<Certificado> mis(Authentication auth) { return service.deEstudiante(Acceso.uid(auth)); }

    @GetMapping("/verificar/{codigo}")
    @Operation(summary = "Verificar un certificado por su codigo (publico)")
    public ResponseEntity<Certificado> verificar(@PathVariable String codigo) {
        return service.verificar(codigo).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Emitir certificado a una matricula Aprobada (ADMIN/DOCENTE)")
    public ResponseEntity<Certificado> emitir(@RequestBody Certificado cert) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.emitir(cert));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reemitir certificado: genera un nuevo codigo de verificacion (ADMIN/DOCENTE)")
    public ResponseEntity<Certificado> reemitir(@PathVariable Long id) {
        return service.reemitir(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar certificado (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
