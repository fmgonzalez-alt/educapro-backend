package com.educapro.ms_matriculas;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Matriculas (= ventas de cursos).
 * Estados: 1 Matriculado, 2 En curso, 3 Aprobado, 4 Reprobado, 5 Certificado, 6 Anulado.
 * Los demas microservicios cambian el estado por las rutas internas (notas, asistencia, certificados,
 * devoluciones y recuperaciones), pero la matricula solo se guarda aqui.
 */
@Service
public class MatriculaService {

    public static final int MATRICULADO = 1, EN_CURSO = 2, APROBADO = 3, REPROBADO = 4, CERTIFICADO = 5, ANULADO = 6;

    @Autowired private InscripcionRepository repository;
    @Autowired private CursoClient cursoClient;
    @Autowired private PagoClient pagoClient;

    public List<Inscripcion> listar() { return repository.findAll(); }
    public Optional<Inscripcion> buscar(Long id) { return repository.findById(id); }
    public List<Inscripcion> deEstudiante(Long idEstudiante) { return repository.findByIdEstudiante(idEstudiante); }
    public List<Inscripcion> deCurso(Long idCurso) { return repository.findByIdCurso(idCurso); }

    /**
     * VENTA (matricula). Reglas de negocio:
     *  - el estudiante no puede tener dos matriculas vigentes en el mismo curso;
     *  - el curso debe existir y estar activo (REST a ms-cursos);
     *  - debe haber cupo (matriculas no anuladas < cupo maximo);
     *  - el monto lo fija el backend con el precio del curso, no el cliente;
     *  - se registra el pago en ms-pagos: si falla, la matricula no se guarda (rollback).
     */
    @Transactional
    public Inscripcion matricular(Inscripcion ins) {
        if (ins.getIdEstudiante() == null || ins.getIdCurso() == null) throw new IllegalArgumentException("idEstudiante e idCurso son obligatorios");
        if (repository.existsByIdEstudianteAndIdCursoAndIdEstadoNot(ins.getIdEstudiante(), ins.getIdCurso(), ANULADO)) {
            throw new IllegalStateException("El estudiante ya esta inscrito en este curso");
        }
        CursoClient.CursoInfo curso = cursoClient.obtenerCurso(ins.getIdCurso());
        if (curso.idEstado() == null || curso.idEstado() != 1) throw new IllegalStateException("El curso no esta disponible para matricula");
        long ocupados = repository.countByIdCursoAndIdEstadoNot(ins.getIdCurso(), ANULADO);
        if (ocupados >= curso.cupoMaximo()) throw new IllegalStateException("El curso " + curso.nombre() + " no tiene cupos disponibles");

        ins.setIdInscripcion(null);
        ins.setIdEstado(MATRICULADO);
        ins.setMontoPagado(curso.precio());
        ins.setMontoReembolsado(BigDecimal.ZERO);
        ins.setMotivoAnulacion(null);
        ins.setFechaAnulacion(null);
        ins.setRecuperacionSolicitada(false);
        ins.setMetodoPago(ins.getMetodoPago() == null || ins.getMetodoPago().isBlank() ? "No informado" : ins.getMetodoPago().trim());
        Inscripcion guardada = repository.save(ins);
        pagoClient.registrarPago(guardada);
        return guardada;
    }

    /** Cupos disponibles de un curso (se muestran en el catalogo). */
    public Map<String, Object> cupos(Long idCurso) {
        CursoClient.CursoInfo curso = cursoClient.obtenerCurso(idCurso);
        long ocupados = repository.countByIdCursoAndIdEstadoNot(idCurso, ANULADO);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idCurso", idCurso);
        r.put("cupoMaximo", curso.cupoMaximo());
        r.put("ocupados", ocupados);
        r.put("disponibles", Math.max(0, curso.cupoMaximo() - ocupados));
        return r;
    }

    /** Edicion por el ADMIN: estado 1 a 5 y metodo de pago. El monto no se edita. Para anular se usa ms-devoluciones. */
    public Optional<Inscripcion> actualizar(Long id, Inscripcion datos) {
        return repository.findById(id).map(i -> {
            if (datos.getIdEstado() != null) cambiarEstado(i, datos.getIdEstado());
            if (datos.getMetodoPago() != null && !datos.getMetodoPago().isBlank()) i.setMetodoPago(datos.getMetodoPago().trim());
            return repository.save(i);
        });
    }

    /** Ruta interna: otro microservicio cambia el estado (notas -> Aprobado/Reprobado, asistencia -> En curso, etc.). */
    public Inscripcion cambiarEstadoInterno(Long id, Integer estado) {
        Inscripcion i = obtener(id);
        if (estado == null) throw new IllegalArgumentException("Debe indicar el estado");
        cambiarEstado(i, estado);
        return repository.save(i);
    }

    /** Ruta interna (ms-devoluciones): deja la matricula Anulada con el monto devuelto y el motivo. */
    public Inscripcion registrarAnulacion(Long id, BigDecimal montoReembolsado, String motivo) {
        Inscripcion i = obtener(id);
        if (i.getIdEstado() != null && i.getIdEstado() == ANULADO) throw new IllegalStateException("La matricula ya esta anulada");
        i.setIdEstado(ANULADO);
        i.setMontoReembolsado(montoReembolsado == null ? BigDecimal.ZERO : montoReembolsado);
        i.setMotivoAnulacion(motivo);
        i.setFechaAnulacion(LocalDateTime.now());
        i.setRecuperacionSolicitada(false);
        return repository.save(i);
    }

    /** Ruta interna (ms-recuperaciones): marca o desmarca la solicitud de recuperacion pendiente. */
    public Inscripcion marcarRecuperacion(Long id, boolean solicitada, String motivo) {
        Inscripcion i = obtener(id);
        i.setRecuperacionSolicitada(solicitada);
        if (solicitada) {
            i.setMotivoRecuperacion(motivo);
            i.setFechaSolicitudRecuperacion(LocalDateTime.now());
        }
        return repository.save(i);
    }

    public boolean eliminar(Long id) {
        if (!repository.existsById(id)) return false;
        repository.deleteById(id);
        return true;
    }

    private Inscripcion obtener(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("La inscripcion indicada no existe"));
    }

    private void cambiarEstado(Inscripcion i, int estado) {
        if (estado < MATRICULADO || estado > CERTIFICADO) {
            throw new IllegalArgumentException("Estado invalido (1 a 5). Para anular use la devolucion");
        }
        if (i.getIdEstado() != null && i.getIdEstado() == ANULADO) throw new IllegalStateException("La matricula esta anulada");
        i.setIdEstado(estado);
        // Si deja de estar Reprobada (por ejemplo vuelve a En curso), la solicitud de recuperacion queda atendida
        if (estado != REPROBADO) i.setRecuperacionSolicitada(false);
    }
}
