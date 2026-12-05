package com.educapro.ms_matriculas;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {
    List<Inscripcion> findByIdEstudiante(Long idEstudiante);
    List<Inscripcion> findByIdCurso(Long idCurso);
    boolean existsByIdEstudianteAndIdCurso(Long idEstudiante, Long idCurso);

    /** Matricula vigente (no anulada) del estudiante en el curso. */
    boolean existsByIdEstudianteAndIdCursoAndIdEstadoNot(Long idEstudiante, Long idCurso, Integer idEstado);

    /** Cupos ocupados de un curso (se excluyen las matriculas anuladas). */
    long countByIdCursoAndIdEstadoNot(Long idCurso, Integer idEstado);
}
