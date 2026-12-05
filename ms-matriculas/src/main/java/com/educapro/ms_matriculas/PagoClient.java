package com.educapro.ms_matriculas;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** REST hacia ms-pagos: cada matricula (venta) genera su pago. */
@Component
public class PagoClient {

    private final ClienteMicroservicio cliente;

    public PagoClient(@Value("${ms-pagos.url:http://localhost:8086}") String url, JwtUtil jwtUtil) {
        this.cliente = new ClienteMicroservicio(url, "de pagos", jwtUtil);
    }

    /** Registra el pago de la matricula. Devuelve el pago creado (con su estado PAGADO o PENDIENTE). */
    public Map<String, Object> registrarPago(Inscripcion ins) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("idInscripcion", ins.getIdInscripcion());
        body.put("idEstudiante", ins.getIdEstudiante());
        body.put("monto", ins.getMontoPagado() == null ? BigDecimal.ZERO : ins.getMontoPagado());
        body.put("metodoPago", ins.getMetodoPago());
        return cliente.post("/api/v1/pagos/interno", body);
    }
}
