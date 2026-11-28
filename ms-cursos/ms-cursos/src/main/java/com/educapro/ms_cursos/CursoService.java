package com.educapro.ms_cursos;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class CursoService {

    @Autowired
    private CursoRepository repository;

    public List<Curso> listarTodos() {
        return repository.findAll();
    }

    public Optional<Curso> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public List<Curso> listarPorDocente(Long idDocente) {
        return repository.findByIdDocente(idDocente);
    }

    public Curso guardar(Curso curso) {
        if (curso.getIdEstado() == null) {
            curso.setIdEstado(1);
        }
        return repository.save(curso);
    }

    public Optional<Curso> actualizar(Long id, Curso datos) {
        return repository.findById(id).map(c -> {
            c.setCodigo(datos.getCodigo());
            c.setNombre(datos.getNombre());
            c.setDescripcion(datos.getDescripcion());
            c.setPrecio(datos.getPrecio());
            c.setCupoMaximo(datos.getCupoMaximo());
            c.setIdDocente(datos.getIdDocente());
            if (datos.getIdEstado() != null) {
                c.setIdEstado(datos.getIdEstado());
            }
            return repository.save(c);
        });
    }

    public boolean eliminar(Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }
}