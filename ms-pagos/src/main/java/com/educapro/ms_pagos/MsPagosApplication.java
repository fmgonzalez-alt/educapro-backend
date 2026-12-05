package com.educapro.ms_pagos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Pagos de matriculas: tarjeta, credito en cuotas, efectivo en sucursal. */
@SpringBootApplication
public class MsPagosApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsPagosApplication.class, args);
    }
}
