package com.educapro.ms_docentes;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/docentes")
@Tag(name = "Docentes", description = "Carga academica y asignacion de profesores a cursos")
public class DocenteController {

    @Autowired private DocenteService service;

    @GetMapping
    @Operation(summary = "Docentes activos: id y nombre (publico, para el catalogo)")
    public List<UsuarioClient.DocenteInfo> docentes() { return service.docentes(); }

    @GetMapping("/carga")
    @Operation(summary = "Carga academica de cada docente y cursos sin profesor (ADMIN)")
    public Map<String, Object> carga() {
        return Map.of("docentes", service.cargaAcademica(), "cursosSinDocente", service.cursosSinDocente(),
                "maxCursos", DocenteService.MAX_CURSOS_ACTIVOS, "maxHoras", DocenteService.MAX_HORAS);
    }

    @GetMapping("/mis-cursos")
    @Operation(summary = "Cursos que dicta el docente autenticado (DOCENTE)")
    public List<CursoClient.CursoInfo> misCursos(Authentication auth) { return service.cursosDeDocente((Long) auth.getDetails()); }

    @PutMapping("/{idDocente}/cursos/{idCurso}")
    @Operation(summary = "Asignar un curso a un docente validando su carga (ADMIN)")
    public CursoClient.CursoInfo asignar(@PathVariable Long idDocente, @PathVariable Long idCurso) {
        return service.asignar(idDocente, idCurso);
    }

    @DeleteMapping("/{idDocente}/cursos/{idCurso}")
    @Operation(summary = "Quitar un curso a un docente (ADMIN)")
    public ResponseEntity<Void> quitar(@PathVariable Long idDocente, @PathVariable Long idCurso) {
        service.quitar(idDocente, idCurso);
        return ResponseEntity.noContent().build();
    }
}
