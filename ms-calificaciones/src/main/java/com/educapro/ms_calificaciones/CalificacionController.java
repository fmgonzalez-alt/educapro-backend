package com.educapro.ms_calificaciones;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/calificaciones")
@Tag(name = "Calificaciones", description = "Notas, promedio y aprobacion")
public class CalificacionController {

    @Autowired private CalificacionService service;
    @Autowired private MatriculaClient matriculaClient;

    @GetMapping
    @Operation(summary = "Listar calificaciones (ADMIN/DOCENTE)")
    public List<Calificacion> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Calificaciones del usuario autenticado")
    public List<Calificacion> mis(Authentication auth) { return service.deEstudiante(Acceso.uid(auth)); }

    @GetMapping("/inscripcion/{idInscripcion}")
    @Operation(summary = "Calificaciones de una matricula (personal o propietario)")
    public List<Calificacion> porInscripcion(@PathVariable Long idInscripcion, Authentication auth) {
        Acceso.verificarPropietario(auth, matriculaClient.obtener(idInscripcion));
        return service.deInscripcion(idInscripcion);
    }

    @PostMapping
    @Operation(summary = "Registrar notas; calcula promedio y estado (ADMIN/DOCENTE)")
    public ResponseEntity<Calificacion> registrar(@RequestBody Calificacion cal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(cal));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar notas y recalcular promedio (ADMIN/DOCENTE)")
    public ResponseEntity<Calificacion> actualizar(@PathVariable Long id, @RequestBody Calificacion cal) {
        return service.actualizar(id, cal).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar notas (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
