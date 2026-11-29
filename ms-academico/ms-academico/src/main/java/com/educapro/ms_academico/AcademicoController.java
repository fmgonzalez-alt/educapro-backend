package com.educapro.ms_academico;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AcademicoController {

    @Autowired private AcademicoService service;

    // ===================== INSCRIPCIONES =====================
    @Tag(name = "Inscripciones")
    @GetMapping("/inscripciones")
    @Operation(summary = "Listar todas las inscripciones (ADMIN/DOCENTE)")
    public List<Inscripcion> listarInscripciones() { return service.listarInscripciones(); }

    @Tag(name = "Inscripciones")
    @GetMapping("/inscripciones/mis")
    @Operation(summary = "Inscripciones del usuario autenticado")
    public List<Inscripcion> misInscripciones(Authentication auth) { return service.inscripcionesDeEstudiante(uid(auth)); }

    @Tag(name = "Inscripciones")
    @GetMapping("/inscripciones/estudiante/{idEstudiante}")
    @Operation(summary = "Inscripciones de un estudiante (personal o el mismo estudiante)")
    public List<Inscripcion> porEstudiante(@PathVariable Long idEstudiante, Authentication auth) {
        if (!esStaff(auth) && !idEstudiante.equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
        return service.inscripcionesDeEstudiante(idEstudiante);
    }

    @Tag(name = "Inscripciones")
    @GetMapping("/inscripciones/curso/{idCurso}")
    @Operation(summary = "Inscripciones de un curso (ADMIN/DOCENTE)")
    public List<Inscripcion> porCurso(@PathVariable Long idCurso) { return service.inscripcionesDeCurso(idCurso); }

    @Tag(name = "Inscripciones")
    @GetMapping("/inscripciones/{id}")
    @Operation(summary = "Detalle de una inscripcion (personal o propietario)")
    public ResponseEntity<Inscripcion> inscripcionPorId(@PathVariable Long id, Authentication auth) {
        return service.buscarInscripcion(id).map(i -> {
            if (!esStaff(auth) && !i.getIdEstudiante().equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
            return ResponseEntity.ok(i);
        }).orElse(ResponseEntity.notFound().build());
    }

    @Tag(name = "Inscripciones")
    @PostMapping("/inscripciones")
    @Operation(summary = "Crear inscripcion (el estudiante solo puede inscribirse a si mismo)")
    public ResponseEntity<Inscripcion> crearInscripcion(@RequestBody Inscripcion ins, Authentication auth) {
        if (!esStaff(auth)) ins.setIdEstudiante(uid(auth));
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearInscripcion(ins));
    }

    @Tag(name = "Inscripciones")
    @PutMapping("/inscripciones/{id}")
    @Operation(summary = "Actualizar inscripcion (ADMIN)")
    public ResponseEntity<Inscripcion> actualizarInscripcion(@PathVariable Long id, @RequestBody Inscripcion ins) {
        return service.actualizarInscripcion(id, ins).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Tag(name = "Inscripciones")
    @DeleteMapping("/inscripciones/{id}")
    @Operation(summary = "Eliminar inscripcion (ADMIN)")
    public ResponseEntity<Void> eliminarInscripcion(@PathVariable Long id) {
        return service.eliminarInscripcion(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // ===================== ASISTENCIA =====================
    @Tag(name = "Asistencia")
    @GetMapping("/asistencia")
    @Operation(summary = "Listar asistencia (ADMIN/DOCENTE)")
    public List<Asistencia> listarAsistencia() { return service.listarAsistencia(); }

    @Tag(name = "Asistencia")
    @GetMapping("/asistencia/mis")
    @Operation(summary = "Asistencia del usuario autenticado")
    public List<Asistencia> miAsistencia(Authentication auth) { return service.asistenciaDeEstudiante(uid(auth)); }

    @Tag(name = "Asistencia")
    @GetMapping("/asistencia/inscripcion/{idInscripcion}")
    @Operation(summary = "Asistencia de una inscripcion (personal o propietario)")
    public List<Asistencia> asistenciaPorInscripcion(@PathVariable Long idInscripcion, Authentication auth) {
        verificarAcceso(auth, idInscripcion);
        return service.asistenciaDeInscripcion(idInscripcion);
    }

    @Tag(name = "Asistencia")
    @GetMapping("/asistencia/inscripcion/{idInscripcion}/resumen")
    @Operation(summary = "Porcentaje de asistencia de una inscripcion")
    public Map<String, Object> resumenAsistencia(@PathVariable Long idInscripcion, Authentication auth) {
        verificarAcceso(auth, idInscripcion);
        return service.resumenAsistencia(idInscripcion);
    }

    @Tag(name = "Asistencia")
    @PostMapping("/asistencia")
    @Operation(summary = "Registrar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Asistencia> registrarAsistencia(@RequestBody Asistencia a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarAsistencia(a));
    }

    @Tag(name = "Asistencia")
    @PutMapping("/asistencia/{id}")
    @Operation(summary = "Actualizar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Asistencia> actualizarAsistencia(@PathVariable Long id, @RequestBody Asistencia a) {
        return service.actualizarAsistencia(id, a).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Tag(name = "Asistencia")
    @DeleteMapping("/asistencia/{id}")
    @Operation(summary = "Eliminar asistencia (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminarAsistencia(@PathVariable Long id) {
        return service.eliminarAsistencia(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // ===================== CALIFICACIONES =====================
    @Tag(name = "Calificaciones")
    @GetMapping("/calificaciones")
    @Operation(summary = "Listar calificaciones (ADMIN/DOCENTE)")
    public List<Calificacion> listarCalificaciones() { return service.listarCalificaciones(); }

    @Tag(name = "Calificaciones")
    @GetMapping("/calificaciones/mis")
    @Operation(summary = "Calificaciones del usuario autenticado")
    public List<Calificacion> misCalificaciones(Authentication auth) { return service.calificacionesDeEstudiante(uid(auth)); }

    @Tag(name = "Calificaciones")
    @GetMapping("/calificaciones/inscripcion/{idInscripcion}")
    @Operation(summary = "Calificaciones de una inscripcion (personal o propietario)")
    public List<Calificacion> calificacionesPorInscripcion(@PathVariable Long idInscripcion, Authentication auth) {
        verificarAcceso(auth, idInscripcion);
        return service.calificacionesDeInscripcion(idInscripcion);
    }

    @Tag(name = "Calificaciones")
    @PostMapping("/calificaciones")
    @Operation(summary = "Registrar calificaciones; calcula promedio y estado (ADMIN/DOCENTE)")
    public ResponseEntity<Calificacion> guardarCalificacion(@RequestBody Calificacion cal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.guardarCalificacion(cal));
    }

    @Tag(name = "Calificaciones")
    @PutMapping("/calificaciones/{id}")
    @Operation(summary = "Actualizar calificaciones y recalcular promedio (ADMIN/DOCENTE)")
    public ResponseEntity<Calificacion> actualizarCalificacion(@PathVariable Long id, @RequestBody Calificacion cal) {
        return service.actualizarCalificacion(id, cal).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Tag(name = "Calificaciones")
    @DeleteMapping("/calificaciones/{id}")
    @Operation(summary = "Eliminar calificacion (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminarCalificacion(@PathVariable Long id) {
        return service.eliminarCalificacion(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // ===================== CERTIFICADOS =====================
    @Tag(name = "Certificados")
    @GetMapping("/certificados")
    @Operation(summary = "Listar certificados (ADMIN/DOCENTE)")
    public List<Certificado> listarCertificados() { return service.listarCertificados(); }

    @Tag(name = "Certificados")
    @GetMapping("/certificados/mis")
    @Operation(summary = "Certificados del usuario autenticado")
    public List<Certificado> misCertificados(Authentication auth) { return service.certificadosDeEstudiante(uid(auth)); }

    @Tag(name = "Certificados")
    @GetMapping("/certificados/verificar/{codigo}")
    @Operation(summary = "Verificar certificado por codigo (publico)")
    public ResponseEntity<Certificado> verificarCertificado(@PathVariable String codigo) {
        return service.verificar(codigo).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Tag(name = "Certificados")
    @PostMapping("/certificados")
    @Operation(summary = "Emitir certificado a una inscripcion Aprobada (ADMIN/DOCENTE)")
    public ResponseEntity<Certificado> emitirCertificado(@RequestBody Certificado cert) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.emitirCertificado(cert));
    }

    @Tag(name = "Certificados")
    @DeleteMapping("/certificados/{id}")
    @Operation(summary = "Eliminar certificado (ADMIN/DOCENTE)")
    public ResponseEntity<Void> eliminarCertificado(@PathVariable Long id) {
        return service.eliminarCertificado(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // ===================== helpers de seguridad =====================
    private Long uid(Authentication auth) { return (Long) auth.getDetails(); }

    private boolean esStaff(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_DOCENTE"));
    }

    /** Privacidad: un estudiante solo ve datos de SUS inscripciones. */
    private void verificarAcceso(Authentication auth, Long idInscripcion) {
        if (esStaff(auth)) return;
        Inscripcion ins = service.buscarInscripcion(idInscripcion).orElseThrow(() -> new AccessDeniedException("Sin permisos"));
        if (!ins.getIdEstudiante().equals(uid(auth))) throw new AccessDeniedException("Sin permisos");
    }
}
