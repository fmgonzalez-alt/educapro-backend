package com.educapro.ms_recuperaciones;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

import static com.educapro.ms_recuperaciones.MatriculaClient.*;

/**
 * Flujo del caso: Reprobado -> el estudiante solicita recuperacion -> el ADMIN aprueba (vuelve a En curso) o rechaza.
 */
@Service
public class RecuperacionService {

    public static final String PENDIENTE = "PENDIENTE", APROBADA = "APROBADA", RECHAZADA = "RECHAZADA";

    @Autowired private RecuperacionRepository repository;
    @Autowired private MatriculaClient matriculaClient;

    public List<Recuperacion> listar() { return repository.findAll(); }
    public List<Recuperacion> deEstudiante(Long idEstudiante) { return repository.findByIdEstudiante(idEstudiante); }

    /** Reglas: solo una matricula Reprobada, del propio estudiante, con motivo y una solicitud pendiente a la vez. */
    public Recuperacion solicitar(Long idInscripcion, String motivo, Long idUsuario, boolean esAdmin) {
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Debe indicar el motivo de la solicitud");
        if (motivo.length() > 255) throw new IllegalArgumentException("El motivo no puede superar 255 caracteres");
        MatriculaInfo m = matriculaClient.obtener(idInscripcion);
        if (!esAdmin && !m.idEstudiante().equals(idUsuario)) throw new AccessDeniedException("Sin permisos");
        if (!m.tieneEstado(REPROBADO)) throw new IllegalStateException("Solo se puede solicitar recuperacion de un curso reprobado");
        if (repository.existsByIdInscripcionAndEstado(idInscripcion, PENDIENTE)) {
            throw new IllegalStateException("Ya existe una solicitud de recuperacion pendiente");
        }
        Recuperacion r = new Recuperacion();
        r.setIdInscripcion(idInscripcion);
        r.setIdEstudiante(m.idEstudiante());
        r.setMotivo(motivo.trim());
        r.setEstado(PENDIENTE);
        Recuperacion guardada = repository.save(r);
        matriculaClient.marcarRecuperacion(idInscripcion, true, motivo.trim());
        return guardada;
    }

    /** El ADMIN aprueba: la matricula vuelve a En curso para rendir de nuevo. */
    public Recuperacion aprobar(Long id, String observacion) {
        Recuperacion r = pendiente(id);
        matriculaClient.cambiarEstado(r.getIdInscripcion(), EN_CURSO);
        return resolver(r, APROBADA, observacion);
    }

    /** El ADMIN rechaza: la matricula sigue Reprobada y se cierra la solicitud. */
    public Recuperacion rechazar(Long id, String observacion) {
        if (observacion == null || observacion.isBlank()) throw new IllegalArgumentException("Indique el motivo del rechazo");
        Recuperacion r = pendiente(id);
        matriculaClient.marcarRecuperacion(r.getIdInscripcion(), false, null);
        return resolver(r, RECHAZADA, observacion);
    }

    private Recuperacion pendiente(Long id) {
        Recuperacion r = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("La solicitud indicada no existe"));
        if (!PENDIENTE.equals(r.getEstado())) throw new IllegalStateException("La solicitud ya fue resuelta");
        return r;
    }

    private Recuperacion resolver(Recuperacion r, String estado, String observacion) {
        r.setEstado(estado);
        r.setObservacion(observacion == null || observacion.isBlank() ? null : observacion.trim());
        r.setFechaResolucion(LocalDateTime.now());
        return repository.save(r);
    }
}
