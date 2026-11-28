package com.educapro.ms_academico;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class AcademicoController {

    @Autowired private InscripcionRepository inscripcionRepo;
    @Autowired private AsistenciaRepository asistenciaRepo;
    @Autowired private CalificacionRepository calificacionRepo;
    @Autowired private CertificadoRepository certificadoRepo;

    // --- INSCRIPCIONES ---
    @GetMapping("/inscripciones")
    public List<Inscripcion> listarInscripciones() {
        return inscripcionRepo.findAll();
    }

    @GetMapping("/inscripciones/estudiante/{idEstudiante}")
    public List<Inscripcion> inscripcionesPorEstudiante(@PathVariable Long idEstudiante) {
        return inscripcionRepo.findByIdEstudiante(idEstudiante);
    }

    @GetMapping("/inscripciones/curso/{idCurso}")
    public List<Inscripcion> inscripcionesPorCurso(@PathVariable Long idCurso) {
        return inscripcionRepo.findByIdCurso(idCurso);
    }

    @PostMapping("/inscripciones")
    public ResponseEntity<Inscripcion> crearInscripcion(@RequestBody Inscripcion ins) {
        if (ins.getIdEstado() == null) ins.setIdEstado(3);
        if (ins.getMontoPagado() == null) ins.setMontoPagado(BigDecimal.ZERO);
        return ResponseEntity.status(HttpStatus.CREATED).body(inscripcionRepo.save(ins));
    }

    @DeleteMapping("/inscripciones/{id}")
    public ResponseEntity<Void> eliminarInscripcion(@PathVariable Long id) {
        if (!inscripcionRepo.existsById(id)) return ResponseEntity.notFound().build();
        inscripcionRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // --- ASISTENCIA ---
    @GetMapping("/asistencia")
    public List<Asistencia> listarAsistencia() {
        return asistenciaRepo.findAll();
    }

    @GetMapping("/asistencia/inscripcion/{idInscripcion}")
    public List<Asistencia> asistenciaPorInscripcion(@PathVariable Long idInscripcion) {
        return asistenciaRepo.findByIdInscripcion(idInscripcion);
    }

    @PostMapping("/asistencia")
    public ResponseEntity<Asistencia> registrarAsistencia(@RequestBody Asistencia asistencia) {
        if (asistencia.getPresente() == null) asistencia.setPresente(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(asistenciaRepo.save(asistencia));
    }

    // --- CALIFICACIONES ---
    @GetMapping("/calificaciones")
    public List<Calificacion> listarCalificaciones() {
        return calificacionRepo.findAll();
    }

    @GetMapping("/calificaciones/inscripcion/{idInscripcion}")
    public List<Calificacion> calificacionesPorInscripcion(@PathVariable Long idInscripcion) {
        return calificacionRepo.findByIdInscripcion(idInscripcion);
    }

    @PostMapping("/calificaciones")
    public ResponseEntity<Calificacion> guardarCalificacion(@RequestBody Calificacion cal) {
        if (cal.getNota1() != null && cal.getNota2() != null && cal.getNota3() != null) {
            BigDecimal suma = cal.getNota1().add(cal.getNota2()).add(cal.getNota3());
            cal.setPromedioFinal(suma.divide(BigDecimal.valueOf(3), 1, RoundingMode.HALF_UP));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(calificacionRepo.save(cal));
    }

    // --- CERTIFICADOS ---
    @GetMapping("/certificados")
    public List<Certificado> listarCertificados() {
        return certificadoRepo.findAll();
    }

    @GetMapping("/certificados/verificar/{codigo}")
    public ResponseEntity<Certificado> verificarCertificado(@PathVariable String codigo) {
        return certificadoRepo.findByCodigoVerificacion(codigo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/certificados")
    public ResponseEntity<Certificado> emitirCertificado(@RequestBody Certificado cert) {
        if (cert.getCodigoVerificacion() == null || cert.getCodigoVerificacion().isBlank()) {
            cert.setCodigoVerificacion("CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(certificadoRepo.save(cert));
    }
}