package com.educapro.ms_pagos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PagoService {

    public static final String PAGADO = "PAGADO", PENDIENTE = "PENDIENTE", REEMBOLSADO = "REEMBOLSADO", ANULADO = "ANULADO";
    public static final int MAX_CUOTAS = 12;
    private static final Pattern CUOTAS = Pattern.compile("(\\d+)\\s*cuota");

    @Autowired private PagoRepository repository;

    public List<Pago> listar() { return repository.findAll(); }
    public List<Pago> deEstudiante(Long idEstudiante) { return repository.findByIdEstudiante(idEstudiante); }
    public Optional<Pago> deInscripcion(Long idInscripcion) { return repository.findFirstByIdInscripcionOrderByIdPagoDesc(idInscripcion); }

    /**
     * Registra el pago de una matricula (lo invoca ms-matriculas al vender). Reglas:
     *  - efectivo queda PENDIENTE hasta que el estudiante pague en sucursal; el resto queda PAGADO;
     *  - credito: de 1 a 12 cuotas, el valor de la cuota es monto / cuotas;
     *  - una matricula no puede tener dos pagos vigentes.
     */
    public Pago registrar(Pago p) {
        if (p.getIdInscripcion() == null || p.getIdEstudiante() == null) throw new IllegalArgumentException("idInscripcion e idEstudiante son obligatorios");
        if (p.getMonto() == null || p.getMonto().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("El monto debe ser mayor a 0");
        if (repository.existsByIdInscripcionAndEstadoIn(p.getIdInscripcion(), List.of(PAGADO, PENDIENTE))) {
            throw new IllegalStateException("La matricula ya tiene un pago registrado");
        }
        String metodo = p.getMetodoPago() == null || p.getMetodoPago().isBlank() ? "No informado" : p.getMetodoPago().trim();
        int cuotas = cuotas(metodo);
        p.setIdPago(null);
        p.setMetodoPago(metodo);
        p.setCuotas(cuotas);
        p.setValorCuota(p.getMonto().divide(BigDecimal.valueOf(cuotas), 0, RoundingMode.HALF_UP));
        p.setMontoReembolsado(BigDecimal.ZERO);
        boolean efectivo = metodo.toLowerCase().startsWith("efectivo");
        p.setEstado(efectivo ? PENDIENTE : PAGADO);
        p.setFechaConfirmacion(efectivo ? null : LocalDateTime.now());
        return repository.save(p);
    }

    /** El ADMIN confirma que el estudiante pago en efectivo en la sucursal. */
    public Pago confirmar(Long idPago) {
        Pago p = repository.findById(idPago).orElseThrow(() -> new IllegalArgumentException("El pago indicado no existe"));
        if (!PENDIENTE.equals(p.getEstado())) throw new IllegalStateException("Solo se confirma un pago pendiente (efectivo en sucursal)");
        p.setEstado(PAGADO);
        p.setFechaConfirmacion(LocalDateTime.now());
        return repository.save(p);
    }

    /**
     * Ruta interna (ms-devoluciones): cierra el pago de una matricula anulada.
     * Si estaba pendiente no hubo dinero, queda ANULADO; si estaba pagado queda REEMBOLSADO con el monto devuelto.
     */
    public Pago cerrarPorAnulacion(Long idInscripcion, BigDecimal montoReembolsado) {
        Pago p = deInscripcion(idInscripcion).orElseThrow(() -> new IllegalArgumentException("La matricula no tiene pago registrado"));
        if (PENDIENTE.equals(p.getEstado())) {
            p.setEstado(ANULADO);
            p.setMontoReembolsado(BigDecimal.ZERO);
        } else if (PAGADO.equals(p.getEstado())) {
            p.setEstado(REEMBOLSADO);
            p.setMontoReembolsado(montoReembolsado == null ? BigDecimal.ZERO : montoReembolsado);
        } else {
            throw new IllegalStateException("El pago ya fue cerrado");
        }
        return repository.save(p);
    }

    /** "Crédito 6 cuotas" -> 6. Sin cuotas -> 1. Valida el rango 1 a 12. */
    static int cuotas(String metodo) {
        Matcher m = CUOTAS.matcher(metodo.toLowerCase());
        if (!m.find()) return 1;
        int n = Integer.parseInt(m.group(1));
        if (n < 1 || n > MAX_CUOTAS) throw new IllegalArgumentException("Las cuotas deben ser entre 1 y " + MAX_CUOTAS);
        return n;
    }
}
