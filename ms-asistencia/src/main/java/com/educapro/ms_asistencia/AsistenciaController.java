package com.educapro.ms_asistencia;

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
@RequestMapping("/api/v1/asistencia")
@Tag(name = "Asistencia", description = "Registro de asistencia por clase")
public class AsistenciaController {

    @Autowired private AsistenciaService service;
    @Autowired private MatriculaClient matriculaClient;

    @GetMapping
    @Operation(summary = "Listar asistencia (ADMIN/DOCENTE)")
    public List<Asistencia> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Asistencia del usuario autenticado")
    public List<Asistencia> mia(Authentication auth) { return service.deEstudiante(Acceso.uid(auth)); }

    @GetMapping("/inscripcion/{idInscripcion}")
    @Operation(summary = "Asistencia de una matricula (personal o propietario)")
    public List<Asistencia> porInscripcion(@PathVariable Long idInscripcion, Authentication auth) {
        Acceso.verificarPropietario(auth, matriculaClient.obtener(idInscripcion));
        return service.deInscripcion(idInscripcion);
    }

    @GetMapping("/inscripcion/{idInscripcion}/resumen")
    @Operation(summary = "Porcentaje de asistencia de una matricula")
    public Map<String, Object> resumen(@PathVariable Long idInscripcion, Authentication auth) {
        Acceso.verificarPropietario(auth, matriculaClient.obtener(idInscripcion));
        return service.resumen(idInscripcion);
    }

    @PostMapping
    @Operation(summary = "Registrar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Asistencia> registrar(@RequestBody Asistencia a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(a));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Asistencia> actualizar(@PathVariable Long id, @RequestBody Asistencia a) {
        return service.actualizar(id, a).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
