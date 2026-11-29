package com.educapro.ms_academico;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * Logica de negocio academica.
 * Estados: 1 Matriculado, 2 En curso, 3 Aprobado, 4 Reprobado, 5 Certificado.
 */
@Service
public class AcademicoService {

    public static final int MATRICULADO = 1, APROBADO = 3, REPROBADO = 4, CERTIFICADO = 5;
    public static final BigDecimal NOTA_MIN = new BigDecimal("1.0"), NOTA_MAX = new BigDecimal("7.0"), NOTA_APROBACION = new BigDecimal("4.0");

    @Autowired private InscripcionRepository inscripcionRepo;
    @Autowired private AsistenciaRepository asistenciaRepo;
    @Autowired private CalificacionRepository calificacionRepo;
    @Autowired private CertificadoRepository certificadoRepo;

    // ---------- Inscripciones ----------
    public List<Inscripcion> listarInscripciones() { return inscripcionRepo.findAll(); }
    public Optional<Inscripcion> buscarInscripcion(Long id) { return inscripcionRepo.findById(id); }
    public List<Inscripcion> inscripcionesDeEstudiante(Long idEstudiante) { return inscripcionRepo.findByIdEstudiante(idEstudiante); }
    public List<Inscripcion> inscripcionesDeCurso(Long idCurso) { return inscripcionRepo.findByIdCurso(idCurso); }

    /** Regla: un estudiante no puede inscribirse dos veces en el mismo curso. */
    public Inscripcion crearInscripcion(Inscripcion ins) {
        if (ins.getIdEstudiante() == null || ins.getIdCurso() == null) throw new IllegalArgumentException("idEstudiante e idCurso son obligatorios");
        if (ins.getMontoPagado() != null && ins.getMontoPagado().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("El monto pagado no puede ser negativo");
        if (inscripcionRepo.existsByIdEstudianteAndIdCurso(ins.getIdEstudiante(), ins.getIdCurso())) {
            throw new IllegalStateException("El estudiante ya esta inscrito en este curso");
        }
        ins.setIdInscripcion(null);
        ins.setIdEstado(MATRICULADO);
        if (ins.getMontoPagado() == null) ins.setMontoPagado(BigDecimal.ZERO);
        return inscripcionRepo.save(ins);
    }

    public Optional<Inscripcion> actualizarInscripcion(Long id, Inscripcion datos) {
        return inscripcionRepo.findById(id).map(i -> {
            if (datos.getMontoPagado() != null) i.setMontoPagado(datos.getMontoPagado());
            if (datos.getIdEstado() != null) i.setIdEstado(datos.getIdEstado());
            return inscripcionRepo.save(i);
        });
    }

    public boolean eliminarInscripcion(Long id) {
        if (!inscripcionRepo.existsById(id)) return false;
        inscripcionRepo.deleteById(id);
        return true;
    }

    // ---------- Calificaciones ----------
    public List<Calificacion> listarCalificaciones() { return calificacionRepo.findAll(); }
    public List<Calificacion> calificacionesDeInscripcion(Long id) { return calificacionRepo.findByIdInscripcion(id); }
    public List<Calificacion> calificacionesDeEstudiante(Long idEstudiante) {
        List<Long> ids = idsInscripciones(idEstudiante);
        return ids.isEmpty() ? List.of() : calificacionRepo.findByIdInscripcionIn(ids);
    }

    public Calificacion guardarCalificacion(Calificacion cal) {
        Inscripcion ins = inscripcionRepo.findById(cal.getIdInscripcion() == null ? -1L : cal.getIdInscripcion())
                .orElseThrow(() -> new IllegalArgumentException("La inscripcion indicada no existe"));
        cal.setIdCalificacion(null);
        aplicarNotas(cal, ins);
        return calificacionRepo.save(cal);
    }

    public Optional<Calificacion> actualizarCalificacion(Long id, Calificacion datos) {
        return calificacionRepo.findById(id).map(c -> {
            c.setNota1(datos.getNota1()); c.setNota2(datos.getNota2()); c.setNota3(datos.getNota3());
            Inscripcion ins = inscripcionRepo.findById(c.getIdInscripcion())
                    .orElseThrow(() -> new IllegalArgumentException("La inscripcion indicada no existe"));
            aplicarNotas(c, ins);
            return calificacionRepo.save(c);
        });
    }

    public boolean eliminarCalificacion(Long id) {
        if (!calificacionRepo.existsById(id)) return false;
        calificacionRepo.deleteById(id);
        return true;
    }

    /** Valida notas (1.0 a 7.0), calcula el promedio y actualiza el estado de la inscripcion (>= 4.0 aprueba). */
    void aplicarNotas(Calificacion cal, Inscripcion ins) {
        for (BigDecimal n : new BigDecimal[]{cal.getNota1(), cal.getNota2(), cal.getNota3()}) {
            if (n != null && (n.compareTo(NOTA_MIN) < 0 || n.compareTo(NOTA_MAX) > 0)) {
                throw new IllegalArgumentException("Las notas deben estar entre 1.0 y 7.0");
            }
        }
        if (cal.getNota1() != null && cal.getNota2() != null && cal.getNota3() != null) {
            BigDecimal suma = cal.getNota1().add(cal.getNota2()).add(cal.getNota3());
            BigDecimal promedio = suma.divide(BigDecimal.valueOf(3), 1, RoundingMode.HALF_UP);
            cal.setPromedioFinal(promedio);
            int estado = promedio.compareTo(NOTA_APROBACION) >= 0 ? APROBADO : REPROBADO;
            cal.setIdEstado(estado);
            if (ins.getIdEstado() == null || ins.getIdEstado() != CERTIFICADO) {
                ins.setIdEstado(estado);
                inscripcionRepo.save(ins);
            }
        } else {
            cal.setPromedioFinal(null);
        }
    }

    // ---------- Asistencia ----------
    public List<Asistencia> listarAsistencia() { return asistenciaRepo.findAll(); }
    public List<Asistencia> asistenciaDeInscripcion(Long id) { return asistenciaRepo.findByIdInscripcion(id); }
    public List<Asistencia> asistenciaDeEstudiante(Long idEstudiante) {
        List<Long> ids = idsInscripciones(idEstudiante);
        return ids.isEmpty() ? List.of() : asistenciaRepo.findByIdInscripcionIn(ids);
    }

    public Asistencia registrarAsistencia(Asistencia a) {
        if (a.getIdInscripcion() == null || !inscripcionRepo.existsById(a.getIdInscripcion())) {
            throw new IllegalArgumentException("La inscripcion indicada no existe");
        }
        if (a.getFecha() == null) a.setFecha(LocalDate.now());
        if (a.getFecha().isAfter(LocalDate.now())) throw new IllegalArgumentException("No se puede registrar asistencia en una fecha futura");
        if (asistenciaRepo.existsByIdInscripcionAndFecha(a.getIdInscripcion(), a.getFecha())) {
            throw new IllegalStateException("Ya existe asistencia registrada para esa fecha");
        }
        if (a.getPresente() == null) a.setPresente(true);
        a.setIdAsistencia(null);
        return asistenciaRepo.save(a);
    }

    public Optional<Asistencia> actualizarAsistencia(Long id, Asistencia datos) {
        return asistenciaRepo.findById(id).map(a -> {
            if (datos.getPresente() != null) a.setPresente(datos.getPresente());
            if (datos.getFecha() != null) a.setFecha(datos.getFecha());
            return asistenciaRepo.save(a);
        });
    }

    public boolean eliminarAsistencia(Long id) {
        if (!asistenciaRepo.existsById(id)) return false;
        asistenciaRepo.deleteById(id);
        return true;
    }

    public Map<String, Object> resumenAsistencia(Long idInscripcion) {
        List<Asistencia> lista = asistenciaRepo.findByIdInscripcion(idInscripcion);
        long presentes = lista.stream().filter(a -> Boolean.TRUE.equals(a.getPresente())).count();
        double pct = lista.isEmpty() ? 0.0 : Math.round(presentes * 1000.0 / lista.size()) / 10.0;
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idInscripcion", idInscripcion);
        r.put("clasesRegistradas", lista.size());
        r.put("presentes", presentes);
        r.put("porcentajeAsistencia", pct);
        return r;
    }

    // ---------- Certificados ----------
    public List<Certificado> listarCertificados() { return certificadoRepo.findAll(); }
    public Optional<Certificado> verificar(String codigo) { return certificadoRepo.findByCodigoVerificacion(codigo); }
    public List<Certificado> certificadosDeEstudiante(Long idEstudiante) {
        List<Long> ids = idsInscripciones(idEstudiante);
        return ids.isEmpty() ? List.of() : certificadoRepo.findByIdInscripcionIn(ids);
    }

    /** Regla: solo se emite certificado a inscripciones APROBADAS y una sola vez por inscripcion. */
    public Certificado emitirCertificado(Certificado cert) {
        Inscripcion ins = inscripcionRepo.findById(cert.getIdInscripcion() == null ? -1L : cert.getIdInscripcion())
                .orElseThrow(() -> new IllegalArgumentException("La inscripcion indicada no existe"));
        if (ins.getIdEstado() == null || ins.getIdEstado() != APROBADO) {
            throw new IllegalStateException("Solo se puede certificar una inscripcion en estado Aprobado");
        }
        if (certificadoRepo.existsByIdInscripcion(ins.getIdInscripcion())) {
            throw new IllegalStateException("La inscripcion ya tiene un certificado emitido");
        }
        cert.setIdCertificado(null);
        cert.setCodigoVerificacion("CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        cert.setIdEstado(CERTIFICADO);
        Certificado guardado = certificadoRepo.save(cert);
        ins.setIdEstado(CERTIFICADO);
        inscripcionRepo.save(ins);
        return guardado;
    }

    public boolean eliminarCertificado(Long id) {
        if (!certificadoRepo.existsById(id)) return false;
        certificadoRepo.deleteById(id);
        return true;
    }

    private List<Long> idsInscripciones(Long idEstudiante) {
        return inscripcionRepo.findByIdEstudiante(idEstudiante).stream().map(Inscripcion::getIdInscripcion).toList();
    }
}
