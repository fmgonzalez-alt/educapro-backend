package com.educapro.ms_devoluciones;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {
    List<Devolucion> findByIdEstudiante(Long idEstudiante);
}
