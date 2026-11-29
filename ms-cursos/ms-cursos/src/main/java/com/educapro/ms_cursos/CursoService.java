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
        validar(curso);
        if (curso.getCodigo() != null && repository.existsByCodigo(curso.getCodigo())) {
            throw new IllegalStateException("Ya existe un curso con el código " + curso.getCodigo());
        }
        curso.setIdCurso(null);
        if (curso.getIdEstado() == null) {
            curso.setIdEstado(1);
        }
        return repository.save(curso);
    }

    public Optional<Curso> actualizar(Long id, Curso datos) {
        return repository.findById(id).map(c -> {
            validar(datos);
            if (datos.getCodigo() != null && !datos.getCodigo().equals(c.getCodigo()) && repository.existsByCodigo(datos.getCodigo())) {
                throw new IllegalStateException("Ya existe un curso con el código " + datos.getCodigo());
            }
            if (datos.getCodigo() != null) {
                c.setCodigo(datos.getCodigo());
            }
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

    /** Reglas de negocio: nombre obligatorio, precio > 0 y cupo máximo > 0. */
    void validar(Curso c) {
        if (c.getNombre() == null || c.getNombre().isBlank()) throw new IllegalArgumentException("El nombre es obligatorio");
        if (c.getPrecio() == null || c.getPrecio().compareTo(java.math.BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("El precio debe ser mayor a 0");
        if (c.getCupoMaximo() == null || c.getCupoMaximo() <= 0) throw new IllegalArgumentException("El cupo máximo debe ser mayor a 0");
    }
}
