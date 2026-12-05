package com.educapro.ms_calificaciones;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {
    List<Calificacion> findByIdInscripcion(Long idInscripcion);
    List<Calificacion> findByIdInscripcionIn(List<Long> ids);
    boolean existsByIdInscripcion(Long idInscripcion);
}
