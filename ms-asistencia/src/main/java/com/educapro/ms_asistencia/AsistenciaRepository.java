package com.educapro.ms_asistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {
    List<Asistencia> findByIdInscripcion(Long idInscripcion);
    List<Asistencia> findByIdInscripcionIn(List<Long> ids);
    boolean existsByIdInscripcionAndFecha(Long idInscripcion, LocalDate fecha);
}
