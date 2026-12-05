package com.educapro.ms_devoluciones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/** REST hacia ms-pagos: saber si la matricula se pago y cerrar el pago al anular. */
@Component
public class PagoClient {

    private final ClienteMicroservicio cliente;

    public PagoClient(@Value("${ms-pagos.url:http://localhost:8086}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de pagos", jwtUtil);
    }

    /** Estado del pago (PAGADO, PENDIENTE...). Si la matricula es antigua y no tiene pago registrado se asume PAGADO. */
    public String estadoPago(Long idInscripcion) {
        try {
            Map<String, Object> p = cliente.get("/api/v1/pagos/inscripcion/{id}", idInscripcion);
            return p == null || p.get("estado") == null ? "PAGADO" : p.get("estado").toString();
        } catch (IllegalArgumentException e) {
            return "PAGADO";
        }
    }

    public void cerrarPorAnulacion(Long idInscripcion, BigDecimal montoReembolsado) {
        try {
            cliente.put("/api/v1/pagos/interno/inscripcion/{id}/anulacion", Map.of("montoReembolsado", montoReembolsado), idInscripcion);
        } catch (IllegalArgumentException e) {
            // matricula antigua sin pago registrado: no hay pago que cerrar
        }
    }
}
