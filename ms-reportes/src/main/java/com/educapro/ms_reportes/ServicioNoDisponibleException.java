package com.educapro.ms_reportes;

/** Otro microservicio no responde: se devuelve 503 al cliente. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) { super(mensaje); }
}
