package com.educapro.ms_recuperaciones;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecuperacionRepository extends JpaRepository<Recuperacion, Long> {
    List<Recuperacion> findByIdEstudiante(Long idEstudiante);
    boolean existsByIdInscripcionAndEstado(Long idInscripcion, String estado);
}
