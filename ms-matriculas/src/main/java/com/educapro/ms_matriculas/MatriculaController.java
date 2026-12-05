package com.educapro.ms_matriculas;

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
@RequestMapping("/api/v1/inscripciones")
@Tag(name = "Matriculas", description = "Venta de cursos: matricula, cupos y estado academico")
public class MatriculaController {

    @Autowired private MatriculaService service;

    @GetMapping
    @Operation(summary = "Listar todas las matriculas (ADMIN/DOCENTE)")
    public List<Inscripcion> listar() { return service.listar(); }

    @GetMapping("/mis")
    @Operation(summary = "Matriculas del usuario autenticado")
    public List<Inscripcion> mis(Authentication auth) { return service.deEstudiante(uid(auth)); }

    @GetMapping("/estudiante/{idEstudiante}")
    @Operation(summary = "Matriculas de un estudiante (personal, el mismo estudiante u otro microservicio)")
    public List<Inscripcion> porEstudiante(@PathVariable Long idEstudiante, Authentication auth) {
        if (!esStaff(auth) && !idEstudiante.equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
        return service.deEstudiante(idEstudiante);
    }

    @GetMapping("/curso/{idCurso}")
    @Operation(summary = "Matriculas de un curso (ADMIN/DOCENTE)")
    public List<Inscripcion> porCurso(@PathVariable Long idCurso) { return service.deCurso(idCurso); }

    @GetMapping("/cupos/{idCurso}")
    @Operation(summary = "Cupos ocupados y disponibles de un curso (publico)")
    public Map<String, Object> cupos(@PathVariable Long idCurso) { return service.cupos(idCurso); }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una matricula (personal, propietario u otro microservicio)")
    public ResponseEntity<Inscripcion> obtener(@PathVariable Long id, Authentication auth) {
        return service.buscar(id).map(i -> {
            if (!esStaff(auth) && !i.getIdEstudiante().equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
            return ResponseEntity.ok(i);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Comprar / matricularse: valida cupo y curso activo, cobra el precio del curso y registra el pago")
    public ResponseEntity<Inscripcion> matricular(@RequestBody Inscripcion ins, Authentication auth) {
        if (!esAdmin(auth)) ins.setIdEstudiante(uid(auth)); // el estudiante solo se matricula a si mismo
        return ResponseEntity.status(HttpStatus.CREATED).body(service.matricular(ins));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar estado (1 a 5) o metodo de pago (ADMIN)")
    public ResponseEntity<Inscripcion> actualizar(@PathVariable Long id, @RequestBody Inscripcion ins) {
        return service.actualizar(id, ins).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar matricula (ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        return service.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // ============ Rutas internas: solo otros microservicios (rol SERVICIO) ============
    @PutMapping("/interno/{id}/estado")
    @Operation(summary = "[Interno] Cambiar estado academico (ms-calificaciones, ms-asistencia, ms-certificados, ms-recuperaciones)")
    public Inscripcion cambiarEstado(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return service.cambiarEstadoInterno(id, entero(body.get("idEstado")));
    }

    @PutMapping("/interno/{id}/anulacion")
    @Operation(summary = "[Interno] Anular con monto devuelto (ms-devoluciones)")
    public Inscripcion anular(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object monto = body.get("montoReembolsado");
        return service.registrarAnulacion(id, monto == null ? null : new BigDecimal(monto.toString()), (String) body.get("motivo"));
    }

    @PutMapping("/interno/{id}/recuperacion")
    @Operation(summary = "[Interno] Marcar o cerrar solicitud de recuperacion (ms-recuperaciones)")
    public Inscripcion recuperacion(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return service.marcarRecuperacion(id, Boolean.TRUE.equals(body.get("solicitada")), (String) body.get("motivo"));
    }

    // ============ helpers de seguridad ============
    private Long uid(Authentication auth) { return (Long) auth.getDetails(); }

    private boolean tieneRol(Authentication auth, String... roles) {
        return auth.getAuthorities().stream().anyMatch(a -> {
            for (String r : roles) if (a.getAuthority().equals("ROLE_" + r)) return true;
            return false;
        });
    }

    private boolean esAdmin(Authentication auth) { return tieneRol(auth, "ADMIN"); }

    private boolean esStaff(Authentication auth) { return tieneRol(auth, "ADMIN", "DOCENTE", "SERVICIO"); }

    private static Integer entero(Object v) { return v instanceof Number n ? n.intValue() : null; }
}
