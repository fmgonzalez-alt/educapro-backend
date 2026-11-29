package com.educapro.ms_cursos;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CursoRepository extends JpaRepository<Curso, Long> {
    boolean existsByCodigo(String codigo);
    Optional<Curso> findByCodigo(String codigo);
    List<Curso> findByIdDocente(Long idDocente);
    List<Curso> findByIdEstado(Integer idEstado);
}