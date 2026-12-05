package com.educapro.ms_asistencia;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.educapro.ms_asistencia.MatriculaClient.*;

/** Asistencia por clase. La primera clase registrada pasa la matricula de Matriculado a En curso. */
@Service
public class AsistenciaService {

    @Autowired private AsistenciaRepository repository;
    @Autowired private MatriculaClient matriculaClient;

    public List<Asistencia> listar() { return repository.findAll(); }
    public List<Asistencia> deInscripcion(Long id) { return repository.findByIdInscripcion(id); }
    public List<Asistencia> deEstudiante(Long idEstudiante) {
        List<Long> ids = matriculaClient.idsDeEstudiante(idEstudiante);
        return ids.isEmpty() ? List.of() : repository.findByIdInscripcionIn(ids);
    }

    /** Reglas: matricula no anulada, fecha no futura y una sola asistencia por dia. */
    public Asistencia registrar(Asistencia a) {
        MatriculaInfo m = matriculaClient.obtener(a.getIdInscripcion());
        if (m.tieneEstado(ANULADO)) throw new IllegalStateException("La matricula esta anulada: no admite notas ni asistencia");
        if (a.getFecha() == null) a.setFecha(LocalDate.now());
        if (a.getFecha().isAfter(LocalDate.now())) throw new IllegalArgumentException("No se puede registrar asistencia en una fecha futura");
        if (repository.existsByIdInscripcionAndFecha(a.getIdInscripcion(), a.getFecha())) {
            throw new IllegalStateException("Ya existe asistencia registrada para esa fecha");
        }
        if (a.getPresente() == null) a.setPresente(true);
        a.setIdAsistencia(null);
        Asistencia guardada = repository.save(a);
        if (m.tieneEstado(MATRICULADO)) matriculaClient.cambiarEstado(m.idInscripcion(), EN_CURSO);
        return guardada;
    }

    public Optional<Asistencia> actualizar(Long id, Asistencia datos) {
        return repository.findById(id).map(a -> {
            if (datos.getPresente() != null) a.setPresente(datos.getPresente());
            if (datos.getFecha() != null) {
                if (datos.getFecha().isAfter(LocalDate.now())) throw new IllegalArgumentException("No se puede registrar asistencia en una fecha futura");
                a.setFecha(datos.getFecha());
            }
            return repository.save(a);
        });
    }

    public boolean eliminar(Long id) {
        if (!repository.existsById(id)) return false;
        repository.deleteById(id);
        return true;
    }

    public Map<String, Object> resumen(Long idInscripcion) {
        List<Asistencia> lista = repository.findByIdInscripcion(idInscripcion);
        long presentes = lista.stream().filter(a -> Boolean.TRUE.equals(a.getPresente())).count();
        double pct = lista.isEmpty() ? 0.0 : Math.round(presentes * 1000.0 / lista.size()) / 10.0;
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idInscripcion", idInscripcion);
        r.put("clasesRegistradas", lista.size());
        r.put("presentes", presentes);
        r.put("porcentajeAsistencia", pct);
        return r;
    }
}
