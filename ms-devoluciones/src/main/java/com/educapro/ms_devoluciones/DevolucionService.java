package com.educapro.ms_devoluciones;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * DEVOLUCION = anulacion de una matricula con reembolso. Reglas de negocio:
 *  - no se puede anular dos veces ni una matricula finalizada (Aprobado, Reprobado o Certificado);
 *  - reembolso: 100% si esta Matriculado (aun no empieza), 50% si esta En curso;
 *  - si el pago estaba PENDIENTE (efectivo no pagado) no hay dinero que devolver;
 *  - el estudiante solo anula SU matricula y solo si aun no comienza; el ADMIN puede anular las En curso.
 */
@Service
public class DevolucionService {

    public static final int MATRICULADO = 1, EN_CURSO = 2, ANULADO = 6;

    @Autowired private DevolucionRepository repository;
    @Autowired private MatriculaClient matriculaClient;
    @Autowired private PagoClient pagoClient;

    public List<Devolucion> listar() { return repository.findAll(); }
    public List<Devolucion> deEstudiante(Long idEstudiante) { return repository.findByIdEstudiante(idEstudiante); }

    public Devolucion solicitar(Long idInscripcion, String motivo, Long idUsuario, boolean esAdmin) {
        if (idInscripcion == null) throw new IllegalArgumentException("Debe indicar la matricula");
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Debe indicar el motivo de la anulacion");
        if (motivo.length() > 255) throw new IllegalArgumentException("El motivo no puede superar 255 caracteres");

        MatriculaClient.MatriculaInfo m = matriculaClient.obtener(idInscripcion);
        if (!esAdmin) {
            if (!m.idEstudiante().equals(idUsuario)) throw new AccessDeniedException("Sin permisos");
            if (m.idEstado() == null || m.idEstado() != MATRICULADO) {
                throw new IllegalStateException("Solo puedes anular una matricula que aun no comienza. Contacta a administracion");
            }
        }
        if (m.idEstado() != null && m.idEstado() == ANULADO) throw new IllegalStateException("La matricula ya esta anulada");

        int porcentaje;
        if (m.idEstado() == null || m.idEstado() == MATRICULADO) porcentaje = 100;
        else if (m.idEstado() == EN_CURSO) porcentaje = 50;
        else throw new IllegalStateException("No se puede anular una matricula finalizada (aprobada, reprobada o certificada)");
        if ("PENDIENTE".equals(pagoClient.estadoPago(idInscripcion))) porcentaje = 0;

        BigDecimal reembolso = m.montoPagado().multiply(BigDecimal.valueOf(porcentaje))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        matriculaClient.anular(idInscripcion, reembolso, motivo.trim());
        pagoClient.cerrarPorAnulacion(idInscripcion, reembolso);

        Devolucion d = new Devolucion();
        d.setIdInscripcion(idInscripcion);
        d.setIdEstudiante(m.idEstudiante());
        d.setMontoPagado(m.montoPagado());
        d.setPorcentaje(porcentaje);
        d.setMontoReembolsado(reembolso);
        d.setMotivo(motivo.trim());
        return repository.save(d);
    }
}
