package com.educapro.ms_pagos;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findByIdEstudiante(Long idEstudiante);
    Optional<Pago> findFirstByIdInscripcionOrderByIdPagoDesc(Long idInscripcion);
    boolean existsByIdInscripcionAndEstadoIn(Long idInscripcion, List<String> estados);
}
