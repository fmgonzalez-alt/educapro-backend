package com.educapro.ms_cursos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cursos")
@Tag(name = "Cursos", description = "Catálogo de cursos de EducaPro (CRUD)")
public class CursoController {

    @Autowired
    private CursoService service;

    @Operation(summary = "Listar todos los cursos (público)")
    @GetMapping
    public List<Curso> listarTodos() {
        return service.listarTodos();
    }

    @Operation(summary = "Obtener un curso por ID (público)")
    @GetMapping("/{id}")
    public ResponseEntity<Curso> obtenerPorId(@PathVariable Long id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Listar cursos de un docente (requiere token)")
    @GetMapping("/docente/{idDocente}")
    public List<Curso> listarPorDocente(@PathVariable Long idDocente) {
        return service.listarPorDocente(idDocente);
    }

    @Operation(summary = "Crear curso (solo ADMIN)")
    @PostMapping
    public ResponseEntity<Curso> crear(@RequestBody Curso curso) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.guardar(curso));
    }

    @Operation(summary = "Actualizar curso (solo ADMIN)")
    @PutMapping("/{id}")
    public ResponseEntity<Curso> actualizar(@PathVariable Long id, @RequestBody Curso curso) {
        return service.actualizar(id, curso)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Asignar o quitar el docente de un curso (uso interno: solo ms-docentes)")
    @PutMapping("/interno/{id}/docente")
    public ResponseEntity<Curso> asignarDocente(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object valor = body == null ? null : body.get("idDocente");
        Long idDocente = valor instanceof Number n ? n.longValue() : null;
        return service.asignarDocente(id, idDocente)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar curso (solo ADMIN)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}