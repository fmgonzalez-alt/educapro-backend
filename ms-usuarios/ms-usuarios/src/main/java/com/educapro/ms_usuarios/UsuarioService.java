package com.educapro.ms_usuarios;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository repository;

    public List<Usuario> listarTodos() {
        return repository.findAll();
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public List<Usuario> listarPorRol(String rol) {
        return repository.findByRol(rol.toUpperCase());
    }

    public Usuario guardar(Usuario usuario) {
        if (usuario.getIdEstado() == null) {
            usuario.setIdEstado(1);
        }
        return repository.save(usuario);
    }

    public Optional<Usuario> actualizar(Long id, Usuario datos) {
        return repository.findById(id).map(u -> {
            u.setRut(datos.getRut());
            u.setNombre(datos.getNombre());
            u.setApellido(datos.getApellido());
            u.setEmail(datos.getEmail());
            if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
                u.setPassword(datos.getPassword());
            }
            u.setRol(datos.getRol());
            if (datos.getIdEstado() != null) {
                u.setIdEstado(datos.getIdEstado());
            }
            return repository.save(u);
        });
    }

    public boolean eliminar(Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }

    public Optional<Usuario> login(String email, String password) {
        return repository.findByEmail(email)
                .filter(u -> u.getPassword().equals(password) && u.getIdEstado() == 1);
    }
}