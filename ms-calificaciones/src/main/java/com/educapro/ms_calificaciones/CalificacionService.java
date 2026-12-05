package com.educapro.ms_calificaciones;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import static com.educapro.ms_calificaciones.MatriculaClient.*;

/**
 * Calificaciones: 3 notas de 1.0 a 7.0, promedio con 1 decimal y aprobacion con 4.0.
 * Al completar las 3 notas se informa a ms-matriculas el estado Aprobado o Reprobado.
 */
@Service
public class CalificacionService {

    public static final BigDecimal NOTA_MIN = new BigDecimal("1.0"), NOTA_MAX = new BigDecimal("7.0"), NOTA_APROBACION = new BigDecimal("4.0");

    @Autowired private CalificacionRepository repository;
    @Autowired private MatriculaClient matriculaClient;

    public List<Calificacion> listar() { return repository.findAll(); }
    public List<Calificacion> deInscripcion(Long id) { return repository.findByIdInscripcion(id); }
    public List<Calificacion> deEstudiante(Long idEstudiante) {
        List<Long> ids = matriculaClient.idsDeEstudiante(idEstudiante);
        return ids.isEmpty() ? List.of() : repository.findByIdInscripcionIn(ids);
    }

    /** Reglas: la matricula debe existir y no estar anulada; una sola fila de notas por matricula. */
    public Calificacion registrar(Calificacion cal) {
        MatriculaInfo m = matriculaClient.obtener(cal.getIdInscripcion());
        if (m.tieneEstado(ANULADO)) throw new IllegalStateException("La matricula esta anulada: no admite notas ni asistencia");
        if (repository.existsByIdInscripcion(m.idInscripcion())) {
            throw new IllegalStateException("La matricula ya tiene calificaciones registradas: use la opcion Editar (PUT)");
        }
        cal.setIdCalificacion(null);
        aplicarNotas(cal, m);
        return repository.save(cal);
    }

    public Optional<Calificacion> actualizar(Long id, Calificacion datos) {
        return repository.findById(id).map(c -> {
            c.setNota1(datos.getNota1()); c.setNota2(datos.getNota2()); c.setNota3(datos.getNota3());
            aplicarNotas(c, matriculaClient.obtener(c.getIdInscripcion()));
            return repository.save(c);
        });
    }

    /** Al eliminar las notas, una matricula Aprobada o Reprobada vuelve a En curso (una Certificada no cambia). */
    public boolean eliminar(Long id) {
        Optional<Calificacion> cal = repository.findById(id);
        if (cal.isEmpty()) return false;
        MatriculaInfo m = matriculaClient.obtener(cal.get().getIdInscripcion());
        if (m.tieneEstado(APROBADO) || m.tieneEstado(REPROBADO)) matriculaClient.cambiarEstado(m.idInscripcion(), EN_CURSO);
        repository.deleteById(id);
        return true;
    }

    /** Valida notas (1.0 a 7.0), calcula el promedio y actualiza el estado de la matricula (>= 4.0 aprueba). */
    void aplicarNotas(Calificacion cal, MatriculaInfo m) {
        for (BigDecimal n : new BigDecimal[]{cal.getNota1(), cal.getNota2(), cal.getNota3()}) {
            if (n != null && (n.compareTo(NOTA_MIN) < 0 || n.compareTo(NOTA_MAX) > 0)) {
                throw new IllegalArgumentException("Las notas deben estar entre 1.0 y 7.0");
            }
        }
        if (cal.getNota1() != null && cal.getNota2() != null && cal.getNota3() != null) {
            BigDecimal promedio = cal.getNota1().add(cal.getNota2()).add(cal.getNota3())
                    .divide(BigDecimal.valueOf(3), 1, RoundingMode.HALF_UP);
            cal.setPromedioFinal(promedio);
            int estado = promedio.compareTo(NOTA_APROBACION) >= 0 ? APROBADO : REPROBADO;
            cal.setIdEstado(estado);
            if (!m.tieneEstado(CERTIFICADO) && !m.tieneEstado(estado)) matriculaClient.cambiarEstado(m.idInscripcion(), estado);
        } else {
            cal.setPromedioFinal(null);
        }
    }
}
